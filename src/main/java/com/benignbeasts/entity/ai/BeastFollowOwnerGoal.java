package com.benignbeasts.entity.ai;

import com.benignbeasts.entity.BeastCommand;
import com.benignbeasts.entity.BeastEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;

import java.util.EnumSet;

/**
 * Follow the owner, but only while the beast's command is FOLLOW.
 *
 * It WALKS to you. It only teleports if you are TELEPORT_DISTANCE blocks away or more and it has stayed
 * that far behind for TELEPORT_GRACE_TICKS (i.e. it tried to catch up and couldn't).
 */
public class BeastFollowOwnerGoal extends Goal {
    public static final double TELEPORT_DISTANCE = 30.0;
    public static final int TELEPORT_GRACE_TICKS = 40; // 2 seconds

    private final BeastEntity beast;
    private final double speed;
    private final double startDistanceSqr;
    private final double stopDistanceSqr;

    private LivingEntity owner;
    private int recalcDelay;
    private int farTicks;

    public BeastFollowOwnerGoal(BeastEntity beast, double speed, float startDistance, float stopDistance) {
        this.beast = beast;
        this.speed = speed;
        this.startDistanceSqr = startDistance * startDistance;
        this.stopDistanceSqr = stopDistance * stopDistance;
        setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    private boolean ownerUsable(LivingEntity o) {
        return o != null && o.isAlive() && !o.isSpectator() && o.level() == beast.level();
    }

    private boolean blocked() {
        return beast.getCommand() != BeastCommand.FOLLOW
                || !beast.isTame() || beast.isOrderedToSit() || beast.isPassenger() || beast.isLeashed();
    }

    @Override
    public boolean canUse() {
        if (blocked()) return false;
        LivingEntity o = beast.getOwner();
        if (!ownerUsable(o)) return false;
        if (beast.distanceToSqr(o) < startDistanceSqr) return false;
        this.owner = o;
        return true;
    }

    @Override
    public boolean canContinueToUse() {
        if (blocked() || !ownerUsable(owner)) return false;
        return beast.distanceToSqr(owner) > stopDistanceSqr;
    }

    @Override
    public void start() {
        recalcDelay = 0;
        farTicks = 0;
    }

    @Override
    public void stop() {
        owner = null;
        beast.getNavigation().stop();
    }

    @Override
    public void tick() {
        beast.getLookControl().setLookAt(owner, 10.0F, (float) beast.getMaxHeadXRot());

        boolean veryFar = beast.distanceToSqr(owner) >= TELEPORT_DISTANCE * TELEPORT_DISTANCE;
        farTicks = veryFar ? farTicks + 1 : 0;

        if (--recalcDelay > 0) return;
        recalcDelay = adjustedTickDelay(10);

        if (farTicks >= TELEPORT_GRACE_TICKS) {
            if (teleportToOwner()) {
                farTicks = 0;
                return;
            }
        }
        beast.getNavigation().moveTo(owner, speed); // normal case: walk to the owner
    }

    // ------------------------------------------------------------ teleport

    private boolean teleportToOwner() {
        BlockPos base = owner.blockPosition();
        int range = Math.max(3, (int) Math.ceil(beast.getBbWidth()) + 2); // big beasts need more room
        for (int i = 0; i < 30; i++) {
            int dx = beast.getRandom().nextInt(range * 2 + 1) - range;
            int dy = beast.getRandom().nextInt(3) - 1;
            int dz = beast.getRandom().nextInt(range * 2 + 1) - range;
            if (tryTeleportTo(base.getX() + dx, base.getY() + dy, base.getZ() + dz)) {
                return true;
            }
        }
        return false;
    }

    private boolean tryTeleportTo(int x, int y, int z) {
        // don't land right on top of the owner
        if (Math.abs(x + 0.5 - owner.getX()) < 2.0 && Math.abs(z + 0.5 - owner.getZ()) < 2.0) return false;

        BlockPos pos = new BlockPos(x, y, z);
        Level level = beast.level();
        BlockState below = level.getBlockState(pos.below());
        if (below.getCollisionShape(level, pos.below()).isEmpty()) return false; // nothing to stand on
        if (below.getBlock() instanceof LeavesBlock) return false;
        if (!level.getFluidState(pos).isEmpty()) return false;

        BlockPos shift = pos.subtract(beast.blockPosition());
        if (!level.noCollision(beast, beast.getBoundingBox().move(shift.getX(), shift.getY(), shift.getZ()))) {
            return false; // the whole hitbox has to fit
        }

        beast.moveTo(x + 0.5, y, z + 0.5, beast.getYRot(), beast.getXRot());
        beast.getNavigation().stop();
        return true;
    }
}
