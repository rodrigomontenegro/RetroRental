# RetroRental

RetroRental is an Android-first retro game launcher that turns a large ROM library into a small, rotating video-rental shelf.

Instead of exposing an endless backlog, the app periodically offers a constrained and diverse selection of games. Players rent a limited number, launch them through emulators already installed on the device, and return them as completed, abandoned, or unfinished.

## Product principles

- The full ROM library stays out of the normal browsing flow.
- Weekly selections prioritize unseen games while allowing previous offers to return.
- Selection balances genres and avoids duplicate regional revisions or ROM variants.
- ROMs and emulators are never bundled with the app.
- Emulator launch definitions are extensible and importable.
- Metadata, artwork, and RetroAchievements data are fetched lazily.
- Themes are declarative, importable, and safe.
- Touch and gamepad navigation are first-class.
- Hardware, cartridge, disc, and case artwork must be platform-accurate.

## Initial platforms

NES, SNES, Mega Drive / Genesis, Game Boy, Game Boy Color, Game Boy Advance, Nintendo 64, PlayStation, and PSP.

The platform registry is designed to expand to every system supported by an externally launchable emulator.

## Status

Early MVP development.

The first vertical slice covers:

1. First-run onboarding.
2. Platform and ROM folder configuration.
3. Local library import.
4. A constrained rotating store selection.
5. Renting and returning games.
6. Launching ROMs through configurable Android emulator intents.

See [docs/product-spec.md](docs/product-spec.md) once the initial project foundation is merged.

## Legal note

RetroRental does not provide games, BIOS files, emulators, commercial artwork, or platform credentials. Users are responsible for the files and services they configure.
