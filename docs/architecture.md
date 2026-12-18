# Architecture

## Direction

RetroRental is Android-first, but rental rules and selection logic must remain portable.

The initial project contains:

- `app`: Android UI, permissions, storage access, emulator intents, and integrations.
- `core:domain`: pure Kotlin models and deterministic business rules.

As persistence and integrations arrive, they will be separated behind interfaces rather than imported into the domain module.

## Planned boundaries

- **Domain:** games, variants, platforms, shelf rules, rentals, returns, eligibility, deterministic selection.
- **Library:** Android document-tree scanning, fingerprints, conflict detection, and repositories.
- **Players:** emulator discovery, player templates, intent construction, and launch diagnostics.
- **Metadata:** provider abstraction, candidate enrichment, artwork cache, and rate limiting.
- **Achievements:** RetroAchievements identity and progress cache.
- **Themes:** validated manifest, design tokens, resource packs, and safe import/export.
- **Features:** onboarding, home, store, returns, history, and settings.

## Selection guarantees

The generator takes a cycle and seed so a shelf remains stable and reproducible. It always excludes duplicate canonical identities, uses weighted novelty, penalizes recent offers, enforces diversity when possible, and relaxes soft constraints for small libraries.

## Security

- Never execute code from themes or player templates.
- Treat imported files and remote metadata as untrusted.
- Store service secrets with Android Keystore.
- Never log ROM paths, hashes, credentials, or API keys in release builds.
- Request storage grants only for user-selected trees.
