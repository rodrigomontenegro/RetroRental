# Physical asset packs

RetroRental must never make a generic cartridge, disc, case, console, or controller look like a real platform-specific object. When a verified asset is unavailable, the app keeps using cover art and text.

## Required views

Every completed platform pack should provide transparent 2D assets for:

- Console: front three-quarter view and front/eject-facing view.
- Primary controller: front view, preserving the real layout and proportions.
- Game medium: front and back when relevant.
- Retail case or packaging: closed front and open/interior view when relevant.
- Regional variants when the physical design differs materially.

Images should use a neutral light source, consistent scale, no baked background, and enough resolution for tablets and future desktop builds. Logos and labels must not be reconstructed from memory.

## Accuracy gate

An asset can be marked `verified` only when its manifest records:

- Exact platform and regional variant.
- Manufacturer model or revision represented.
- Reference source and author.
- License and redistribution permission.
- Reviewer and review date.
- Notes for intentional omissions, such as serial numbers or regulatory labels.

Unverified community packs remain importable but must be labeled `community-unverified`. They never replace the built-in verified pack silently. ZIPs imported by users cannot claim `verified`; that status is reserved for project-reviewed assets bundled through the release process.

## Pack manifest

Theme and asset packages remain declarative: they cannot contain executable code. A future pack archive will contain a JSON manifest and image/audio files addressed with relative paths.

```json
{
  "formatVersion": 1,
  "id": "verified-gba-usa-v1",
  "name": "Game Boy Advance — USA",
  "platformId": "gba",
  "region": "USA",
  "status": "verified",
  "license": "SPDX-or-plain-license-name",
  "attribution": "Author and source",
  "assets": {
    "console": "console-three-quarter.webp",
    "consoleFront": "console-front.webp",
    "consoleThreeQuarter": "console-three-quarter.webp",
    "controller": null,
    "controllerFront": null,
    "mediumFront": "cartridge-front.webp",
    "mediumBack": "cartridge-back.webp",
    "caseClosed": "box-front.webp",
    "caseOpen": null
  }
}
```

Import validation must reject absolute paths, path traversal, executable files, unsupported formats, oversized archives, duplicate IDs, unknown platform IDs, and missing attribution/license fields.

## Production order

The first verified wave is NES, SNES, Mega Drive / Genesis, Game Boy, Game Boy Color, Game Boy Advance, Nintendo 64, PlayStation, and PSP.

After that, production follows the complete platform registry rather than a hard-coded visual shortlist: every practical console, handheld, arcade family, and home-computer platform is eligible. Optical, cartridge, card, floppy, cassette, arcade-board, and digital-only systems need distinct presentation rules.

## Confirmed source policy

RetroRental will use commissioned or otherwise original, reference-accurate 2D artwork with explicit redistribution rights. Imported community packs remain supported and labeled, but built-in assets require project review. The production acceptance criteria are defined in `asset-production-brief.md`.

Until a reviewed original pack exists, the app deliberately uses cover art and text instead of lookalikes.


## Editable production templates

Versioned SVG canvases and first-wave platform checklists live in
[`assets/physical-templates/v1`](../assets/physical-templates/v1/README.md).
The kit fixes canvas sizes, safe areas, alignment axes, layer names, export filenames,
reference records, and manifest fields without pretending that a generic placeholder is
an accurate product silhouette. Final artwork must replace every construction placeholder.
