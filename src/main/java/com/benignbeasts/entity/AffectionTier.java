package com.benignbeasts.entity;

import java.util.Locale;

/**
 * Affection levels. Each tier gives temporary bonuses that are applied only while the beast is at that tier
 * and removed the moment affection drops below it. DISTRUSTFUL (below 0) refuses to work.
 * All numbers are PLACEHOLDERS to tune.
 */
public enum AffectionTier {
    //            minAffection  health  speed  damage   (bonuses are fractions of the base stat)
    DISTRUSTFUL(-100, 0.00, 0.00, 0.00),
    NEUTRAL(0, 0.00, 0.00, 0.00),
    FRIENDLY(25, 0.10, 0.00, 0.00),
    TRUSTING(50, 0.20, 0.05, 0.00),
    DEVOTED(75, 0.30, 0.10, 0.10);

    public final int minAffection;
    public final double healthBonus;
    public final double speedBonus;
    public final double damageBonus;

    AffectionTier(int minAffection, double healthBonus, double speedBonus, double damageBonus) {
        this.minAffection = minAffection;
        this.healthBonus = healthBonus;
        this.speedBonus = speedBonus;
        this.damageBonus = damageBonus;
    }

    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    public static AffectionTier of(int affection) {
        AffectionTier best = DISTRUSTFUL;
        for (AffectionTier tier : values()) {
            if (affection >= tier.minAffection) best = tier;
        }
        return best;
    }
}
