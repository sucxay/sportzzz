use crate::{error::*, models::*, services::Service};
use axum::{
    Json, Router,
    extract::{Path, Query, State},
    http::StatusCode as Code,
    routing::get,
};
use serde_json::{Value, json};
use std::{collections::HashMap, sync::Arc};
pub fn app(demo: bool) -> Router {
    Router::new()
        .route(
            "/health",
            get(move || async move { Json(json!({"status":"ok","demo":demo})) }),
        )
        .route("/api/v1/{group}/{kind}", get(list))
        .fallback(|| async { fail(Code::NOT_FOUND, "Route not found") })
        .with_state(Arc::new(Service::new(demo)))
}
async fn list(
    State(s): State<Arc<Service>>,
    Path((group, kind)): Path<(String, String)>,
    Query(q): Query<HashMap<String, String>>,
) -> Reply {
    let sport = if group == "events" {
        q.get("sport").map(String::as_str).unwrap_or("all")
    } else if SPORTS.contains(&group.as_str()) {
        &group
    } else {
        return fail(Code::NOT_FOUND, "Unknown sport");
    };
    let invalid = || {
        fail(
            Code::BAD_REQUEST,
            "Check sport, from/to UTC seconds, page and limit (1–500)",
        )
    };
    if sport != "all" && !SPORTS.contains(&sport) {
        return invalid();
    }
    let num = |k: &str, d: i64| q.get(k).map_or(Some(d), |x| x.parse::<i64>().ok());
    let (Some(from), Some(to), Some(page), Some(limit)) = (
        num("from", 0),
        num("to", i64::MAX),
        num("page", 1),
        num("limit", 100),
    ) else {
        return invalid();
    };
    if from < 0 || from >= to || !(1..=500).contains(&limit) || !(1..=100000).contains(&page) {
        return invalid();
    }
    let mode = kind.as_str();
    let detail = !matches!(
        mode,
        "all" | "schedule" | "upcoming" | "results" | "today" | "live"
    );
    if group != "events" && !matches!(mode, "schedule" | "results" | "live") {
        return fail(Code::NOT_FOUND, "Unknown route");
    }
    let sport = if detail && sport == "all" {
        match kind.split_once('-') {
            Some((prefix, _)) if SPORTS.contains(&prefix) => prefix,
            _ => return fail(Code::NOT_FOUND, "Event not found"),
        }
    } else {
        sport
    };
    let live = matches!(mode, "live" | "all" | "today") || detail;
    let (a, b, c) = tokio::join!(
        s.load(0, sport, live),
        s.load(1, sport, live),
        s.load(2, sport, live)
    );
    let mut rows: Vec<Value> = vec![];
    let mut warnings = vec![];
    for (data, w) in [a, b, c] {
        rows.extend(data);
        warnings.extend(w)
    }
    if detail {
        return match rows.into_iter().find(|v| v["id"] == kind) {
            Some(v) => (Code::OK, Json(v)),
            None if !warnings.is_empty()
                && !s.demo
                && warnings.iter().any(|x| x.contains("unavailable •")) =>
            {
                fail(Code::SERVICE_UNAVAILABLE, "Provider unavailable")
            }
            None => fail(Code::NOT_FOUND, "Event not found"),
        };
    }
    rows.retain(|v| {
        let t = v["start_time"].as_i64().unwrap_or_default();
        (from..to).contains(&t)
            && match mode {
                "today" => t / 86400 == now() / 86400,
                "live" => v["status"] == "live" && v["stale"] != true,
                "results" => v["status"] == "completed",
                "schedule" | "upcoming" => v["status"] == "upcoming",
                _ => true,
            }
    });
    rows.sort_by_key(|v| v["start_time"].as_i64());
    if mode == "results" {
        rows.reverse()
    }
    let total = rows.len();
    let events: Vec<_> = rows
        .into_iter()
        .skip(((page - 1) * limit) as usize)
        .take(limit as usize)
        .collect();
    (
        Code::OK,
        Json(json!({"events":events,"total":total,"page":page,"warnings":warnings,"demo":s.demo})),
    )
}
