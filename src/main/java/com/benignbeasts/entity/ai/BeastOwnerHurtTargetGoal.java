package com.benignbeasts.entity.ai;

import com.benignbeasts.entity.BeastCommand;
import com.benignbeasts.entity.BeastEntity;
import net.minecraft.world.entity.ai.goal.target.OwnerHurtTargetGoal;

/** Fights whatever its owner attacks, but only while told to FOLLOW. */
public class BeastOwnerHurtTargetGoal extends OwnerHurtTargetGoal {
    private final BeastEntity beast;

    public BeastOwnerHurtTargetGoal(BeastEntity beast) {
        super(beast);
        this.beast = beast;
    }

    @Override
    public boolean canUse() {
        return beast.getCommand() == BeastCommand.FOLLOW && !beast.refusesToWork() && super.canUse();
    }
}
