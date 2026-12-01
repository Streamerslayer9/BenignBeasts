package com.benignbeasts.entity.ai;

import com.benignbeasts.entity.BeastEntity;
import net.minecraft.world.entity.ai.goal.Goal;

import java.util.Comparator;
import java.util.EnumSet;
import java.util.List;

/**
 * Wild pack behaviour: wild members of the same species within range pick the one with the lowest entity id
 * as leader; everyone else drifts back toward the leader if they wander too far, so the pack sticks together.
 * (Combat is shared separately: HurtByTargetGoal.setAlertOthers makes the whole pack join a fight.)
 */
public class PackFollowGoal extends Goal {
    private static final double SEARCH_RADIUS = 24.0;
    private static final double START_DISTANCE_SQR = 16.0 * 16.0; // only drift back once this far from the leader
    private static final double STOP_DISTANCE_SQR = 10.0 * 10.0;  // and stop well short of crowding the leader

    private final BeastEntity mob;
    private final double speed;
    private BeastEntity leader;
    private int recalcDelay;

    public PackFollowGoal(BeastEntity mob, double speed) {
        this.mob = mob;
        this.speed = speed;
        setFlags(EnumSet.of(Flag.MOVE));
    }

    @Override
    public boolean canUse() {
        if (mob.isTame() || mob.getTarget() != null) return false;
        if (mob.getRandom().nextInt(10) != 0) return false; // don't scan every tick

        List<BeastEntity> pack = mob.level().getEntitiesOfClass(BeastEntity.class,
                mob.getBoundingBox().inflate(SEARCH_RADIUS),
                e -> e.getType() == mob.getType() && !e.isTame() && e.isAlive());
        BeastEntity best = pack.stream().min(Comparator.comparingInt(BeastEntity::getId)).orElse(null);
        if (best == null || best == mob) return false; // alone, or this one is the leader
        if (mob.distanceToSqr(best) < START_DISTANCE_SQR) return false;

        this.leader = best;
        return true;
    }

    @Override
    public boolean canContinueToUse() {
        return leader != null && leader.isAlive() && !mob.isTame() && mob.getTarget() == null
                && mob.distanceToSqr(leader) > STOP_DISTANCE_SQR;
    }

    @Override
    public void start() {
        recalcDelay = 0;
    }

    @Override
    public void tick() {
        if (--recalcDelay <= 0) {
            recalcDelay = adjustedTickDelay(10);
            mob.getNavigation().moveTo(leader, speed);
        }
    }

    @Override
    public void stop() {
        leader = null;
        mob.getNavigation().stop();
    }
}
