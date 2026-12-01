package com.benignbeasts.entity;

import net.minecraft.util.RandomSource;

import java.util.Locale;

/** The six personality types from the client's design. How each one is tamed lives in TamingRules. */
public enum Personality {
    CONFIDENT, SHY, ARROGANT, LONER, PROTECTIVE, PLAYFUL;

    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    public static Personality byId(String id) {
        for (Personality p : values()) {
            if (p.id().equals(id)) return p;
        }
        return CONFIDENT;
    }

    /** Placeholder: every personality is equally likely until the client says otherwise. */
    public static Personality random(RandomSource random) {
        Personality[] all = values();
        return all[random.nextInt(all.length)];
    }
}
