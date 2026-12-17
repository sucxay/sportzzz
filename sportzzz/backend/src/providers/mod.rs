use serde_json::{Value, json};
pub type Feed = Result<(Vec<Value>, Option<String>), &'static str>;
#[cfg(feature = "online")]
mod online;
#[cfg(feature = "online")]
pub use online::Provider;
#[cfg(not(feature = "online"))]
#[derive(Default)]
pub struct Provider {
    _offline: (),
}
#[cfg(not(feature = "online"))]
impl Provider {
    pub async fn fetch(&self, _: &str) -> Feed {
        Err("offline build")
    }
}
pub fn string(v: &Value) -> &str {
    v.as_str().unwrap_or_default()
}
pub fn status(v: &Value) -> &'static str {
    match string(&v["status_state"]) {
        "in_progress" => "live",
        "scheduled" => "upcoming",
        "final" => "completed",
        "postponed" => "postponed",
        "canceled" => "cancelled",
        _ => "unknown",
    }
}
pub fn nba(g: &Value, t: i64) -> Option<Value> {
    let home = &g["home_team"];
    let away = &g["visitor_team"];
    let teams = [
        home["abbreviation"].as_str()?,
        away["abbreviation"].as_str()?,
    ];
    let quarters: Vec<_> = (1..=4)
        .filter_map(|n| {
            Some(format!(
                "{} – {}",
                g[format!("home_q{n}")].as_i64()?,
                g[format!("visitor_q{n}")].as_i64()?
            ))
        })
        .collect();
    let mut row = json!({"sport":"nba","id":format!("nba-{}",g["id"].as_i64()?),"start_time":t,"title":format!("{} vs {}",string(&home["full_name"]),string(&away["full_name"])),"participants":teams,"status":status(g),"metadata":{"period":g["period"],"clock":g["time"],"quarters":quarters}});
    if matches!(status(g), "completed" | "live") {
        row["scores"] = json!([
            g["home_team_score"].as_i64()?,
            g["visitor_team_score"].as_i64()?
        ]);
    }
    Some(row)
}
pub fn fight(f: &Value) -> Value {
    let result = if let Some(w) = f["winner"]["name"].as_str() {
        format!("{} • {}", w, string(&f["result_method"]))
    } else {
        string(&f["status"]).into()
    };
    json!({"name":format!("{} vs {}",string(&f["fighter1"]["name"]),string(&f["fighter2"]["name"])),"main":f["is_main_event"],"segment":f["card_segment"],"weight":f["weight_class"]["name"],"result":result})
}
pub fn ufc(e: &Value, t: i64, fights: &[Value]) -> Option<Value> {
    let title = e["name"].as_str()?;
    if !title.starts_with("UFC") {
        return None;
    }
    let id = e["id"].as_i64()?;
    let card: Vec<_> = fights
        .iter()
        .filter(|f| f["event"]["id"] == id)
        .map(fight)
        .collect();
    Some(
        json!({"id":format!("ufc-{id}"),"sport":"ufc","title":title.split(':').next(),"subtitle":title.split_once(':').map(|x|x.1.trim()).unwrap_or(""),"venue":([string(&e["venue_name"]),string(&e["venue_city"])].into_iter().filter(|s|!s.is_empty()).collect::<Vec<_>>().join(" • ")),"status":status(e),"start_time":t,"metadata":{"fights":card}}),
    )
}
pub fn formula_one(
    races: &[Value],
    results: &Value,
    session: impl Fn(&Value) -> Option<i64>,
    stamp: i64,
) -> (Vec<Value>, String) {
    let mut rows = vec![];
    for race in races {
        let Some(t) = session(race) else { continue };
        let mut sessions = vec![];
        for (key, name) in [
            ("FirstPractice", "Practice 1"),
            ("SecondPractice", "Practice 2"),
            ("ThirdPractice", "Practice 3"),
            ("SprintQualifying", "Sprint qualifying"),
            ("Sprint", "Sprint"),
            ("Qualifying", "Qualifying"),
        ] {
            if let Some(time) = session(&race[key]) {
                sessions.push(json!({"name":name,"time":time}));
            }
        }
        sessions.push(json!({"name":"Race","time":t}));
        sessions.sort_by_key(|v| v["time"].as_i64());
        rows.push(crate::models::event(json!({"id":format!("f1-{}-{}",string(&race["season"]),string(&race["round"])),"sport":"f1","title":race["raceName"],"subtitle":race["Circuit"]["Location"]["country"],"venue":race["Circuit"]["circuitName"],"start_time":t,"status":if t>stamp{"upcoming"}else{"unknown"},"metadata":{"sessions":sessions}}),"Jolpica",stamp));
    }
    let mut note = "F1 • live positions unavailable. Latest race result only.".to_owned();
    let last = &results["MRData"]["RaceTable"]["Races"][0];
    if let Some(r) = rows.iter_mut().find(|r| r["title"] == last["raceName"])
        && let Some(list) = last["Results"].as_array()
        && !list.is_empty()
    {
        r["status"] = json!("completed");
        r["metadata"]["positions"] = json!(
            list.iter()
                .map(|v| format!(
                    "{} {}",
                    string(&v["Driver"]["givenName"]),
                    string(&v["Driver"]["familyName"])
                ))
                .collect::<Vec<_>>()
        );
    } else {
        note = "F1 • live positions and results unavailable".into()
    }

    (rows, note)
}
#[test]
fn race_weekend() {
    let race = json!({"season":"2026","round":"1","raceName":"Australian Grand Prix","date":120,"Qualifying":{"date":100},"Circuit":{"circuitName":"Albert Park","Location":{"country":"Australia"}}});
    let result = json!({"MRData":{"RaceTable":{"Races":[{"raceName":"Australian Grand Prix","Results":[{"Driver":{"givenName":"Sample","familyName":"Driver"}}]}]}}});
    let (rows, _) = formula_one(&[race], &result, |x| x["date"].as_i64(), 200);
    assert_eq!(rows[0]["metadata"]["positions"][0], "Sample Driver");
    assert_eq!(rows[0]["metadata"]["sessions"][0]["name"], "Qualifying");
    assert_eq!(rows[0]["status"], "completed");
}
#[cfg(test)]
mod tests {
    use super::*;
    #[test]
    fn game() {
        let g = json!({"id":1,"home_team":{"abbreviation":"NYK"},"visitor_team":{"abbreviation":"BOS"},"status_state":"final","home_team_score":91,"visitor_team_score":87});
        let v = nba(&g, 20).unwrap();
        assert_eq!(v["scores"], json!([91, 87]));
        assert_eq!(v["status"], "completed");
        assert!(nba(&Value::Null, 0).is_none());
    }
    #[test]
    fn mma() {
        let e = json!({"id":1,"name":"UFC 350: A vs B","status_state":"scheduled"});
        let f = json!({"event":{"id":1},"winner":{"name":"A"},"result_method":"KO"});
        assert_eq!(
            ufc(&e, 1, &[f]).unwrap()["metadata"]["fights"][0]["result"],
            "A • KO"
        );
    }
}
