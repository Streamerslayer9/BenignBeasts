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

---
## Step 2 - taming and personalities (Trex)
* Each beast gets a random personality at spawn (placeholder: equal odds). See it with
  `/data get entity @e[type=benignbeasts:trex,limit=1,sort=nearest]` -> `Personality`.
* Tame by right-clicking with any raw meat (beef, porkchop, mutton, chicken, rabbit). Chance and rules per
  personality are in `TamingRules.java` (all numbers are placeholders).
  Confident: don't sprint. Shy: crouch + don't sprint. Arrogant: crouch + all 4 armor slots filled.
  Loner: no other tamed beast of yours and no other player within 24 blocks.
  Protective: better odds with less armor / low health. Playful: better odds while sprinting / jumping.
  If a requirement isn't met the beast refuses and the item is kept (a hint shows in the action bar; hints are
  for testing and can be removed). Otherwise the item is used and it rolls the chance.
* Tamed: right-click with an empty hand to cycle FOLLOW -> WANDER -> SIT. In FOLLOW it walks to you (only teleports at 30+ blocks after ~2s) and also fights what hurts
  you or what you attack. A tamed beast never attacks its owner or the owner's other pets.
* Not in this step: affection, favorite-food effects, saddles/riding, breeding.

---
## Step 3 - Dakotaraptor (AI type 3, small carnivore)
* New: `SmallCarnivoreEntity` (shared AI for Dakotaraptor / Velociraptor / Smilodon), `DakotaraptorEntity`,
  `PackFollowGoal`. Imported with `python tools/import_species.py dakotaraptor <folder>` (9 vore bones stripped,
  all 4 animations kept in full, 25 textures: 13 Common, 7 Uncommon, 5 Rare).
* Wild Dakotaraptors spawn in plains / meadow in groups of 3 (sometimes 4-6). They stick near a pack leader, the
  whole pack joins a fight when one is hurt, and wild ones hunt chickens and rabbits (placeholder).
* Taming works exactly like the Trex (raw meat or bones; favorite food raw chicken).
* Not done yet: fast attack speed (the model has no attack animation and vanilla melee has a fixed 1-second
  swing), per-species quirks (Smilodon burst-and-rest).
* The raptor's head bone is called `Head` (capital), so the head-look code checks both spellings.
* `getJumpPower()` is overridden for the higher jump. If the build complains about that method, tell me.

* Pack spacing: wild pack members keep about 7+ blocks apart (`PackSpacingGoal`) and drift back toward the
  leader only when 16+ blocks away, stopping at 10 (`PackFollowGoal`). Tune the constants at the top of each.
