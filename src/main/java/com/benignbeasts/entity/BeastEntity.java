package com.benignbeasts.entity;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.RandomSource;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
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
 * Base class for every beast. Extends TamableAnimal so taming (step 2) and breeding (step 4)
 * can be added without changing the class hierarchy.
 *
 * Step 1 gives it: GeckoLib animation, a coat (texture) that is saved and synced, and sounds.
 */
public abstract class BeastEntity extends TamableAnimal implements GeoEntity {
    private static final EntityDataAccessor<String> COAT =
            SynchedEntityData.defineId(BeastEntity.class, EntityDataSerializers.STRING);

    private final AnimatableInstanceCache geoCache = GeckoLibUtil.createInstanceCache(this);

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

    // ------------------------------------------------------------------ coat

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        this.entityData.define(COAT, "");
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

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putString("Coat", getCoat());
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        setCoat(tag.getString("Coat"));
    }

    @Nullable
    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty,
                                        MobSpawnType reason, @Nullable SpawnGroupData spawnData,
                                        @Nullable CompoundTag dataTag) {
        if (getCoat().isEmpty()) {
            // Natural spawns are Common (85%) or Uncommon (15%). Placeholder odds.
            RandomSource random = level.getRandom();
            List<String> pool = random.nextFloat() < 0.15F ? species().uncommonCoats() : species().commonCoats();
            setCoat(pool.get(random.nextInt(pool.size())));
        }
        return super.finalizeSpawn(level, difficulty, reason, spawnData, dataTag);
    }

    // ------------------------------------------------------------ breeding stubs (step 4)

    @Nullable
    @Override
    public AgeableMob getBreedOffspring(ServerLevel level, AgeableMob other) {
        return null; // eggs, not babies - added in the breeding step
    }

    @Override
    public boolean isFood(ItemStack stack) {
        return false; // taming/feeding comes in step 2; stops wheat putting it "in love"
    }

    // --------------------------------------------------------------- animation

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        String prefix = "animation." + species().id() + ".";
        RawAnimation idle = RawAnimation.begin().thenLoop(prefix + "idle");
        RawAnimation walk = RawAnimation.begin().thenLoop(prefix + species().walkAnim());
        RawAnimation run = RawAnimation.begin().thenLoop(prefix + species().runAnim());
        RawAnimation attack = RawAnimation.begin().then(prefix + species().attackAnim(), Animation.LoopType.PLAY_ONCE);

        // Movement: idle / walk / run (run while it has an attack target)
        controllers.add(new AnimationController<>(this, "move", 6, state -> {
            if (state.isMoving()) {
                return state.setAndContinue(this.isAggressive() ? run : walk);
            }
            return state.setAndContinue(idle);
        }));

        // One-shot animations, triggered from code with triggerAnim("action", "<name>")
        controllers.add(new AnimationController<>(this, "action", 0, state -> PlayState.STOP)
                .triggerableAnim("attack", attack));
    }

    @Override
    public boolean doHurtTarget(Entity target) {
        boolean hit = super.doHurtTarget(target);
        if (hit && !this.level().isClientSide()) {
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
