#!/usr/bin/env python3
"""
Import the client's Beast Egg (model, animations, 5 rarity textures) and make placeholder inventory icons.

    python tools/import_egg.py path/to/Eggs

Writes: geo/beast_egg.geo.json, animations/beast_egg.animation.json,
        textures/block/egg/<rarity>.png, textures/item/egg_<rarity>.png (16x16 placeholder icons, tinted from the
        egg texture), models/item/<species>_egg_<rarity>.json for every species/rarity.
"""
import json, re, shutil, sys
from pathlib import Path

RARITIES = ["common", "uncommon", "rare", "epic", "legendary"]
SPECIES = ["trex", "dakotaraptor"]
MODID = "benignbeasts"

def snake(s):
    s = re.sub(r"([a-z0-9])([A-Z])", r"\1_\2", s.replace(" ", "_"))
    return re.sub(r"[^A-Za-z0-9]+", "_", s).strip("_").lower()

def main():
    src = Path(sys.argv[1])
    proj = Path(__file__).resolve().parent.parent
    assets = proj / "src/main/resources/assets" / MODID

    geo_file = next(src.rglob("*.geo.json"))
    anim_file = next(src.rglob("*.animation.json"))
    geo = json.loads(geo_file.read_text())
    geo["minecraft:geometry"][0]["description"]["identifier"] = "geometry.beast_egg"
    (assets / "geo").mkdir(parents=True, exist_ok=True)
    (assets / "geo/beast_egg.geo.json").write_text(json.dumps(geo, separators=(",", ":")))

    anim = json.loads(anim_file.read_text())
    out = {}
    for key, val in anim["animations"].items():
        name = snake(key).replace("egg_", "")        # Egg_Rock -> rock, Egg_Shake -> shake
        out[f"animation.beast_egg.{name}"] = val
        print("animation", key, "->", f"animation.beast_egg.{name}")
    anim["animations"] = out
    (assets / "animations").mkdir(parents=True, exist_ok=True)
    (assets / "animations/beast_egg.animation.json").write_text(json.dumps(anim, separators=(",", ":")))

    tex_dir = assets / "textures/block/egg"
    tex_dir.mkdir(parents=True, exist_ok=True)
    item_dir = assets / "textures/item"
    item_dir.mkdir(parents=True, exist_ok=True)
    model_dir = assets / "models/item"
    model_dir.mkdir(parents=True, exist_ok=True)

    try:
        from PIL import Image
    except ImportError:
        Image = None

    for r in RARITIES:
        png = next((p for p in src.rglob("*.png") if r in p.stem.lower() and r in [x.lower() for x in p.parts] or r in p.stem.lower()), None)
        # prefer the file whose stem ends with the rarity name (BeastEggCommon.png etc.)
        for p in src.rglob("*.png"):
            if p.stem.lower().endswith(r):
                png = p
        if png is None:
            print("MISSING texture for", r); continue
        shutil.copy2(png, tex_dir / f"{r}.png")
        if Image is not None:
            im = Image.open(png).convert("RGBA")
            px = [p for p in im.getdata() if p[3] > 200]
            avg = tuple(sum(c[i] for c in px) // max(1, len(px)) for i in range(3)) if px else (200, 200, 200)
            icon = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
            for y in range(1, 15):
                t = (y - 8.0) / 7.0
                half = 5.6 * (1 - t * t) ** 0.5
                half *= 0.78 if y < 8 else 1.0           # narrower at the top, like an egg
                for x in range(16):
                    if abs(x + 0.5 - 8.0) <= half:
                        shade = 1.0 - 0.18 * (x - 8) / 8.0 - 0.10 * (y - 8) / 8.0
                        c = tuple(max(0, min(255, int(v * shade))) for v in avg)
                        edge = abs(abs(x + 0.5 - 8.0) - half) < 1.0 or y in (1, 14)
                        if edge:
                            c = tuple(int(v * 0.6) for v in c)
                        icon.putpixel((x, y), c + (255,))
            icon.save(item_dir / f"egg_{r}.png")
        for sp in SPECIES:
            (model_dir / f"{sp}_egg_{r}.json").write_text(json.dumps(
                {"parent": "minecraft:item/generated", "textures": {"layer0": f"{MODID}:item/egg_{r}"}}, indent=2))
    print("done")

if __name__ == "__main__":
    main()
