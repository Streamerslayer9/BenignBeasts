package com.benignbeasts.entity;

import com.benignbeasts.entity.ai.BeastFollowOwnerGoal;
import com.benignbeasts.entity.ai.BeastOwnerHurtByTargetGoal;
import com.benignbeasts.entity.ai.BeastOwnerHurtTargetGoal;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.RandomSource;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.SitWhenOrderedToGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animation.AnimatableManager;
import software.bernie.geckolib.core.animation.Animation;
import software.bernie.geckolib.core.animation.AnimationController;
import software.bernie.geckolib.core.animation.RawAnimation;
import software.bernie.geckolib.core.object.PlayState;
import software.bernie.geckolib.util.GeckoLibUtil;

import java.util.List;

/**
 * Base class for every beast. Extends TamableAnimal so breeding (a later step) can be added
 * without changing the class hierarchy.
 *
 * Step 1: GeckoLib animation, coat (texture), sounds.
 * Step 2: personality, taming, owner, and FOLLOW / WANDER / SIT commands.
 */
public abstract class BeastEntity extends TamableAnimal implements GeoEntity {
    private static final EntityDataAccessor<String> COAT =
            SynchedEntityData.defineId(BeastEntity.class, EntityDataSerializers.STRING);
    private static final EntityDataAccessor<String> PERSONALITY =
            SynchedEntityData.defineId(BeastEntity.class, EntityDataSerializers.STRING);
    private static final EntityDataAccessor<Integer> COMMAND =
            SynchedEntityData.defineId(BeastEntity.class, EntityDataSerializers.INT);

    private final AnimatableInstanceCache geoCache = GeckoLibUtil.createInstanceCache(this);

    /**
     * Client-side bookkeeping for head-look so the head offset is never added twice
     * (see BeastModel.setCustomAnimations). Not saved, not synced.
     */
    public static final class HeadLookState {
        public float baseX, baseY;
        public float lastX = Float.NaN, lastY = Float.NaN;
    }

    public final HeadLookState headLook = new HeadLookState();

    protected BeastEntity(EntityType<? extends BeastEntity> type, Level level) {
        super(type, level);
        setMaxUpStep(1.5F); // big legs: step up blocks without jumping
    }

    public abstract BeastSpecies species();

