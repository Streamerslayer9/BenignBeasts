package com.benignbeasts.entity.ai;

import com.benignbeasts.entity.BeastCommand;
import com.benignbeasts.entity.BeastEntity;
import net.minecraft.world.entity.ai.goal.target.OwnerHurtByTargetGoal;

/** Fights whatever hurt its owner, but only while told to FOLLOW. */
public class BeastOwnerHurtByTargetGoal extends OwnerHurtByTargetGoal {
    private final BeastEntity beast;

    public BeastOwnerHurtByTargetGoal(BeastEntity beast) {
        super(beast);
        this.beast = beast;
    }

    @Override
    public boolean canUse() {
        return beast.getCommand() == BeastCommand.FOLLOW && !beast.refusesToWork() && super.canUse();
    }
}
