package com.benignbeasts.entity.ai;

import com.benignbeasts.entity.BeastEntity;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.ai.goal.Goal;

import java.util.Comparator;
import java.util.EnumSet;
import java.util.List;

/**
 * Two beasts in love walk to each other and mate. Like vanilla's BreedGoal, except the "close enough" distance
 * grows with their size (vanilla's 3 blocks is smaller than a Trex's hitbox, so they could never get that close).
 */
public class BeastBreedGoal extends Goal {
    private final BeastEntity beast;
    private final double speed;
    private BeastEntity partner;
    private int loveTime;

    public BeastBreedGoal(BeastEntity beast, double speed) {
        this.beast = beast;
        this.speed = speed;
        setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    @Override
    public boolean canUse() {
        if (!beast.isInLove()) return false;
        partner = findPartner();
        return partner != null;
    }

    @Override
    public boolean canContinueToUse() {
        return partner != null && partner.isAlive() && partner.isInLove() && beast.isInLove() && loveTime < 600;
    }

    @Override
    public void stop() {
        partner = null;
        loveTime = 0;
    }

    @Override
    public void tick() {
        beast.getLookControl().setLookAt(partner, 10.0F, (float) beast.getMaxHeadXRot());
        beast.getNavigation().moveTo(partner, speed);
        loveTime++;

        double reach = (beast.getBbWidth() + partner.getBbWidth()) * 0.5D + 2.5D;
        if (loveTime >= adjustedTickDelay(60) && beast.distanceToSqr(partner) < reach * reach
                && beast.level() instanceof ServerLevel serverLevel) {
            beast.startBreeding(serverLevel, partner);
        }
    }

    private BeastEntity findPartner() {
        List<BeastEntity> near = beast.level().getEntitiesOfClass(BeastEntity.class,
                beast.getBoundingBox().inflate(16.0D), e -> e != beast && beast.canMate(e));
        return near.stream().min(Comparator.comparingDouble(beast::distanceToSqr)).orElse(null);
    }
}
