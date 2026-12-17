pub fn number(key: &str, default: u64) -> u64 {
    std::env::var(key)
        .ok()
        .and_then(|s| s.parse().ok())
        .unwrap_or(default)
        .clamp(1, 86400)
}
pub fn enabled(key: &str, default: bool) -> bool {
    std::env::var(key).map(|s| s == "true").unwrap_or(default)
}
