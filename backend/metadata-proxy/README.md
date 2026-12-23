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

The endpoint requires a signed installation request. See enrollment below.

## Local setup — only when ScreenScraper access is available

1. Install Node.js 22 or newer.
2. Run `npm install` inside this directory.
3. Copy `.dev.vars.example` to `.dev.vars`.
4. Fill the local values. Never commit `.dev.vars`.
5. Run `npm run check`.
6. Run `npm run dev`.

## Production deployment

1. Create a Cloudflare account and authenticate Wrangler with `npx wrangler login`.
2. Ask ScreenScraper for developer access for RetroRental.
3. Store each secret interactively:

```bash
npx wrangler secret put SCREENSCRAPER_DEV_ID
npx wrangler secret put SCREENSCRAPER_DEV_PASSWORD
npx wrangler secret put APP_TOKEN
```

Optional member credentials can be added as `SCREENSCRAPER_USER` and `SCREENSCRAPER_USER_PASSWORD`.

4. Keep the system map empty for automatic discovery. Add verified overrides only when necessary.
5. Run `npm run check` and `npm run deploy`. Verify GET /health and expect HTTP 401 on an anonymous metadata POST. Deploy before rolling out Android. Legacy bearer clients will stop working.

## Enrollment for controlled distribution

Use a random high-entropy APP_TOKEN. The operator needs a secure copy of this secret. Cloudflare does not return its value. Rotate it if it was ever included in an APK. Rotation invalidates all grants.

1. Open Settings in RetroRental and copy the public installation ID. Verify the requester through a trusted channel.
2. On a trusted operator machine with APP_TOKEN supplied by a secret manager, run
   `node grant.mjs '<installation ID>'` from this directory. Return only the output code.
3. Save the code in Settings. Open a game and refresh its metadata to verify access. Removing the code disables future requests. Reinstalling generates a new identity.

The ID is base64(SHA-256(SPKI)). The grant is an HMAC bound to this ID.
Android signs the route, Unix timestamp and exact JSON bytes using a non-exportable
RSA key. Only the grant is stored in preferences. Keep device time synchronized.
A captured request can be repeated within 90 seconds. TLS, IP throttling and the
metadata cache limit exposure. Grants persist until root rotation. This manual
flow does not attest app integrity or support individual server-side revocation.

## Device checks still needed

Test on API 26 and a current Android device. Record OS, model and emulator version
with a sanitized diagnostic report. Verify enrollment, restart, metadata refresh,
disable, reinstall and rejection of the old code. Confirm emulator launch and
return preserve the rental and that diagnostic exports contain no enrollment data.
