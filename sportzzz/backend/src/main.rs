#[tokio::main]
async fn main() {
    #[cfg(feature = "online")]
    {
        dotenvy::dotenv().ok();
        tracing_subscriber::fmt().json().init();
    }
    let addr = std::env::var("BIND").unwrap_or_else(|_| "127.0.0.1:8080".into());
    let listener = tokio::net::TcpListener::bind(&addr)
        .await
        .expect("bind server");
    let router = sportzzz::app(sportzzz::config::enabled("DEMO", true));
    #[cfg(feature = "online")]
    let router = router.layer(tower_http::trace::TraceLayer::new_for_http());
    tracing::info!(%addr,"listening");
    axum::serve(listener, router).await.unwrap();
}
