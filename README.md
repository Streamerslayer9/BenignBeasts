# Benign Beasts - Step 1 (Trex spawning with GeckoLib)

Forge 1.20.1 + GeckoLib 4. Mod id: `benignbeasts`. Base (SFW) mod: no vore code, and the vore bones are
stripped from the shipped model.

## Set up
1. Copy `gradlew`, `gradlew.bat` and the `gradle/wrapper/` folder from your Gulp project into this folder
   (I couldn't generate them offline). Copy your GitHub workflow too if you build there.
2. `./gradlew runClient`
3. Versions to check against Gulp's build: `forge_version` and `geckolib_version` in `gradle.properties`
   (I picked 47.3.0 and 4.4.9 from memory; if Gulp uses different ones, use those).

## Test
* Creative inventory -> Spawn Eggs -> Tyrannosaurus Spawn Egg. Or `/summon benignbeasts:trex`.
* Wild spawns are placeholder biomes (plains / savanna / forest) at weight 3, groups of 1-2. Creature-type
  mobs mostly appear when a chunk is first generated, so use the egg for testing.
* Walking plays `walk2`, chasing a target plays `run`, a bite plays `attack`. Hit it to make it fight back.
* Each spawn rolls a random Common (85%) or Uncommon (15%) coat. The coat is saved on the entity.

## Things to look at first
* **Size.** Model as drawn is ~6.8 blocks tall and ~26 long. `modelScale` in `BeastSpecies.java` is 0.5; change
  it (and width/height) to taste.
* **Underside.** The belly / womb / cock / throat-bulge bones are removed from the shipped Trex. If the body looks
  hollow or cut off anywhere, tell me.
* **Animations.** Only `Drinking` in the placeholder file matches the model's bones fully. `walk` animates 9 of
  30 bones, `Running` looks like it came from the raptor. The import report lists exactly which bones were dropped.
  Real shared animation list from the client will fix this.
* **Sounds** are vanilla Ravager placeholders.
* **Stats** in `BeastSpecies.TREX` are placeholders.

## Re-importing a model
`python tools/import_species.py trex path/to/PlaceholderRexMob`
Regenerates geo, animations, textures and `TrexCoats.java`. Original files are never modified. Texture rename
table: `tools/texture_names_trex.txt`.

## Not in step 1 yet
Taming, personalities, genetics/rarity breeding, eggs, affection, abilities, riding, other species, vore add-on.
