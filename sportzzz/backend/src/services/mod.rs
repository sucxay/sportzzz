use crate::{cache::Slot, config::number, models::*, providers::Provider};
use serde_json::Value;
use std::time::{Duration, Instant};
use tokio::sync::Mutex;
pub struct Service {
    pub demo: bool,
    fixtures: Vec<Value>,
    provider: Provider,
    slots: [Mutex<Slot<Vec<Value>>>; 3],
}
impl Service {
    pub fn new(demo_mode: bool) -> Self {
        Self {
            demo: demo_mode,
            fixtures: demo(now()),
            provider: Provider::default(),
            slots: Default::default(),
        }
    }
    pub async fn load(
        &self,
        index: usize,
        selected: &str,
        live: bool,
    ) -> (Vec<Value>, Option<String>) {
        let sport = SPORTS[index];
        if selected != "all" && selected != sport {
            return Default::default();
        }
        if self.demo {
            return (
                self.fixtures
                    .iter()
                    .filter(|v| v["sport"] == sport)
                    .cloned()
                    .collect(),
                None,
            );
        }
        let mut slot = self.slots[index].lock().await;
        let ttl = if sport == "f1" {
            number("SCHEDULE_TTL", 900).max(120)
        } else if live {
            number("LIVE_TTL", 60).max(60)
        } else {
            number("SCHEDULE_TTL", 900).max(60)
        };
        if !slot.fresh(ttl) {
            match self.provider.fetch(sport).await {
                Ok((rows, warn)) => {
                    slot.set(rows);
                    slot.warning = warn;
                }
                Err(e) => {
                    tracing::warn!(sport,%e,"provider failed");
                    slot.retry = Some(Instant::now() + Duration::from_secs(60));
                    slot.warning = Some(format!("{} unavailable • {e}", sport.to_uppercase()));
                    if let Some(rows) = &mut slot.value {
                        for row in rows {
                            row["stale"] = Value::Bool(true);
                        }
                    }
                }
            }
        }
        (slot.value.clone().unwrap_or_default(), slot.warning.clone())
    }
}
