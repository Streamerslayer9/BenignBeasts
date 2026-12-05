package com.benignbeasts.entity;

/**
 * Growth stages. A beast that hatches from an egg starts as a Hatchling and grows through the stages
 * until it is a full-size Adult. Wild spawns and anything saved before this existed are Adults.
 * PLACEHOLDER numbers. 20 ticks = 1 second.
 *
 *   stage 0 Hatchling   30% size
 *   stage 1 Juvenile    50% size
 *   stage 2 Adolescent  75% size
 *   stage 3 Adult       100% size (the model exactly as drawn)
 */
public final class GrowthRules {
    private GrowthRules() {}

    public static final int ADULT_STAGE = 3;
    public static final float[] STAGE_SCALE = {0.30F, 0.50F, 0.75F, 1.00F};

    /** Time spent in each growing stage: 8000 ticks (about 6.7 minutes) x 3 = 20 minutes from hatching to Adult. */
    public static final int STAGE_TICKS = 8000;
    public static final int ADULT_TICKS = STAGE_TICKS * ADULT_STAGE;

    public static int stageFor(int growthTicks) {
        return Math.max(0, Math.min(ADULT_STAGE, growthTicks / STAGE_TICKS));
    }

    public static float scaleFor(int stage) {
        return STAGE_SCALE[Math.max(0, Math.min(ADULT_STAGE, stage))];
    }
}
