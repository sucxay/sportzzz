use std::time::{Duration, Instant};
#[derive(Default)]
pub struct Slot<T> {
    pub value: Option<T>,
    pub stamp: Option<Instant>,
    pub retry: Option<Instant>,
    pub warning: Option<String>,
}
impl<T> Slot<T> {
    pub fn fresh(&self, ttl: u64) -> bool {
        self.retry.is_some_and(|r| r > Instant::now())
            || self
                .stamp
                .is_some_and(|s| s.elapsed() < Duration::from_secs(ttl))
    }
    pub fn set(&mut self, v: T) {
        self.value = Some(v);
        self.stamp = Some(Instant::now());
        self.retry = None;
        self.warning = None
    }
}
#[test]
fn expiry() {
    let mut s = Slot::default();
    assert!(!s.fresh(1));
    s.set(1);
    assert!(s.fresh(1));
    assert!(!s.fresh(0));
}
