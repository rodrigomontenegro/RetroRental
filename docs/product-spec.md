# RetroRental product specification

## Problem

Large retro ROM libraries create an infinite-backlog problem. Traditional frontends optimize for browsing the entire collection, which can make choosing a game harder than playing one.

RetroRental deliberately constrains choice by presenting a rotating video-rental shelf.

## Core loop

1. Configure platforms, ROM folders, and installed emulators.
2. Import the local library without modifying source files.
3. Generate a stable weekly shelf.
4. Rent up to three games.
5. Launch rented games through an external emulator.
6. Return a game as completed, abandoned, or unfinished.
7. Choose a replacement from the existing shelf.
8. Refresh the shelf only when the configured period changes.

Returning a game never rerolls the shelf.

## Default rules

- Five offered games per enabled platform.
- Three simultaneous rentals.
- Fixed weekly refresh.
- Previously offered games remain eligible.
- Never-offered games receive a strong selection weight.
- Recently offered games receive a temporary penalty, not a permanent ban.
- Maximum two games of the same primary genre per platform when the library allows it.
- Maximum one game from the same franchise per platform when the library allows it.
- Completed games remain excluded until the user enables replay.
- Abandoned games return after four refresh cycles.

## Game identity and ROM variants

The data model separates a game from its ROM files.

A possible conflict is presented with filename, title, platform, region, language, revision, file size, path, hash, and detected hack or translation labels.

The user can:

- Keep only the first file.
- Keep only the second file.
- Keep both as versions of one game.
- Treat them as separate games.
- Exclude the files until later review.

Excluding a ROM never deletes or modifies it.

When files are versions of one game, the weekly generator treats them as one canonical game and launches the preferred version. When a hack is declared a separate game, it receives a separate canonical identity.

## Library scanning

- Persist user-selected directory access through Android's Storage Access Framework.
- Run a non-blocking incremental scan at startup.
- Compare URI, filename, size, and modification time before hashing.
- Hash new files and possible conflicts.
- Auto-import unambiguous additions.
- Queue ambiguous additions for review.
- Mark missing files unavailable while retaining history.
- Provide full and per-platform manual rescans.

## Metadata pipeline

Do not scrape the full library.

1. Build a weighted candidate pool locally.
2. Request lightweight metadata for the candidates.
3. Enforce genre, franchise, and duplicate constraints.
4. Commit the stable shelf.
5. Download artwork only for the final shelf, active rentals, and conflict review.
6. Cache successful results.

Planned providers: ScreenScraper, TheGamesDB, RetroAchievements enrichment, and local media.

## RetroAchievements

The frontend may identify supported ROM hashes and display game achievements, user progress, mastery, and hardcore state through the Web API.

Achievements are unlocked by a compatible emulator, not by RetroRental. On returning from the emulator, the frontend refreshes progress. Mastery may prompt the user to mark a rental completed, but never returns it automatically.

## Emulator compatibility

Platforms and players are independent.

A player definition contains:

- Android package and activity.
- Intent action.
- ROM path or content URI.
- MIME type.
- Extras and flags.
- Accepted file extensions.
- Optional process handling behavior.

Ship built-in templates, detect installed packages, allow per-platform and per-game overrides, provide a launch test, and allow safe import/export of community templates.

Android accepting an intent establishes dispatch only. A user can separately report whether a test reached gameplay. See the [compatibility matrix and device test plan](emulator-compatibility.md).

Emulator intents are launched from the visible Android activity so compatible emulators remain in the same task and Back returns to RetroRental. Future launcher integration may add an optional Android Home mode and a lightweight return action for emulators that force a separate task; never force-close emulator processes or create duplicate tasks merely to simulate continuity.

## Initial platforms

- NES
- SNES
- Mega Drive / Genesis
- Game Boy
- Game Boy Color
- Game Boy Advance
- Nintendo 64
- PlayStation
- PSP

The registry must support custom systems immediately. Accurate visual packs will expand to every practical emulated console, arcade family, and home-computer platform.

## Visual direction

- Minimal 2D interface.
- No walking characters or simulated 3D store.
- Game artwork is the primary visual content.
- Accurate region-aware console, controller, cartridge, disc, and case assets.
- Never substitute an inaccurate lookalike. Until an accurate pack exists, use flat cover art and text.
- A short, skippable car animation represents travel between Home and Store.
- Support reduced motion.

## Themes

Themes are declarative packages and cannot execute code.

Planned customization includes colors, typography, backgrounds, icons, sounds, travel animations, card and shelf layouts, accurate platform assets, and density. Themes support preview, import, export, validation, recovery from broken packages, and future community distribution.

## First-run flow

1. Welcome and legal explanation.
2. Language, input, and accessibility.
3. Theme choice or import.
4. Platform selection.
5. ROM folder grants.
6. Incremental scan.
7. Optional metadata and RetroAchievements services.
8. Conflict and variant review.
9. Emulator selection and launch tests.
10. Rental rules and refresh schedule.
11. First lazy metadata fetch and shelf generation.
12. Car transition into the store.

Every step autosaves. Users may defer accounts, conflicts, or emulator setup; incomplete content remains excluded from rentals until ready.

## MVP milestones

- [x] Android and portable-domain foundation.
- [x] Persisted onboarding.
- [x] SAF folder scanning, multiple folders, and visible background progress.
- [x] Game identity and conflict review.
- [x] Player registry and emulator launch tests.
- [x] Stable shelf, rental, return, and history.
- [x] Lazy metadata pipeline, cache, status, provider attribution, and per-game retry.
- [x] Optional RetroAchievements profile and recent-activity display.
- [x] Declarative theme foundation with import, export, and editor.
- [x] Versioned app-data backup and restore without ROMs or account credentials.
- [x] In-app signed release checks and privacy-safe device diagnostics.
- [x] Same-task emulator return flow where the external emulator permits it.
- [ ] Accurate initial platform assets. The technical rules are defined in `physical-asset-packs.md`; bundling waits for a verified source and redistribution policy.
- [x] Permanent Android signing identity and signed GitHub release APK.
- [ ] Broader Android device and emulator compatibility matrix. A privacy-safe diagnostic report can now be exported from Settings to collect device results without ROM paths, filenames, hashes, or credentials.
