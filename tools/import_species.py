#!/usr/bin/env python3
"""
Import a species from a Blockbench export folder into the mod.

    python tools/import_species.py trex  path/to/PlaceholderRexMob

Expects the folder to contain (anywhere inside):
    Model/*.geo.json
    Animations/**/*.animation.json
    Textures/<Common|Uncommon|Rare|Epic|Legendary>/*.png

What it does:
  * renames the geometry identifier to geometry.<species>
  * STRIPS the vore bones (belly / womb / cock / balls / throat bulge ...) from the
    shipped model, so the base mod contains no vore geometry. Your original files
    are never touched.
  * renames animations to  animation.<species>.<snake_case_name>
    (Running -> run, Walking -> walk) and drops keyframes for bones that
    don't exist in the model. Adds an empty 'idle' if the file has none.
  * renames textures to lowercase snake_case (Minecraft requires lowercase)
  * writes <Species>Coats.java listing every coat per rarity
"""
import argparse, json, re, shutil, sys
from pathlib import Path

MODID = "benignbeasts"
PACKAGE_PATH = "com/benignbeasts"

# Bone names (case-insensitive) that are removed together with ALL their children.
STRIP_ROOTS = {"nsfw", "belly_pose", "belly", "womb", "cv", "cock_vore",
               "balls", "dick", "cock", "throat_bulge"}
RARITIES = ["common", "uncommon", "rare", "epic", "legendary"]
ANIM_ALIASES = {"running": "run", "walking": "walk", "drink": "drinking"}
TEXTURE_FIXUPS = {"spotswith": "spots_with"}
DROP_TOKENS = set(RARITIES) | {"trex", "texture"}


def snake(s: str) -> str:
    s = s.replace(" ", "_")
    s = re.sub(r"([A-Z]+)([A-Z][a-z])", r"\1_\2", s)
    s = re.sub(r"([a-z0-9])([A-Z])", r"\1_\2", s)
    s = re.sub(r"[^A-Za-z0-9]+", "_", s).strip("_").lower()
    return s


def clean_texture_name(stem: str, species: str) -> str:
    s = snake(stem)
    for bad, good in TEXTURE_FIXUPS.items():
        s = s.replace(bad, good)
    drop = DROP_TOKENS | {species}
    tokens = [t for t in s.split("_") if t and t not in drop]
    return "_".join(tokens) or "default"


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("species")
    ap.add_argument("source")
    ap.add_argument("--project", default=str(Path(__file__).resolve().parent.parent))
    args = ap.parse_args()

    sid = args.species.lower()
    src = Path(args.source)
    proj = Path(args.project)
    assets = proj / "src/main/resources/assets" / MODID

    geos = list(src.rglob("*.geo.json"))
    anims = list(src.rglob("*.animation.json"))
    if not geos or not anims:
        sys.exit("Could not find a .geo.json and a .animation.json in " + str(src))
    if len(geos) > 1 or len(anims) > 1:
        print("WARNING: multiple geo/animation files found, using the first of each:", geos[0], anims[0])

    # ---------- geometry ----------
    geo = json.loads(geos[0].read_text())
    g = geo["minecraft:geometry"][0]
    g["description"]["identifier"] = f"geometry.{sid}"
    bones = g["bones"]
    children = {}
    for b in bones:
        children.setdefault(b.get("parent"), []).append(b["name"])
    strip = set()

    def collect(name):
        strip.add(name)
        for c in children.get(name, []):
            collect(c)

    for b in bones:
        if b["name"].lower() in STRIP_ROOTS:
            collect(b["name"])
    g["bones"] = [b for b in bones if b["name"] not in strip]
    keep = {b["name"] for b in g["bones"]}
    (assets / "geo").mkdir(parents=True, exist_ok=True)
    (assets / "geo" / f"{sid}.geo.json").write_text(json.dumps(geo, separators=(",", ":")))
    print(f"[geo] {len(bones)} bones -> {len(g['bones'])} (stripped {len(strip)}: {sorted(strip)})")

    # ---------- animations ----------
    anim = json.loads(anims[0].read_text())
    out = {}
    print("[anim] name -> new name   (bones kept / bones in file)")
    for key, val in anim["animations"].items():
        name = snake(key)
        name = ANIM_ALIASES.get(name, name)
        new_key = f"animation.{sid}.{name}"
        if new_key in out:
            print(f"  WARNING duplicate animation name {new_key}, skipping '{key}'")
            continue
        ab = val.get("bones", {})
        kept = {bn: bd for bn, bd in ab.items() if bn in keep}
        val = dict(val)
        val["bones"] = kept
        out[new_key] = val
        flag = "" if len(kept) == len(ab) else "   <-- has keyframes for bones this model doesn't have"
        print(f"  {key:12s} -> {new_key}  ({len(kept)}/{len(ab)}){flag}")
    idle = f"animation.{sid}.idle"
    if idle not in out:
        out[idle] = {"loop": True, "animation_length": 4.0, "bones": {}}
        print(f"  (no idle found: added an empty {idle} so the model holds its default pose)")
    anim["animations"] = out
    (assets / "animations").mkdir(parents=True, exist_ok=True)
    (assets / "animations" / f"{sid}.animation.json").write_text(json.dumps(anim, separators=(",", ":")))

    # ---------- textures ----------
    tex_out = assets / "textures" / "entity" / sid
    if tex_out.exists():
        shutil.rmtree(tex_out)
    coats = {r: [] for r in RARITIES}
    tex_root = next((p for p in src.rglob("Textures") if p.is_dir()), None)
    mapping = []
    if tex_root:
        for png in sorted(tex_root.rglob("*.png")):
            rel = png.relative_to(tex_root)
            rarity = rel.parts[0].lower() if len(rel.parts) > 1 and rel.parts[0].lower() in RARITIES else "common"
            name = clean_texture_name(png.stem, sid)
            base, n = name, 2
            while name in [c.split("/")[1] for c in coats[rarity]]:
                name = f"{base}_{n}"; n += 1
            (tex_out / rarity).mkdir(parents=True, exist_ok=True)
            shutil.copy2(png, tex_out / rarity / f"{name}.png")
            coats[rarity].append(f"{rarity}/{name}")
            mapping.append((str(rel), f"{rarity}/{name}.png"))
    print("[tex] " + ", ".join(f"{r}={len(v)}" for r, v in coats.items()))
    (proj / "tools" / f"texture_names_{sid}.txt").write_text(
        "\n".join(f"{a}  ->  {b}" for a, b in mapping) + "\n")

    # ---------- Java coat list ----------
    cls = "".join(p.capitalize() for p in sid.split("_")) + "Coats"
    jdir = proj / "src/main/java" / PACKAGE_PATH / "entity/coats"
    jdir.mkdir(parents=True, exist_ok=True)
    lines = [
        "package com.benignbeasts.entity.coats;", "",
        "import java.util.List;", "",
        f"/** GENERATED by tools/import_species.py - do not edit by hand. Coat ids are texture paths under textures/entity/{sid}/ */",
        f"public final class {cls} {{",
        f"    private {cls}() {{}}", "",
    ]
    for r in RARITIES:
        items = ", ".join(f'"{c}"' for c in coats[r])
        lines.append(f"    public static final List<String> {r.upper()} = List.of({items});")
    lines.append("}")
    (jdir / f"{cls}.java").write_text("\n".join(lines) + "\n")
    print(f"[java] wrote {cls}.java")


if __name__ == "__main__":
    main()
