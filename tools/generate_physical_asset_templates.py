#!/usr/bin/env python3
"""Generate the editable SVG starter kit for RetroRental physical assets."""

from __future__ import annotations

import json
from pathlib import Path


ROOT = Path(__file__).resolve().parents[1]
OUTPUT = ROOT / "assets" / "physical-templates" / "v1"


CANVASES = {
    "console-front": (2400, 1600, "Console — straight front/eject view", "hardware"),
    "console-three-quarter": (2400, 1600, "Console — front three-quarter view", "hardware"),
    "handheld-front": (2400, 1600, "Handheld — straight front view", "hardware"),
    "handheld-three-quarter": (2400, 1600, "Handheld — front three-quarter view", "hardware"),
    "controller-front": (2400, 1400, "Controller — straight front view", "controller"),
    "cartridge-front": (1800, 2400, "Cartridge/card — front view", "cartridge"),
    "cartridge-back": (1800, 2400, "Cartridge/card — back view", "cartridge"),
    "optical-disc-front": (2048, 2048, "Optical disc — label side", "disc"),
    "optical-disc-back": (2048, 2048, "Optical disc — data side", "disc"),
    "umd-front": (2400, 1800, "UMD — front view", "umd"),
    "umd-back": (2400, 1800, "UMD — back view", "umd"),
    "case-closed": (1800, 2400, "Plastic/jewel case — closed front", "case"),
    "case-open": (3600, 2400, "Plastic/jewel case — open interior", "open-case"),
    "cardboard-box-closed": (1800, 2400, "Cardboard retail box — closed front", "case"),
    "cardboard-box-open": (3600, 2400, "Cardboard retail box — open/net reference", "open-case"),
    "reference-sheet": (3200, 2400, "Reference and measurement sheet", "reference"),
}


PLATFORMS = {
    "nes": {
        "name": "Nintendo Entertainment System",
        "medium": "cartridge",
        "packaging": "cardboard-box",
        "controller": True,
    },
    "snes": {
        "name": "Super Nintendo / Super Famicom",
        "medium": "cartridge",
        "packaging": "cardboard-box",
        "controller": True,
    },
    "megadrive": {
        "name": "Mega Drive / Genesis",
        "medium": "cartridge",
        "packaging": "case",
        "controller": True,
    },
    "gb": {
        "name": "Game Boy",
        "medium": "cartridge",
        "packaging": "cardboard-box",
        "handheld": True,
    },
    "gbc": {
        "name": "Game Boy Color",
        "medium": "cartridge",
        "packaging": "cardboard-box",
        "handheld": True,
    },
    "gba": {
        "name": "Game Boy Advance",
        "medium": "cartridge",
        "packaging": "cardboard-box",
        "handheld": True,
    },
    "n64": {
        "name": "Nintendo 64",
        "medium": "cartridge",
        "packaging": "cardboard-box",
        "controller": True,
    },
    "psx": {
        "name": "PlayStation",
        "medium": "optical-disc",
        "packaging": "case",
        "controller": True,
    },
    "psp": {
        "name": "PlayStation Portable",
        "medium": "umd",
        "packaging": "case",
        "handheld": True,
    },
}


def safe_rect(width: int, height: int) -> tuple[int, int, int, int]:
    margin_x = round(width * 0.09)
    margin_y = round(height * 0.09)
    return margin_x, margin_y, width - margin_x * 2, height - margin_y * 2


def placeholder(kind: str, width: int, height: int) -> str:
    x, y, safe_w, safe_h = safe_rect(width, height)
    if kind == "disc":
        radius = min(safe_w, safe_h) * 0.46
        return (
            f'<circle cx="{width/2:g}" cy="{height/2:g}" r="{radius:g}"/>'
            f'<circle cx="{width/2:g}" cy="{height/2:g}" r="{radius*0.09:g}"/>'
        )
    if kind == "cartridge":
        inset = safe_w * 0.12
        return (
            f'<path d="M {x+inset:g},{y} H {x+safe_w-inset:g} '
            f'L {x+safe_w:g},{y+safe_h*0.12:g} V {y+safe_h:g} '
            f'H {x:g} V {y+safe_h*0.12:g} Z"/>'
        )
    if kind == "open-case":
        gap = safe_w * 0.035
        panel = (safe_w - gap) / 2
        return (
            f'<rect x="{x}" y="{y}" width="{panel:g}" height="{safe_h}" rx="36"/>'
            f'<rect x="{x+panel+gap:g}" y="{y}" width="{panel:g}" height="{safe_h}" rx="36"/>'
            f'<line x1="{width/2:g}" y1="{y}" x2="{width/2:g}" y2="{y+safe_h}"/>'
        )
    if kind == "reference":
        cell_w = safe_w / 3
        return "".join(
            f'<rect x="{x+i*cell_w+18:g}" y="{y}" width="{cell_w-36:g}" '
            f'height="{safe_h*0.58:g}" rx="28"/>' for i in range(3)
        ) + f'<rect x="{x}" y="{y+safe_h*0.64:g}" width="{safe_w}" height="{safe_h*0.36:g}" rx="28"/>'
    radius = 90 if kind in {"hardware", "controller", "umd"} else 28
    return f'<rect x="{x}" y="{y}" width="{safe_w}" height="{safe_h}" rx="{radius}"/>'


