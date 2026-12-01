package com.benignbeasts.entity;

import com.benignbeasts.entity.coats.DakotaraptorCoats;
import com.benignbeasts.entity.coats.TrexCoats;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.List;
import java.util.Map;
import java.util.function.Predicate;

/**
 * Everything that differs between species lives here, in one place.
 * (Later this can move to datapack JSON; for now it is one Java record so it is easy to tune.)
 *
 * Stats below are PLACEHOLDERS until the client gives real numbers.
 * Sizes (width/height/modelScale) are the client's: the model is shown exactly as drawn. Don't change them.
 */
public record BeastSpecies(
        String id,
        double maxHealth,
        double moveSpeed,
        double attackDamage,
        double attackKnockback,
        double knockbackResistance,
        float width,
        float height,
        float modelScale,      // 1.0 = model exactly as drawn in Blockbench
        String walkAnim,       // animation names, without the "animation.<id>." prefix
        String runAnim,
        String attackAnim,     // "" = this model has no attack animation yet
        float jumpBoost,       // 1.0 = normal jump height
        boolean packAnimal,    // wild ones stick together as a pack
        boolean rideable,      // can be saddled and ridden (client will flag the exceptions)
        float riderHeight,     // where the rider's FEET go, in blocks above the beast's feet, at scale 1.0 (lower = sits lower)
        float riderForward,    // seat distance in blocks forward of the model origin, at scale 1.0
        Predicate<ItemStack> tameItem,   // what the player holds out to tame it
        Item favoriteFood,               // used by the affection system (later step)
        List<String> commonCoats,
        List<String> uncommonCoats,
        Map<String, List<String>> coatsByRarity) {   // "common" .. "legendary" -> coat ids (used by eggs)

    /** Look a species up by its id ("trex", "dakotaraptor"). */
    public static BeastSpecies byId(String id) {
        return "dakotaraptor".equals(id) ? DAKOTARAPTOR : TREX;
    }

    /** "Raw meat (any)": raw beef, porkchop, mutton, chicken, rabbit. Fish are for the piscivores. */
    public static final Predicate<ItemStack> RAW_MEAT = stack ->
            stack.is(Items.BEEF) || stack.is(Items.PORKCHOP) || stack.is(Items.MUTTON)
                    || stack.is(Items.CHICKEN) || stack.is(Items.RABBIT);

    /** Small carnivores: raw meat or bones. */
    public static final Predicate<ItemStack> RAW_MEAT_OR_BONES = stack -> RAW_MEAT.test(stack) || stack.is(Items.BONE);

    public static final BeastSpecies TREX = new BeastSpecies(
            "trex",
            120.0,   // health
            0.25,    // speed
            16.0,    // bite damage
            1.5,     // attack knockback
            0.6,     // knockback resistance
            3.6f, 6.5f,
            1.0f,
            "walk2",  // 'walk' in the placeholder file only animates 9 bones; walk2 is the fuller one
            "walk2",  // TEMP: the placeholder 'run' is glitchy (looks lifted from the raptor), so chasing reuses walk2
            "attack",
            1.0f,
            false,
            true, 5.1f, 2.0f,    // rideable; feet 0.6 below the top of the torso (5.7) so the rider's hips rest on the back
            RAW_MEAT,
            Items.MUTTON,   // Trex favorite food: raw mutton
            TrexCoats.COMMON,
            TrexCoats.UNCOMMON,
            Map.of("common", TrexCoats.COMMON, "uncommon", TrexCoats.UNCOMMON, "rare", TrexCoats.RARE,
                    "epic", TrexCoats.EPIC, "legendary", TrexCoats.LEGENDARY));

    /**
     * Small carnivore (AI type 3). Fast run, higher jump, hunts in packs of 3+.
     * Raw meat or bones tame it; favorite food is raw chicken.
     * Stats are placeholders. Model is shown exactly as drawn (scale 1.0); hitbox ~ body size.
     * Its model has no attack animation yet, so the bite plays none for now.
     */
    public static final BeastSpecies DAKOTARAPTOR = new BeastSpecies(
            "dakotaraptor",
            50.0,    // health
            0.34,    // speed (fast)
            8.0,     // bite damage
            0.5,     // attack knockback
            0.1,     // knockback resistance
            1.8f, 2.8f,
            1.0f,
            "walk",
            "run",
            "",
            1.5f,    // higher jump
            true,    // pack
            true, 1.4f, 0.35f,   // rideable; feet 0.6 below the top of the torso (2.0) so the rider's hips rest on the back
            RAW_MEAT_OR_BONES,
            Items.CHICKEN,  // favorite food: raw chicken
            DakotaraptorCoats.COMMON,
            DakotaraptorCoats.UNCOMMON,
            Map.of("common", DakotaraptorCoats.COMMON, "uncommon", DakotaraptorCoats.UNCOMMON,
                    "rare", DakotaraptorCoats.RARE, "epic", DakotaraptorCoats.EPIC,
                    "legendary", DakotaraptorCoats.LEGENDARY));
}
