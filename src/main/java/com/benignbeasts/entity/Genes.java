package com.benignbeasts.entity;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.RandomSource;

/**
 * Inherited stat multipliers (1.0 = the species' default). A beast's final stat is
 * species base x coat-rarity multiplier x its gene. Offspring genes are always at least as good as the better
 * parent's, plus a gain; bigger gains are rarer.  PLACEHOLDER numbers.
 */
public record Genes(float health, float speed, float damage) {
    public static final Genes DEFAULT = new Genes(1.0F, 1.0F, 1.0F);
    public static final float MAX = 2.0F;

    public CompoundTag save() {
        CompoundTag tag = new CompoundTag();
        tag.putFloat("Health", health);
        tag.putFloat("Speed", speed);
        tag.putFloat("Damage", damage);
        return tag;
    }

    public static Genes load(CompoundTag tag) {
        if (!tag.contains("Health")) return DEFAULT;
        return new Genes(tag.getFloat("Health"), tag.getFloat("Speed"), tag.getFloat("Damage"));
    }

    public static Genes child(Genes a, Genes b, RandomSource random) {
        return new Genes(
                inherit(a.health, b.health, random),
                inherit(a.speed, b.speed, random),
                inherit(a.damage, b.damage, random));
    }

    private static float inherit(float a, float b, RandomSource random) {
        float roll = random.nextFloat();
        float gain;
        if (roll < 0.05F) {
            gain = 0.10F + random.nextFloat() * 0.10F;      // 5%: great (+10-20%)
        } else if (roll < 0.30F) {
            gain = 0.05F + random.nextFloat() * 0.05F;      // 25%: good (+5-10%)
        } else {
            gain = 0.02F + random.nextFloat() * 0.03F;      // 70%: small (+2-5%)
        }
        return Math.min(MAX, Math.max(a, b) + gain);
    }
}
