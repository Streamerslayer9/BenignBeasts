package com.benignbeasts.entity.ai;

import com.benignbeasts.entity.BeastEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.util.DefaultRandomPos;
import net.minecraft.world.phys.Vec3;

import java.util.Comparator;
import java.util.EnumSet;

/**
 * Keeps wild pack members from bunching up: if another wild member of the same species is closer than
 * MIN_SPACING blocks, step away from it. Works together with PackFollowGoal, which keeps the pack from
 * drifting too far apart, so the pack settles into a loose group instead of a pile.
 */
public class PackSpacingGoal extends Goal {
    public static final double MIN_SPACING = 7.0;

    private final BeastEntity mob;
    private final double speed;
    private Vec3 target;

    public PackSpacingGoal(BeastEntity mob, double speed) {
        this.mob = mob;
        this.speed = speed;
        setFlags(EnumSet.of(Flag.MOVE));
    }

    @Override
    public boolean canUse() {
        if (mob.isTame() || mob.getTarget() != null) return false;
        if (mob.getRandom().nextInt(5) != 0) return false; // don't scan every tick

        BeastEntity nearest = mob.level().getEntitiesOfClass(BeastEntity.class,
                        mob.getBoundingBox().inflate(MIN_SPACING),
                        e -> e != mob && e.getType() == mob.getType() && !e.isTame() && e.isAlive()
                                && mob.distanceToSqr(e) < MIN_SPACING * MIN_SPACING)
                .stream().min(Comparator.comparingDouble(mob::distanceToSqr)).orElse(null);
        if (nearest == null) return false;

        Vec3 away = DefaultRandomPos.getPosAway(mob, 10, 4, nearest.position());
        if (away == null) return false;
        this.target = away;
        return true;
    }

    @Override
    public boolean canContinueToUse() {
        return target != null && !mob.getNavigation().isDone() && !mob.isTame() && mob.getTarget() == null;
    }

    @Override
    public void start() {
        mob.getNavigation().moveTo(target.x, target.y, target.z, speed);
    }

    @Override
    public void stop() {
        target = null;
    }
}
