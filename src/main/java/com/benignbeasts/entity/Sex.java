package com.benignbeasts.entity;

import java.util.Locale;

/** NONE is for hybrids (they ignore genders) and for beasts that haven't been assigned yet. */
public enum Sex {
    NONE, MALE, FEMALE;

    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    public static Sex byOrdinal(int i) {
        Sex[] all = values();
        return all[Math.max(0, Math.min(all.length - 1, i))];
    }
}