def svg(name: str, width: int, height: int, title: str, kind: str) -> str:
    x, y, safe_w, safe_h = safe_rect(width, height)
    guide_font = max(26, round(width / 70))
    return f'''<?xml version="1.0" encoding="UTF-8" standalone="no"?>
<svg xmlns="http://www.w3.org/2000/svg"
     xmlns:inkscape="http://www.inkscape.org/namespaces/inkscape"
     width="{width}" height="{height}" viewBox="0 0 {width} {height}"
     data-template-version="1" data-template="{name}">
  <title>{title}</title>
  <desc>RetroRental editable production template. Guides are not final artwork.</desc>
  <g inkscape:groupmode="layer" inkscape:label="01 ARTWORK — DRAW HERE" id="artwork" />
  <g inkscape:groupmode="layer" inkscape:label="02 OPTIONAL SHADOW" id="shadow" />
  <g inkscape:groupmode="layer" inkscape:label="90 CONSTRUCTION PLACEHOLDER — REPLACE" id="placeholder"
     fill="#5b8cff" fill-opacity="0.06" stroke="#5b8cff" stroke-width="8" stroke-dasharray="24 18">
    {placeholder(kind, width, height)}
  </g>
  <g inkscape:groupmode="layer" inkscape:label="99 GUIDES — HIDE BEFORE EXPORT" id="guides"
     fill="none" stroke="#00a8a8" stroke-width="5">
    <rect x="{x}" y="{y}" width="{safe_w}" height="{safe_h}" stroke-dasharray="22 14"/>
    <line x1="{width/2:g}" y1="0" x2="{width/2:g}" y2="{height}" stroke="#d81b60" stroke-dasharray="18 16"/>
    <line x1="0" y1="{height/2:g}" x2="{width}" y2="{height/2:g}" stroke="#d81b60" stroke-dasharray="18 16"/>
    <path d="M {x-22},{y} H {x+22} M {x},{y-22} V {y+22}
             M {x+safe_w-22},{y} H {x+safe_w+22} M {x+safe_w},{y-22} V {y+22}
             M {x-22},{y+safe_h} H {x+22} M {x},{y+safe_h-22} V {y+safe_h+22}
             M {x+safe_w-22},{y+safe_h} H {x+safe_w+22} M {x+safe_w},{y+safe_h-22} V {y+safe_h+22}"/>
  </g>
  <g inkscape:groupmode="layer" inkscape:label="98 NOTES — HIDE BEFORE EXPORT" id="notes"
     font-family="sans-serif" font-size="{guide_font}" fill="#263238">
    <rect x="24" y="24" width="{width-48}" height="{guide_font*3.6:g}" rx="18" fill="#ffffff" fill-opacity="0.92" stroke="#263238" stroke-width="3"/>
    <text x="48" y="{guide_font*1.65:g}" font-weight="700">{title} · {width} × {height} px</text>
    <text x="48" y="{guide_font*2.75:g}">Safe area {safe_w} × {safe_h} px · transparent background · preserve real proportions</text>
    <text x="48" y="{height-48}" fill="#d81b60">Replace the placeholder. Record real W/H/D in the reference sheet. Hide layers 90, 98 and 99 before export.</text>
  </g>
</svg>
'''


def required_templates(platform: dict[str, object]) -> list[dict[str, object]]:
    handheld = bool(platform.get("handheld"))
    hardware_prefix = "handheld" if handheld else "console"
    slots: list[dict[str, object]] = [
        {"assetKey": "consoleFront", "template": f"{hardware_prefix}-front.svg", "export": "exports/console-front.webp"},
        {"assetKey": "consoleThreeQuarter", "template": f"{hardware_prefix}-three-quarter.svg", "export": "exports/console-three-quarter.webp"},
    ]
    if platform.get("controller"):
        slots.append({"assetKey": "controllerFront", "template": "controller-front.svg", "export": "exports/controller-front.webp"})
    medium = str(platform["medium"])
    slots += [
        {"assetKey": "mediumFront", "template": f"{medium}-front.svg", "export": "exports/medium-front.webp"},
        {"assetKey": "mediumBack", "template": f"{medium}-back.svg", "export": "exports/medium-back.webp"},
    ]
    packaging = str(platform["packaging"])
    slots += [
        {"assetKey": "caseClosed", "template": f"{packaging}-closed.svg", "export": "exports/case-closed.webp"},
        {"assetKey": "caseOpen", "template": f"{packaging}-open.svg", "export": "exports/case-open.webp"},
        {"assetKey": None, "template": "reference-sheet.svg", "export": "sources/reference-sheet.svg"},
    ]
    return slots


