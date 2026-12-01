package com.benignbeasts.entity.ai;

import com.benignbeasts.entity.BeastCommand;
import com.benignbeasts.entity.BeastEntity;
import net.minecraft.world.entity.ai.goal.FollowOwnerGoal;

/** Vanilla follow-owner, but only while the beast's command is FOLLOW. */
public class BeastFollowOwnerGoal extends FollowOwnerGoal {
    private final BeastEntity beast;

    public BeastFollowOwnerGoal(BeastEntity beast, double speed, float startDistance, float stopDistance) {
        super(beast, speed, startDistance, stopDistance, false);
        this.beast = beast;
    }

    @Override
    public boolean canUse() {
        return beast.getCommand() == BeastCommand.FOLLOW && super.canUse();
    }

    @Override
    public boolean canContinueToUse() {
        return beast.getCommand() == BeastCommand.FOLLOW && super.canContinueToUse();
    }
}
