# ScreenScraper access request

RetroRental uses ScreenScraper only for lazy, on-demand metadata and artwork. The Android app never contains the developer credentials; a rate-limited Cloudflare Worker stores them as encrypted secrets and caches successful responses for 30 days.

## Owner steps

1. Create or confirm a personal ScreenScraper account at https://api.screenscraper.fr/membreinscription.php.
2. Sign in and open the official WebAPI forum: https://www.screenscraper.fr/forumsujets.php?frub=12&numpage=0.
3. Create a new topic requesting developer credentials. Do not publish passwords or API credentials in the topic.
4. Link the public project: https://github.com/rodrigomontenegro/RetroRental.
5. Wait for the ScreenScraper team to issue a developer ID and developer password.
6. Store those values directly as Cloudflare Worker secrets. Never paste them into GitHub, an APK, an issue, or a chat.

ScreenScraper's official documentation states that API integrations must be free/distributed unless separately authorized, and that developers should present their software in the forum to receive developer credentials. RetroRental is a free frontend and does not distribute ROMs, BIOS files, emulators, or ScreenScraper credentials.

## Suggested forum post

**Title:** Developer API access request — RetroRental Android frontend

**Body:**

> Hello ScreenScraper team,
>
> I am developing RetroRental, a free and open-source Android frontend for legally owned retro-game libraries:
> https://github.com/rodrigomontenegro/RetroRental
>
> RetroRental presents a small rotating “video rental store” selection instead of scraping or browsing the user's entire collection. It launches ROMs through emulators already installed by the user and does not distribute ROMs, BIOS files, emulators, or commercial assets.
>
> The ScreenScraper integration is deliberately lazy: it requests metadata only for the current store selection and active rentals. Successful responses are cached for 30 days. Developer credentials are stored only as encrypted Cloudflare Worker secrets and are never embedded in the Android APK. The Worker also enforces a conservative rate limit.
>
> Could you please review the project and provide developer API credentials for the software name `RetroRental`?
>
> Thank you.

## Deployment values

After approval, the Worker needs:

- `SCREENSCRAPER_DEV_ID`
- `SCREENSCRAPER_DEV_PASSWORD`
- `APP_TOKEN`, generated locally as a long random value

Personal ScreenScraper member credentials are optional and should not be shared by a public deployment. The Worker automatically retrieves and caches the official system list; manual system IDs are only needed for ambiguous matches.

## Cloudflare steps after approval

From `backend/metadata-proxy`:

```bash
npm install
npx wrangler login
npx wrangler secret put SCREENSCRAPER_DEV_ID
npx wrangler secret put SCREENSCRAPER_DEV_PASSWORD
npx wrangler secret put APP_TOKEN
npm run deploy
```

Follow the [Worker deployment and enrollment guide](../backend/metadata-proxy/README.md). Keep all three secrets outside Android builds.
