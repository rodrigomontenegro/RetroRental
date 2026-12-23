# Original physical asset production brief

## Objective

Create reference-accurate, original 2D illustrations for RetroRental. The work must represent real hardware and media faithfully without tracing or redistributing third-party artwork. The illustrator must grant RetroRental the right to redistribute the final raster assets in the app and in public asset packs.

## First production wave

1. Nintendo Entertainment System
2. Super Nintendo / Super Famicom
3. Mega Drive / Genesis
4. Game Boy
5. Game Boy Color
6. Game Boy Advance
7. Nintendo 64
8. PlayStation
9. PlayStation Portable

Regional designs are separate deliverables whenever console shell, controller, cartridge, disc, or retail packaging differs materially.

## Deliverables per platform

- Console or handheld: front three-quarter and front/eject-facing views.
- Primary controller: straight-on front view where applicable.
- Game medium: front and back.
- Retail packaging: closed front and open/interior view where applicable.
- Editable source file with organized layers.
- Transparent WebP or PNG exports, at least 2048 px on the longest side.
- Completed `manifest.json` using the asset-pack format.
- Reference sheet listing every physical source used.
- Signed or explicit written license covering redistribution and modification.

## Visual rules

- Orthographic proportions and button placement must match the represented revision.
- Use a neutral, consistent light direction and restrained shadows.
- Do not invent ports, labels, seams, screws, buttons, or packaging geometry.
- Do not mix regional revisions in one asset.
- Product logos and label text require a deliberate legal review; omit uncertain markings rather than approximating them.
- Serial numbers and owner-specific wear must be omitted.
- No baked background, room scene, character, hand, or perspective effect outside the agreed view.
- The result should read clearly at small Android sizes without becoming a cartoon caricature.

## Verification gate

A pack is accepted only after:

- Platform, region, model, and revision are identified.
- Silhouette and major measurements are compared with at least two independent physical references.
- Controls, ports, seams, fasteners, and media shape are reviewed.
- Source and export files match.
- License and attribution fields are complete.
- The pack imports successfully into RetroRental.
- A reviewer signs off with their name and review date.

Imported packs remain labeled as imported. Only assets reviewed and bundled by the project can receive the built-in `verified` designation.

## Recommended production sequence

Start with Game Boy Advance as the reference pack because it combines a handheld shell, controls, cartridge, and cardboard packaging without a separate controller. Use it to lock scale, lighting, line weight, filenames, manifest conventions, and review workflow before producing the other eight systems.


## Starter template kit

Use the editable [physical asset template kit](../assets/physical-templates/v1/README.md)
for the first production wave. It contains native-size SVG canvases for hardware,
controllers, cartridges, optical discs, UMDs, plastic cases, cardboard boxes, and
measurement/reference sheets, plus per-platform manifests and evidence checklists.
The templates standardize production geometry only; dashed placeholders must be replaced
using verified references for the exact model, region, and revision.
