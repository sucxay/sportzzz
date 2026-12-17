use serde_json::{Value, json};
pub const SPORTS: [&str; 3] = ["f1", "nba", "ufc"];
pub fn now() -> i64 {
    std::time::SystemTime::now()
        .duration_since(std::time::UNIX_EPOCH)
        .unwrap_or_default()
        .as_secs() as i64
}
pub fn event(mut row: Value, source: &str, stamp: i64) -> Value {
    let mut base = json!({"data_source":source,"last_updated":stamp,"scores":[],"participants":[],"subtitle":"","venue":"","metadata":{},"end_time":null,"image_url":null});
    base.as_object_mut()
        .unwrap()
        .append(row.as_object_mut().unwrap());
    base
}
pub fn demo(anchor: i64) -> Vec<Value> {
    let rows: Vec<Value> = serde_json::from_str(include_str!(
        "../../../android/app/src/main/assets/demo.json"
    ))
    .unwrap();
    rows.into_iter()
        .map(|mut v| {
            v["start_time"] = json!(anchor + v["start_time"].as_i64().unwrap());
            if let Some(a) = v["metadata"]["sessions"].as_array_mut() {
                for s in a {
                    s["time"] = json!(anchor + s["time"].as_i64().unwrap());
                }
            }
            event(v, "Demo", anchor)
        })
        .collect()
}
