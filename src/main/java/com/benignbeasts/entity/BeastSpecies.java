package com.benignbeasts.entity;

import com.benignbeasts.entity.coats.TrexCoats;

import java.util.List;

/**
 * Everything that differs between species lives here, in one place.
 * (Later this can move to datapack JSON; for now it is one Java record so it is easy to tune.)
 *
 * ALL NUMBERS BELOW ARE PLACEHOLDERS until the client gives real stats.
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
        String attackAnim,
        List<String> commonCoats,
        List<String> uncommonCoats) {

    /**
     * The Trex model as drawn is ~6.8 blocks tall and ~26 blocks long (tail included).
     * modelScale 0.5 makes it ~3.4 x 13 blocks, which fits a Minecraft world better.
     * Change modelScale (and width/height to match) if you want it bigger. Hitbox ~= model size * scale.
     */
    public static final BeastSpecies TREX = new BeastSpecies(
            "trex",
            120.0,   // health
            0.25,    // speed
            16.0,    // bite damage
            1.5,     // attack knockback
            0.6,     // knockback resistance
            2.6f, 3.4f,
            0.5f,
            "walk2",  // 'walk' in the placeholder file only animates 9 bones; walk2 is the fuller one
            "walk2",  // TEMP: the placeholder 'run' is glitchy (looks lifted from the raptor), so chasing reuses walk2
            "attack",
            TrexCoats.COMMON,
            TrexCoats.UNCOMMON);
}