    public static AttributeSupplier.Builder createAttributes(BeastSpecies s) {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, s.maxHealth())
                .add(Attributes.MOVEMENT_SPEED, s.moveSpeed())
                .add(Attributes.ATTACK_DAMAGE, s.attackDamage())
                .add(Attributes.ATTACK_KNOCKBACK, s.attackKnockback())
                .add(Attributes.KNOCKBACK_RESISTANCE, s.knockbackResistance())
                .add(Attributes.FOLLOW_RANGE, 24.0);
    }

    // ------------------------------------------------------------ synced data

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        this.entityData.define(COAT, "");
        this.entityData.define(PERSONALITY, "");
        this.entityData.define(COMMAND, BeastCommand.FOLLOW.ordinal());
    }

    public String getCoat() {
        return this.entityData.get(COAT);
    }

    public void setCoat(String coat) {
        this.entityData.set(COAT, coat);
    }

    /** Used by the renderer; falls back to the first common coat if none is set yet. */
    public String getCoatOrDefault() {
        String coat = getCoat();
        return coat.isEmpty() ? species().commonCoats().get(0) : coat;
    }

    public Personality getPersonality() {
        return Personality.byId(this.entityData.get(PERSONALITY));
    }

    public void setPersonality(Personality personality) {
        this.entityData.set(PERSONALITY, personality.id());
    }

    public BeastCommand getCommand() {
        return BeastCommand.byOrdinal(this.entityData.get(COMMAND));
    }

    public void setCommand(BeastCommand command) {
        this.entityData.set(COMMAND, command.ordinal());
        boolean sit = command == BeastCommand.SIT;
        setOrderedToSit(sit);
        setInSittingPose(sit);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putString("Coat", getCoat());
        tag.putString("Personality", this.entityData.get(PERSONALITY));
        tag.putInt("Command", this.entityData.get(COMMAND));
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        setCoat(tag.getString("Coat"));
        this.entityData.set(PERSONALITY, tag.getString("Personality"));
        if (tag.contains("Command")) {
            this.entityData.set(COMMAND, tag.getInt("Command"));
        }
    }

    @Nullable
    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty,
                                        MobSpawnType reason, @Nullable SpawnGroupData spawnData,
                                        @Nullable CompoundTag dataTag) {
        RandomSource random = level.getRandom();
        if (getCoat().isEmpty()) {
            // Natural spawns are Common (85%) or Uncommon (15%). Placeholder odds.
            List<String> pool = random.nextFloat() < 0.15F ? species().uncommonCoats() : species().commonCoats();
            setCoat(pool.get(random.nextInt(pool.size())));
        }
        if (this.entityData.get(PERSONALITY).isEmpty()) {
            setPersonality(Personality.random(random));
        }
        return super.finalizeSpawn(level, difficulty, reason, spawnData, dataTag);
    }

    // ------------------------------------------------------------------ taming

    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        boolean clientSide = this.level().isClientSide();

        if (!isTame()) {
            if (species().tameItem().test(stack)) {
                if (!clientSide) attemptTame(player, stack);
                return InteractionResult.sidedSuccess(clientSide);
            }
            return super.mobInteract(player, hand);
        }

        // Your own tamed beast: empty main hand cycles FOLLOW -> WANDER -> SIT
        if (isOwnedBy(player) && hand == InteractionHand.MAIN_HAND && stack.isEmpty()) {
            if (!clientSide) cycleCommand(player);
            return InteractionResult.sidedSuccess(clientSide);
        }
        return super.mobInteract(player, hand);
    }

    private void attemptTame(Player player, ItemStack stack) {
        TamingRules.Result result = TamingRules.evaluate(this, player);

        if (!result.conditionsMet()) {
            // Refuses, item is not used up. The hint is for testing and can be removed later.
            player.displayClientMessage(
                    Component.translatable("message.benignbeasts.hint." + getPersonality().id(), getDisplayName()), true);
            this.level().broadcastEntityEvent(this, (byte) 6); // smoke
            return;
        }

        if (!player.getAbilities().instabuild) {
            stack.shrink(1);
        }

        if (this.random.nextDouble() < result.chance()) {
            this.tame(player);
            setCommand(BeastCommand.FOLLOW);
            getNavigation().stop();
            setTarget(null);
            this.level().broadcastEntityEvent(this, (byte) 7); // hearts
            player.displayClientMessage(Component.translatable("message.benignbeasts.tamed", getDisplayName()), true);
        } else {
            this.level().broadcastEntityEvent(this, (byte) 6); // smoke
            player.displayClientMessage(Component.translatable("message.benignbeasts.tame_failed", getDisplayName()), true);
        }
    }

    private void cycleCommand(Player player) {
        BeastCommand next = getCommand().next();
        setCommand(next);
        getNavigation().stop();
        player.displayClientMessage(
                Component.translatable("message.benignbeasts.command." + next.id(), getDisplayName()), true);
    }

    /** A tamed beast never targets its owner or its owner's other pets. */
    @Override
    public boolean canAttack(LivingEntity target) {
        if (isTame()) {
            if (isOwnedBy(target)) return false;
            if (target instanceof TamableAnimal other && other.isTame()
                    && other.getOwnerUUID() != null && other.getOwnerUUID().equals(getOwnerUUID())) {
                return false;
            }
        }
        return super.canAttack(target);
    }

    /**
     * Goals shared by every beast type. Priorities: Sit 1, Follow 3. Species-type classes use
     * Float 0, Melee 2, Stroll 4, Look 5-6, and call this from registerGoals().
     */
    protected void registerTameGoals() {
        this.goalSelector.addGoal(1, new SitWhenOrderedToGoal(this));
        this.goalSelector.addGoal(3, new BeastFollowOwnerGoal(this, 1.1D, 12.0F, 5.0F));
        this.targetSelector.addGoal(1, new BeastOwnerHurtByTargetGoal(this));
        this.targetSelector.addGoal(2, new BeastOwnerHurtTargetGoal(this));
    }

    // ------------------------------------------------------ breeding stubs (later)

    @Nullable
    @Override
    public AgeableMob getBreedOffspring(ServerLevel level, AgeableMob other) {
        return null; // eggs, not babies - added in the breeding step
    }

    @Override
    public boolean isFood(ItemStack stack) {
        return false; // keeps vanilla "love mode" off; feeding/affection comes in a later step
    }

    // --------------------------------------------------------------- animation

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        String prefix = "animation." + species().id() + ".";
        RawAnimation idle = RawAnimation.begin().thenLoop(prefix + "idle");
        RawAnimation walk = RawAnimation.begin().thenLoop(prefix + species().walkAnim());
        RawAnimation run = RawAnimation.begin().thenLoop(prefix + species().runAnim());

        // Movement: idle / walk / run (run while it has an attack target)
        controllers.add(new AnimationController<>(this, "move", 6, state -> {
            if (state.isMoving()) {
                return state.setAndContinue(this.isAggressive() ? run : walk);
            }
            return state.setAndContinue(idle);
        }));

        // One-shot animations, triggered from code with triggerAnim("action", "<name>")
        AnimationController<BeastEntity> action = new AnimationController<>(this, "action", 0, state -> PlayState.STOP);
        if (!species().attackAnim().isEmpty()) {
            action.triggerableAnim("attack",
                    RawAnimation.begin().then(prefix + species().attackAnim(), Animation.LoopType.PLAY_ONCE));
        }
        controllers.add(action);
    }

    @Override
    public boolean doHurtTarget(Entity target) {
        boolean hit = super.doHurtTarget(target);
        if (hit && !this.level().isClientSide() && !species().attackAnim().isEmpty()) {
            triggerAnim("action", "attack");
        }
        return hit;
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return this.geoCache;
    }

    // ------------------------------------------------------ sounds (vanilla placeholders)

    @Override
    protected SoundEvent getAmbientSound() {
        return SoundEvents.RAVAGER_AMBIENT;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.RAVAGER_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.RAVAGER_DEATH;
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
        this.playSound(SoundEvents.RAVAGER_STEP, 0.6F, 0.8F);
    }
}
