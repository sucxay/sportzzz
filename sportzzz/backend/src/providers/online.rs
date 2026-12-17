use super::*;
use crate::{config::*, models::*};
use chrono::{DateTime, Datelike, TimeDelta, Utc};
use std::{
    collections::VecDeque,
    time::{Duration, Instant},
};
use tokio::sync::Mutex;

pub struct Provider {
    client: reqwest::Client,
    budget: Mutex<VecDeque<Instant>>,
}
impl Default for Provider {
    fn default() -> Self {
        Self {
            client: reqwest::Client::builder()
                .timeout(Duration::from_secs(number("TIMEOUT", 7)))
                .user_agent("Sportzzz/0.1")
                .build()
                .unwrap(),
            budget: Default::default(),
        }
    }
}
fn timestamp(v: &Value) -> Option<i64> {
    Some(DateTime::parse_from_rfc3339(v.as_str()?).ok()?.timestamp())
}
fn session(v: &Value) -> Option<i64> {
    timestamp(&json!(format!(
        "{}T{}",
        string(&v["date"]),
        string(&v["time"])
    )))
}
impl Provider {
    async fn get(&self, url: &str, key: Option<&str>) -> Result<Value, &'static str> {
        for attempt in 0..3 {
            let mut req = self.client.get(url);
            if let Some(token) = key {
                let mut used = self.budget.lock().await;
                used.retain(|i| i.elapsed() < Duration::from_secs(61));
                if used.len() >= 5 {
                    return Err("rate limited");
                }
                used.push_back(Instant::now());
                req = req.header("Authorization", token);
            }
            if let Ok(r) = req.send().await {
                match r.status().as_u16() {
                    200 => return r.json().await.map_err(|_| "invalid JSON"),
                    429 => return Err("rate limited"),
                    401 | 403 => return Err("check provider key and plan"),
                    400..=499 => return Err("provider rejected query"),
                    _ => {}
                }
            }
            if attempt < 2 {
                tokio::time::sleep(Duration::from_millis(600 << attempt)).await
            }
        }
        Err("request failed")
    }
    pub async fn fetch(&self, sport: &str) -> Feed {
        if sport == "f1" {
            return self.f1().await;
        }
        let key = std::env::var("BDL_KEY")
            .ok()
            .filter(|k| !k.is_empty())
            .ok_or("missing BDL_KEY")?;
        let today = Utc::now().date_naive();
        let url = if sport == "nba" {
            format!(
                "https://api.balldontlie.io/v1/games?per_page=100&start_date={}&end_date={}",
                today - TimeDelta::days(3),
                today + TimeDelta::days(5)
            )
        } else {
            format!(
                "https://api.balldontlie.io/mma/v1/events?per_page=100&year={}",
                today.year()
            )
        };
        let data = self.get(&url, Some(&key)).await?;
        let items = data["data"].as_array().ok_or("invalid data")?;
        let mut warning = None;
        let mut fights = vec![];
        if sport == "ufc" {
            warning = Some("UFC • event status may lag. Full cards require MMA ALL-STAR.".into());
            if enabled("MMA_FIGHTS", false) {
                let mut events: Vec<_> = items
                    .iter()
                    .filter(|v| string(&v["name"]).starts_with("UFC"))
                    .collect();
                events.sort_by_key(|e| timestamp(&e["date"]).unwrap_or_default().abs_diff(now()));
                let query = events
                    .iter()
                    .take(4)
                    .map(|e| format!("&event_ids[]={}", e["id"]))
                    .collect::<String>();
                if !query.is_empty() {
                    match self
                        .get(
                            &format!(
                                "https://api.balldontlie.io/mma/v1/fights?per_page=100{query}"
                            ),
                            Some(&key),
                        )
                        .await
                    {
                        Ok(v) if v["data"].is_array() => {
                            fights = v["data"].as_array().unwrap().clone();
                            warning = Some("UFC • four nearest cards only. Status may lag.".into());
                        }
                        _ => warning = Some("UFC • fight cards unavailable".into()),
                    }
                }
            }
        }
        let rows: Vec<_> = items
            .iter()
            .filter_map(|v| {
                if sport == "nba" {
                    nba(v, timestamp(&v["datetime"])?)
                } else {
                    ufc(v, timestamp(&v["date"])?, &fights)
                }
            })
            .map(|v| event(v, "BALLDONTLIE", now()))
            .collect();
        if sport == "nba" && !items.is_empty() && rows.is_empty() {
            return Err("invalid games");
        }
        if !data["meta"]["next_cursor"].is_null() {
            warning = Some(format!("{sport} • showing first 100 records"))
        }
        Ok((rows, warning))
    }
    async fn f1(&self) -> Feed {
        let schedule = self
            .get("https://api.jolpi.ca/ergast/f1/current.json", None)
            .await?;
        let races = schedule["MRData"]["RaceTable"]["Races"]
            .as_array()
            .ok_or("invalid calendar")?;
        let results = self
            .get(
                "https://api.jolpi.ca/ergast/f1/current/last/results.json",
                None,
            )
            .await
            .unwrap_or_default();
        let (rows, note) = formula_one(races, &results, session, now());
        if rows.is_empty() && !races.is_empty() {
            return Err("invalid race dates");
        }
        Ok((rows, Some(note)))
    }
}
#[tokio::test]
async fn mock_http() {
    let listener = tokio::net::TcpListener::bind("127.0.0.1:0").await.unwrap();
    let url = format!("http://{}", listener.local_addr().unwrap());
    tokio::spawn(async move {
        axum::serve(
            listener,
            axum::Router::new().route(
                "/",
                axum::routing::get(|| async { axum::Json(json!({"data":[]})) }),
            ),
        )
        .await
        .unwrap()
    });
    assert_eq!(
        Provider::default().get(&url, None).await.unwrap()["data"],
        json!([])
    );
}
