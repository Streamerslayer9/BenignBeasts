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

---
## Step 4 - affection
Numbers all live in `AffectionRules.java` and `AffectionTier.java` (placeholders). Range -100..100, starts at 10 on taming.
* Raise: favorite food +8 (Trex mutton, Dakotaraptor raw chicken), other tame items (raw meat/bones) +2 (also
  resets hunger), pet (SNEAK + empty-hand right-click, 5 s cooldown) +1, owner sleeps through the night within
  16 blocks +8, it kills a mob (or you do while it follows nearby) +1, a minute out with you in Follow +1.
* Lower: hitting it -5 (pet it within 10 s to take the hit back), not fed for 3 days then -1 per 10 min,
  sitting 10+ min then -1 per 5 min.
* Tiers: Distrustful (<0) refuses to work (right now: stops fighting for you; later riding/abilities),
  Neutral 0+, Friendly 25+ (+10% health), Trusting 50+ (+20% health, +5% speed),
  Devoted 75+ (+30% health, +10% speed, +10% damage). Buffs vanish if affection falls below the tier.
* 50+ affection and 5 minutes without attention: it plays note particles and a sound.
* Empty-hand right-click (no sneak) still cycles FOLLOW / WANDER / SIT. Messages show affection and tier.
* Not done: "playing with them" (no play mechanic defined yet) and the feeding/water trough (no trough block
  exists yet, so "not fed" is a plain timer for now).

---
## Step 5 - saddles and riding
* Right-click your tamed beast with a saddle to equip it (right-click with a saddle again to remove it; it also
  drops when the beast dies). Only the owner can ride. Saddled + empty-hand right-click (no sneak) = mount;
  sneak to dismount. Sneak + empty hand is still "pet".
* Steering: look direction turns it, WASD moves it, using the beast's own speed (including affection buffs).
  Its own AI is paused while ridden (via isImmobile). A Distrustful beast (affection below 0) refuses to be mounted and throws off
  a rider. Riding counts as time together for affection.
* `BeastSpecies` has `rideable`, `riderHeight` and `riderForward` (where the rider's feet go, set 0.6 below the torso top;
  scale with `modelScale`). The client's "can't be ridden" species just set `rideable` to false.
* Trade-off to decide with the client: a saddled beast can't have its Follow/Wander/Sit changed by plain
  right-click (that click mounts). Take the saddle off, change the command, put it back on.
* Not done: jumping while riding, species abilities while ridden (Triceratops 3x3 mining, Spinosaurus fishing).

---
## Controls (current)
Empty hand on your own tamed beast:
* **Crouch + click**: cycle FOLLOW -> WANDER -> SIT (works while saddled too).
* **Click** (not crouching): mount it if it is saddled, otherwise pet it (raises affection, shows affection and tier).
* Saddle in hand: equip / remove the saddle. Favorite food or other tame item in hand: feed it.
(This replaces the older notes above that had sneak = pet and plain click = change command.)

---
## Raptor UV test texture
`textures/entity/dakotaraptor/test/raptor_base_fixed_uv.png` is the client's "fixed UV" base texture, kept OUT of the
random spawn pool. Spawn one with it:
  `/summon benignbeasts:dakotaraptor ~ ~ ~ {Coat:"test/raptor_base_fixed_uv"}`
and the old one for comparison:
  `/summon benignbeasts:dakotaraptor ~ ~ ~ {Coat:"common/raptor_basetexture"}`
(Re-running tools/import_species.py wipes this folder, so copy the file back or move it into the Textures/Common
folder you import from once it is approved.)

---
## Step 6 - eggs (placeable, hatch into a beast)
* New: `BeastEggBlock` + `BeastEggBlockEntity` (GeckoLib, uses the client's Beast Egg model, the Rock and Shake
  animations, and his five rarity textures), `BeastEggItem`, a "Benign Beasts" creative tab, and
  `tools/import_egg.py` (re-imports the egg files).
* 10 egg items: one per species (Trex, Dakotaraptor) and rarity (Common to Legendary), e.g. `trex_egg_rare`.
  Take them from the Benign Beasts creative tab or `/give @s benignbeasts:trex_egg_epic`.
* Place an egg and wait. It rocks, then shakes for the last 30 seconds (cracking sounds), then hatches into a
  full-grown beast of that species with a coat of the egg's rarity (it falls back to the next rarity down if the
  species has no coats of that rarity yet, e.g. the raptor has no Epic/Legendary coats so far).
* Hatch time is `HATCH_TICKS` in `BeastEggBlockEntity` (3600 = 3 minutes). Lower it (e.g. 200) to test quickly.
* Breaking an egg gives the right egg item back (not in creative). Pick-block works.
* The item icons are generated placeholders (`textures/item/egg_<rarity>.png`); the client can replace them.
* Not done: baby model/growth (it hatches as an adult), stats scaling with rarity, breeding that makes these
  eggs, wild/spawn-egg spawns arriving as eggs (waiting on the client).

---
## Step 7 - breeding (all numbers in BreedingRules.java and Genes.java, placeholders)
* Every beast now has a sex (male/female, 50/50 at spawn or hatch; shown when you pet it). Beasts saved before this
  get one on the next tick. Wild beasts no longer spawn as vanilla babies (vanilla gave animals a 5% baby chance).
* To breed: two TAMED, grown-up beasts of the same species, one male and one female, same owner, each Friendly
  (affection 25+). Feed each its FAVORITE food: hearts, "ready to breed". They walk to each other and mate.
  Both go on a 5 minute cooldown. (Feeding favorite food still raises affection as before.)
* The female is pregnant for 2 minutes (the pet message shows ", pregnant"), then lays 1-3 eggs a few blocks away.
* Each egg rolls its rarity from the parents' coats: normal parents 1 in 3 for Rare; two Rares 1 in 6 for Epic;
  two Epics 1 in 12 for Legendary (otherwise the parents' tier). A species with no coats of that rarity yet
  hatches the next rarity down.
* Genes: every beast carries health/speed/damage multipliers (1.0 by default). Offspring get the better parent's
  gene plus a gain (70% small +2-5%, 25% good +5-10%, 5% great +10-20%, capped at 2.0). Final stat = base x coat
  rarity (Rare x1.10, Epic x1.25, Legendary x1.50) x gene. Genes ride along in the egg and in the egg item's NBT.
* Not done: genetic abilities (mine/smelt/swiftness/water walk, client says "later"), hybrids (need hybrid
  models; legendary x legendary of two species), visible differences between male and female.

---
## Step 8 - growth stages (hatchlings grow up)
* Four stages, set in `GrowthRules.java`: Hatchling 30% size, Juvenile 50%, Adolescent 75%, Adult 100% (the model
  exactly as the client drew it). Each growing stage lasts 8000 ticks (about 6.7 min), so about 20 minutes from
  hatching to Adult. The hitbox grows with them. Hatchlings and young beasts have proportionally less health and
  bite damage; a small "grew up" effect plays at each stage. The pet message shows the stage (", Hatchling").
* Wild spawns, eggs placed from the creative tab with no owner, and anything saved before this are Adults
  (hatching from an ownerless egg still starts as a Hatchling, wild).
* Eggs laid by a tamed mother carry her owner. Those hatchlings are tamed to that owner with MAXIMUM affection
  (100, Devoted) and are set to Follow. The owner id rides along in the egg and in the egg item's NBT.
* Only Adults can breed, be saddled, or be ridden ("is still too young" message otherwise).
* Not done: a separate baby model, growth speed-ups (e.g. feeding), species-specific growth times.
