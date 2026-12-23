# RetroRental physical asset template kit v1

Editable SVG canvases for producing consistent, reference-accurate hardware, controller, cartridge, disc, UMD, box, and case art.

These files define **canvas size, safe area, alignment, layer names, and export filenames**. Their dashed placeholder shapes are construction guides only; they are deliberately not representations of real products.

## Workflow

1. Pick a platform kit under `initial-wave/` and then identify the exact region, model, and revision.
2. Copy the listed SVG canvases into your working folder. Open them in Inkscape, Illustrator, Affinity Designer, or another SVG-capable editor.
3. Put final vector or raster artwork in `01 ARTWORK — DRAW HERE`. Use `02 OPTIONAL SHADOW` only for a restrained neutral shadow.
4. Measure from physical hardware or reliable measurement sources. Preserve the real aspect ratio; never stretch an object to fill the safe area.
5. Record every source and its role in `references.template.json`. Do not trace or redistribute third-party photographs.
6. Hide layers `90`, `98`, and `99`, then export transparent WebP or PNG at the SVG's native pixel size.
7. Assemble only the raster exports and a completed `manifest.json` into the importable ZIP. SVG source files remain in the production archive, not the app pack.

## Scale rules

- The cyan rectangle is the maximum safe area. Shadows must remain inside it.
- Magenta axes mark optical centre, not necessarily the product's centre of mass.
- Front views are straight-on. Three-quarter views use a consistent neutral perspective and must not exaggerate depth.
- Leave transparent breathing room instead of cropping antennas, cables, shoulder buttons, box flaps, or disc edges.
- The longest side is always at least 2048 px except the 1800 px side of portrait canvases; portrait canvases are 2400 px tall.

## Compatibility

Legacy manifest keys `console` and `controller` remain aliases. New packs can additionally provide `consoleFront`, `consoleThreeQuarter`, and `controllerFront`.
