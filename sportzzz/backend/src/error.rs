use axum::{Json, http::StatusCode};
use serde_json::{Value, json};
pub type Reply = (StatusCode, Json<Value>);
pub fn fail(code: StatusCode, msg: &str) -> Reply {
    (
        code,
        Json(json!({"error":{"code":code.as_u16(),"message":msg}})),
    )
}
