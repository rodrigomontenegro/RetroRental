# RetroRental metadata proxy

Cloudflare Worker that protects the ScreenScraper developer credentials and exposes a small, normalized API to the Android app.

## Why it exists

ScreenScraper requires developer credentials on every request. Those credentials must not be committed to GitHub or embedded in an APK. The Worker stores them as encrypted Cloudflare secrets, validates requests, applies rate limiting and caches metadata responses for 30 days.

## Current endpoints

- `GET /health`: deployment health check.
- `POST /v1/game-metadata`: fetch and normalize one ROM's metadata.

Request example:

```json
{
  "platformId": "megadrive",
  "romName": "Example Game (USA).zip",
  "romSize": 1048576,
  "sha1": "0123456789abcdef0123456789abcdef01234567"
}
```

The endpoint requires `Authorization: Bearer <APP_TOKEN>`.

## Local setup — only when ScreenScraper access is available

1. Install Node.js 22 or newer.
2. Run `npm install` inside this directory.
3. Copy `.dev.vars.example` to `.dev.vars`.
4. Fill the local values. Never commit `.dev.vars`.
5. Run `npm run check`.
6. Run `npm run dev`.

## Production deployment — later

1. Create a Cloudflare account and authenticate Wrangler with `npx wrangler login`.
2. Ask ScreenScraper for developer access for RetroRental.
3. Store each secret interactively:

```bash
npx wrangler secret put SCREENSCRAPER_DEV_ID
npx wrangler secret put SCREENSCRAPER_DEV_PASSWORD
npx wrangler secret put APP_TOKEN
```

Optional member credentials can be added as `SCREENSCRAPER_USER` and `SCREENSCRAPER_USER_PASSWORD`.

4. Fill `SCREEN_SCRAPER_SYSTEM_MAP` in `wrangler.jsonc` after retrieving the official system list. It is a JSON object such as `{"megadrive": 1}`; do not guess IDs.
5. Deploy with `npm run deploy`.
6. Configure a private Android build without committing the values:

```properties
METADATA_PROXY_URL=https://your-worker.workers.dev
METADATA_PROXY_TOKEN=the_same_app_token
```

These properties belong in the local Gradle user configuration or another ignored local file.
6. Before a public release, replace the shared app token with Play Integrity attestation or another per-installation authorization mechanism.

## Security notes

- No real secret belongs in `wrangler.jsonc`, source files or GitHub Actions variables visible in logs.
- `.dev.vars` is ignored by the repository.
- ScreenScraper responses are cached to reduce latency and API usage.
- The built-in rate limiter is deliberately conservative and can be tuned at deployment time.
