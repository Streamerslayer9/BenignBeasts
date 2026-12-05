package com.benignbeasts.entity;

import com.benignbeasts.block.EggRarity;
import net.minecraft.util.RandomSource;

/**
 * Every breeding number in one place. PLACEHOLDERS: the client left the odds and stat math to us.
 * 20 ticks = 1 second.
 */
public final class BreedingRules {
    private BreedingRules() {}

    // ---- who can breed
    public static final int MIN_AFFECTION = 25;          // must be Friendly or better (fed its favorite food by its owner)
    public static final int COOLDOWN_TICKS = 6000;       // 5 minutes after breeding, both parents

    // ---- pregnancy and eggs
    public static final int PREGNANCY_TICKS = 2400;      // 2 minutes
    public static final int MAX_CLUTCH = 3;              // 1-3 eggs

    // ---- coat rarity of each egg
    public static final double RARE_CHANCE = 1.0 / 3.0;      // normal parents: 1 in 3 for a Rare coat
    public static final double EPIC_CHANCE = 1.0 / 6.0;      // two Rare parents: 1 in 6 for an Epic coat
    public static final double LEGENDARY_CHANCE = 1.0 / 12.0; // two Epic parents: 1 in 12 for a Legendary coat
    public static final double UNCOMMON_SHARE = 0.15;       // among non-rare results, like wild spawns

    /** Stat multiplier a coat rarity gives on top of the genes (Common/Uncommon are the default stats). */
    public static double statMultiplier(EggRarity rarity) {
        switch (rarity) {
            case RARE:
                return 1.10;
            case EPIC:
                return 1.25;
            case LEGENDARY:
                return 1.50;
            default:
                return 1.00;
        }
    }

    /**
     * Rarity of one egg, from the parents' coat rarities. The weaker parent decides the tier:
     *  - below Rare:  1 in 3 chance of Rare, otherwise Common/Uncommon
     *  - Rare:        1 in 6 chance of Epic, otherwise Rare
     *  - Epic:        1 in 12 chance of Legendary, otherwise Epic
     *  - Legendary:   Legendary
     */
    public static EggRarity rollEggRarity(EggRarity a, EggRarity b, RandomSource random) {
        int tier = Math.min(a.ordinal(), b.ordinal());
        if (tier >= EggRarity.LEGENDARY.ordinal()) {
            return EggRarity.LEGENDARY;
        }
        if (tier == EggRarity.EPIC.ordinal()) {
            return random.nextDouble() < LEGENDARY_CHANCE ? EggRarity.LEGENDARY : EggRarity.EPIC;
        }
        if (tier == EggRarity.RARE.ordinal()) {
            return random.nextDouble() < EPIC_CHANCE ? EggRarity.EPIC : EggRarity.RARE;
        }
        if (random.nextDouble() < RARE_CHANCE) {
            return EggRarity.RARE;
        }
        return random.nextDouble() < UNCOMMON_SHARE ? EggRarity.UNCOMMON : EggRarity.COMMON;
    }
}
