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

The functional MVP now covers onboarding, multiple ROM folders, incremental import and duplicate review, the rotating rental loop, emulator discovery and launching, lazy metadata states, optional RetroAchievements, and importable themes.

The first permanently signed Android release is published. Remaining release gates are verified platform-accurate physical asset sources and broader device testing.

See [docs/product-spec.md](docs/product-spec.md) for the product roadmap.

Illustrators can start from the editable
[physical asset template kit](assets/physical-templates/v1/README.md), which includes
SVG canvases and platform checklists for the nine systems in the first production wave.

## Legal note

RetroRental does not provide games, BIOS files, emulators, commercial artwork, or platform credentials. Users are responsible for the files and services they configure.

See the [emulator compatibility matrix and device test plan](docs/emulator-compatibility.md).
