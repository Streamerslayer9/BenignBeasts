package com.benignbeasts.block;

import net.minecraft.util.StringRepresentable;

import java.util.Locale;

/** Egg rarity = coat rarity of what hatches. Also the egg texture color. */
public enum EggRarity implements StringRepresentable {
    COMMON, UNCOMMON, RARE, EPIC, LEGENDARY;

    @Override
    public String getSerializedName() {
        return name().toLowerCase(Locale.ROOT);
    }

    public String displayName() {
        String n = getSerializedName();
        return Character.toUpperCase(n.charAt(0)) + n.substring(1);
    }
}