def manifest(platform_id: str, platform: dict[str, object]) -> dict[str, object]:
    slots = required_templates(platform)
    by_key = {str(item["assetKey"]): item["export"] for item in slots if item["assetKey"]}
    return {
        "formatVersion": 1,
        "id": f"replace-me-{platform_id}-region-revision-v1",
        "name": f"{platform['name']} — REPLACE REGION/REVISION",
        "platformId": platform_id,
        "region": "REPLACE",
        "status": "community-unverified",
        "model": "REPLACE EXACT MODEL",
        "revision": "REPLACE EXACT REVISION",
        "license": "REPLACE SPDX OR PLAIN LICENSE",
        "attribution": "REPLACE AUTHOR AND SOURCE",
        "referenceSource": "See references.json",
        "assets": {
            "console": by_key["consoleThreeQuarter"],
            "consoleFront": by_key["consoleFront"],
            "consoleThreeQuarter": by_key["consoleThreeQuarter"],
            "controller": by_key.get("controllerFront"),
            "controllerFront": by_key.get("controllerFront"),
            "mediumFront": by_key["mediumFront"],
            "mediumBack": by_key["mediumBack"],
            "caseClosed": by_key["caseClosed"],
            "caseOpen": by_key["caseOpen"],
        },
    }


def platform_readme(platform_id: str, platform: dict[str, object]) -> str:
    rows = ["| Deliverable | Start from | Final export |", "|---|---|---|"]
    for item in required_templates(platform):
        key = item["assetKey"] or "Reference evidence"
        rows.append(f"| `{key}` | `../../canvases/{item['template']}` | `{item['export']}` |")
    return f'''# {platform['name']} template kit

This folder is a production checklist, not an accurate hardware drawing. Choose one exact region, model, and revision before drawing.

{chr(10).join(rows)}

## Required before review

- Record real width, height, and depth in millimetres where applicable.
- Use at least two independent physical references for silhouette and measurements.
- Keep the same revision across hardware, controller, medium, and packaging.
- Complete `manifest.template.json` and `references.template.json`.
- Hide all guide, note, and placeholder layers before exporting transparent WebP or PNG files.
- Do not guess logos, labels, screws, seams, ports, buttons, or packaging details.
'''


README = '''# RetroRental physical asset template kit v1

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
'''


REFERENCES = {
    "platformId": "REPLACE",
    "region": "REPLACE",
    "model": "REPLACE",
    "revision": "REPLACE",
    "realMeasurementsMillimetres": {
        "hardware": {"width": None, "height": None, "depth": None},
        "controller": {"width": None, "height": None, "depth": None},
        "medium": {"width": None, "height": None, "depth": None},
        "packaging": {"width": None, "height": None, "depth": None},
    },
    "references": [
        {
            "title": "REPLACE",
            "urlOrCitation": "REPLACE",
            "authorOrOwner": "REPLACE",
            "accessedDate": "YYYY-MM-DD",
            "usedFor": ["measurements", "silhouette", "details", "color"],
            "redistributed": False,
            "notes": "Reference only; no third-party image included in the pack.",
        }
    ],
    "artist": "REPLACE",
    "reviewer": "REPLACE",
    "reviewDate": "YYYY-MM-DD",
    "licenseGrantLocation": "REPLACE",
}


def main() -> None:
    (OUTPUT / "canvases").mkdir(parents=True, exist_ok=True)
    (OUTPUT / "initial-wave").mkdir(parents=True, exist_ok=True)
    (OUTPUT / "README.md").write_text(README, encoding="utf-8")
    (OUTPUT / "references.template.json").write_text(
        json.dumps(REFERENCES, indent=2) + "\n", encoding="utf-8"
    )

    for name, (width, height, title, kind) in CANVASES.items():
        (OUTPUT / "canvases" / f"{name}.svg").write_text(
            svg(name, width, height, title, kind), encoding="utf-8"
        )

    catalog: dict[str, object] = {"templateVersion": 1, "platforms": {}}
    for platform_id, platform in PLATFORMS.items():
        folder = OUTPUT / "initial-wave" / platform_id
        folder.mkdir(parents=True, exist_ok=True)
        slots = required_templates(platform)
        catalog["platforms"][platform_id] = {
            "name": platform["name"],
            "deliverables": slots,
        }
        (folder / "README.md").write_text(
            platform_readme(platform_id, platform), encoding="utf-8"
        )
        (folder / "manifest.template.json").write_text(
            json.dumps(manifest(platform_id, platform), indent=2) + "\n",
            encoding="utf-8",
        )
        references = dict(REFERENCES)
        references.update({"platformId": platform_id, "model": "REPLACE EXACT MODEL"})
        (folder / "references.template.json").write_text(
            json.dumps(references, indent=2) + "\n", encoding="utf-8"
        )

    (OUTPUT / "catalog.json").write_text(
        json.dumps(catalog, indent=2) + "\n", encoding="utf-8"
    )


if __name__ == "__main__":
    main()
