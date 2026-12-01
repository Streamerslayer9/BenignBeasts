package com.benignbeasts.entity;

/**
 * Every affection number in one place. PLACEHOLDERS until real odds/values are decided.
 * 20 ticks = 1 second, 1200 = 1 minute, 24000 = 1 Minecraft day.
 */
public final class AffectionRules {
    private AffectionRules() {}

    public static final int MIN = -100;
    public static final int MAX = 100;
    public static final int START = 10;                // affection right after taming

    // ---- raising
    public static final int FAVORITE_FOOD = 8;         // feeding its favorite food
    public static final int OTHER_FOOD = 2;            // feeding any other tame item (raw meat, etc.)
    public static final int PET = 1;                   // petting (sneak + empty hand)
    public static final int PET_COOLDOWN_TICKS = 100;  // 5 seconds between pets that count
    public static final int SLEEP = 8;                 // owner sleeps through the night near it
    public static final int SLEEP_RADIUS = 16;
    public static final int KILL = 1;                  // it, or its owner nearby, kills a mob
    public static final int KILL_RADIUS = 16;
    public static final int TOGETHER_TICKS = 1200;     // +1 per minute out and about with the owner (Follow)
    public static final int TOGETHER_RADIUS = 12;

    // ---- lowering
    public static final int HIT_PENALTY = 5;           // owner hits it
    public static final int ACCIDENT_WINDOW_TICKS = 200; // petting within 10 s refunds the hit
    public static final int UNFED_THRESHOLD = 72000;   // 3 days without being fed
    public static final int UNFED_STEP = 12000;        // then -1 every 10 minutes
    public static final int SIT_THRESHOLD = 12000;     // 10 minutes sitting
    public static final int SIT_STEP = 6000;           // then -1 every 5 minutes

    // ---- "asks for attention" (particles + sound)
    public static final int ATTENTION_MIN_AFFECTION = 50;
    public static final int ATTENTION_AFTER_TICKS = 6000; // 5 minutes without interaction
}
