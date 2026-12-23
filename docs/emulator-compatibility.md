# Emulator compatibility

All rows await real hardware testing. Desktop JVM tests cover planning and validation.
An installed package, a resolved activity and an accepted intent each provide different evidence.
Only the person running a test can confirm reaching gameplay for that particular setup.

| Candidate | First request | Hardware status |
| --- | --- | --- |
| Dolphin and Beta | MAIN, AutoStartFile URI, main then TV activity | Pending |
| Dolphin Handheld and MMJR variants | VIEW with AutoStartFile, optional local path | Pending |
| Cemu and Odin | VIEW with data URI to the emulation activity | Pending |
| Yuzu and EA | TECH_DISCOVERED with data URI to the emulation activity | Pending |
| RetroArch, aarch64 and ra32 | MAIN to RetroActivityFuture with ROM, LIBRETRO and config extras | Pending |
| Custom apps | Package-scoped VIEW or user-selected mode | Pending |

Template references from [GameCube](https://github.com/TapiocaFox/Daijishou/blob/main/platforms/NintendoGameCube.json),
[Wii U](https://github.com/TapiocaFox/Daijishou/blob/main/platforms/NintendoWiiU.json)
and [Switch](https://github.com/TapiocaFox/Daijishou/blob/main/platforms/NintendoSwitch.json)
are starting points. Variants may expose different activities. RetroRental never clears
another task, kills an emulator or assumes that returning to the launcher indicates success.

## Setup and recovery

In onboarding or Biblioteca, select a platform and emulator. Use Opciones de lanzamiento
to override the defaults per platform and player. These settings stay outside the app's
manual backup. Only select trusted applications. Custom VIEW accepts an optional activity
and MIME type. MAIN sends a string extra (default ROM). An activity beginning with a dot
is relative to the selected package. App-only mode sends no game. Reset and save to revert.

Install the core in the target RetroArch build first. Enter a core filename relative to
its private cores directory or an absolute .so path and optionally an absolute .cfg path.
Defaults use the package data directory and Android/data/<package>/files/retroarch.cfg
under primary storage. Android isolation prevents reliable inspection of another app's cores.
Start with a content URI. If the build requires a path, explicitly enable local path mode
and grant the emulator its own filesystem access. Only primary storage and recognized
removable volumes from ExternalStorageProvider can be translated. Use URI mode for other providers.

The launcher checks readability and attaches a temporary read grant via ClipData,
including for URI extras. Re-select stale or previously auto-detected folders if access
fails. Newly detected child folders retain their parent tree grant. A path alone conveys
no permission. If a component is unavailable, applicable templates try package VIEW.
After dispatch the launcher stops trying. A menu-only fallback never counts as a game.
After permission errors, check the folder and emulator permissions before retrying.

## Manual matrix

For each row record device model, Android release, emulator build, platform, storage type,
selected mode, result and Back behavior. Test a cold start and a running emulator.

1. Install, disable and reinstall the emulator. Check discovery on returning to RetroRental.
2. Open without a sample. Check that no gameplay confirmation appears.
3. Test a legal sample via Probar. Report yes only after reaching gameplay. Dismiss for unknown.
4. Repeat with internal and removable storage, revoked folder permission, a missing core
   and an invalid activity. Check recovery, shared-folder access and rental preservation.
5. Return using Back. Check for duplicate activities, lost progress and task switching.
6. Export the compatibility report under Settings. Review it before sharing.
   Version 2 includes device model, Android version, counts, known emulators and the last
   in-memory outcome. Custom selections appear as custom. The route identifies the
   dispatched method or the initial attempted method on fallback. No game URI, filename,
   hash, core path, custom component, exception text or credential belongs in launch data.

Run `gradle test assembleDebug` for the automated checks. Android resolver behavior,
permission propagation and gameplay all require the device checks above.
