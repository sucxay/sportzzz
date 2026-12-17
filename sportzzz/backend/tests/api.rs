use axum::{
    body::{Body, to_bytes},
    http::Request,
};
use serde_json::Value;
use tower::ServiceExt;
async fn call(path: &str) -> (u16, Value) {
    let response = sportzzz::app(true)
        .oneshot(Request::builder().uri(path).body(Body::empty()).unwrap())
        .await
        .unwrap();
    (
        response.status().as_u16(),
        serde_json::from_slice(&to_bytes(response.into_body(), 100000).await.unwrap()).unwrap(),
    )
}
#[tokio::test]
async fn routes() {
    assert_eq!(call("/health").await.1["demo"], true);
    for sport in ["nba", "f1", "ufc"] {
        for path in ["results", "schedule", "live"] {
            let (code, data) = call(&format!("/api/v1/{sport}/{path}")).await;
            assert_eq!(code, 200);
            assert_eq!(data["events"][0]["sport"], sport);
        }
    }
    for path in ["today", "upcoming", "results", "live"] {
        assert_eq!(call(&format!("/api/v1/events/{path}")).await.0, 200);
    }
    assert_eq!(call("/api/v1/events/nba-1").await.1["data_source"], "Demo");
}
#[tokio::test]
async fn validation() {
    for query in ["limit=0", "from=50&to=2", "page=-1", "sport=tennis"] {
        assert_eq!(call(&format!("/api/v1/events/all?{query}")).await.0, 400);
    }
    assert_eq!(call("/api/v1/events/missing").await.0, 404);
    assert_eq!(
        call("/api/v1/events/all?sport=nba&limit=1&page=2").await.1["events"]
            .as_array()
            .unwrap()
            .len(),
        1
    );
}

#[cfg(not(feature = "online"))]
#[tokio::test]
async fn unavailable_is_never_demo() {
    let res = sportzzz::app(false)
        .oneshot(
            Request::builder()
                .uri("/api/v1/events/live")
                .body(Body::empty())
                .unwrap(),
        )
        .await
        .unwrap();
    let data: Value =
        serde_json::from_slice(&to_bytes(res.into_body(), 10000).await.unwrap()).unwrap();
    assert_eq!(data["demo"], false);
    assert_eq!(data["total"], 0);
    assert_eq!(data["warnings"].as_array().unwrap().len(), 3);
}
