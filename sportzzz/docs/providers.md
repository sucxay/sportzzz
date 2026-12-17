# Provider setup and limits

The Android app connects to https://sportzzz-gu1p.onrender.com/ by default. Settings → Use demo switches to local fixtures. The backend separately defaults to DEMO=true. Set DEMO=false for real feeds. Missing keys leave the affected sport unavailable. The server never replaces a failed provider with simulated scores.

## Formula 1

[Jolpica documentation](https://github.com/jolpica/jolpica-f1/blob/main/docs/README.md) describes the Ergast-compatible API. The [current calendar](https://api.jolpi.ca/ergast/f1/current.json) and [last result](https://api.jolpi.ca/ergast/f1/current/last/results.json) returned JSON through the research browser. The adapter uses the current season, including practice, sprint and qualifying times when supplied. Earlier races without classification are marked unknown. The latest race is the only classification fetched. Public requests need no key. The [published unauthenticated limits](https://github.com/jolpica/jolpica-f1/blob/main/docs/rate_limits.md) are 4 per second and 500 per hour. Default retrieval interval is 15 minutes. Publication delay is unspecified.

[OpenF1](https://openf1.org/docs/) offers historical data from 2023 for free and paid real-time access. A [sessions query](https://api.openf1.org/v1/sessions?year=2024) advertised JSON but its response body could not be inspected. No live F1 adapter is enabled. Driver positions in live mode are fixture-only.

## NBA and UFC

1. Create an account at [BALLDONTLIE](https://app.balldontlie.io/). Copy the API key from your account into BDL_KEY in backend/.env. Keep this file untracked. The server sends the key directly in the Authorization header.
2. For NBA games and MMA events the free tier lists 5 requests per minute. The server caps combined attempts at 5 in a rolling 61 seconds. Do not share this quota with another running instance.
3. Leave MMA_FIGHTS=false on the free tier. For fight cards, enable an MMA ALL-STAR or higher subscription in the dashboard, set MMA_FIGHTS=true and restart. NBA and MMA subscriptions are separate.
4. Check /api/v1/events/all for warnings. Confirm the dashboard grants the requested endpoints. If a key is rejected, correct it and restart.

[NBA games](https://nba.balldontlie.io/) are documented as real-time during play. The server reads /v1/games with start_date, end_date and per_page=100 spanning three days back through five days ahead. It uses status_state, datetime, team abbreviations, scores, period, time and available quarterly scores. No venue or logo rights are assumed. The UI uses abbreviations.

[MMA docs](https://mma.balldontlie.io/) describe /mma/v1/events with year and /mma/v1/fights with event_ids[]. The server filters current-year events by UFC title and optionally requests the four nearest cards. It exposes the supplied status, card segments, main matchup, weight, winner and method. No round-by-round freshness guarantee was verified. A live label requires an explicit in_progress state. Both sports use at most the first 100 records per request. The research browser could not retrieve authenticated responses. These adapters are provisional and need verification with a real key.

[API-Sports MMA](https://api-sports.io/sports/mma) offers 100 free requests per day. That quota cannot support continuous minute-by-minute polling. Detailed documentation was inaccessible here, so this provider is not integrated.

## Cache and retries

LIVE_TTL defaults to 60 seconds and SCHEDULE_TTL to 900 seconds. F1 uses at least 120 seconds. Each sport has one shared snapshot and a lock to coalesce concurrent refreshes. The live and combined routes request the shorter freshness window for NBA and UFC. TIMEOUT is seconds per HTTP attempt. Transport failures and server errors allow two retries after 600 and 1200 ms. HTTP 429 ends the request without an immediate retry. A failed feed is held for 60 seconds before another attempt. Android keeps its previous snapshot in memory on transport errors. Refresh intervals do not guarantee that upstream scores change at that frequency.
