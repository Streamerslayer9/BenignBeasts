package com.benignbeasts.entity;

/** What a tamed beast is told to do. Empty-hand right-click on your own beast cycles FOLLOW -> WANDER -> SIT. */
public enum BeastCommand {
    FOLLOW, WANDER, SIT;

    public String id() {
        return name().toLowerCase(java.util.Locale.ROOT);
    }

    public BeastCommand next() {
        BeastCommand[] all = values();
        return all[(ordinal() + 1) % all.length];
    }

    public static BeastCommand byOrdinal(int i) {
        BeastCommand[] all = values();
        return all[Math.max(0, Math.min(all.length - 1, i))];
    }
}
