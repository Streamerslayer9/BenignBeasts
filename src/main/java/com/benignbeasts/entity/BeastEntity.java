package com.benignbeasts.entity;

import com.benignbeasts.block.BeastEggBlock;
import com.benignbeasts.block.BeastEggBlockEntity;
import com.benignbeasts.block.EggRarity;
import com.benignbeasts.entity.ai.BeastBreedGoal;
import com.benignbeasts.entity.ai.BeastFollowOwnerGoal;
import com.benignbeasts.entity.ai.BeastOwnerHurtByTargetGoal;
import com.benignbeasts.entity.ai.BeastOwnerHurtTargetGoal;
import com.benignbeasts.item.BeastEggItem;
import com.benignbeasts.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.SitWhenOrderedToGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animation.AnimatableManager;
import software.bernie.geckolib.core.animation.Animation;
import software.bernie.geckolib.core.animation.AnimationController;
import software.bernie.geckolib.core.animation.RawAnimation;
import software.bernie.geckolib.core.object.PlayState;
import software.bernie.geckolib.util.GeckoLibUtil;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * Base class for every beast. Extends TamableAnimal so breeding (a later step) can be added
 * without changing the class hierarchy.
 *
 * Step 1: GeckoLib animation, coat (texture), sounds.
 * Step 2: personality, taming, owner, and FOLLOW / WANDER / SIT commands.
 * Step 4: affection (see AffectionRules / AffectionTier).
 * Step 5: saddles and riding (owner only).
 * Step 8: growth stages (hatchlings grow up; see GrowthRules).
 * Step 7: sex, breeding, pregnancy, egg laying, inherited stats (see BreedingRules / Genes).
 */
public abstract class BeastEntity extends TamableAnimal implements GeoEntity {
    private static final EntityDataAccessor<String> COAT =
            SynchedEntityData.defineId(BeastEntity.class, EntityDataSerializers.STRING);
    private static final EntityDataAccessor<String> PERSONALITY =
            SynchedEntityData.defineId(BeastEntity.class, EntityDataSerializers.STRING);
    private static final EntityDataAccessor<Integer> COMMAND =
            SynchedEntityData.defineId(BeastEntity.class, EntityDataSerializers.INT);

    private static final EntityDataAccessor<Integer> GROWTH_STAGE =
            SynchedEntityData.defineId(BeastEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> SEX =
            SynchedEntityData.defineId(BeastEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> PREGNANT =
            SynchedEntityData.defineId(BeastEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> SADDLED =
            SynchedEntityData.defineId(BeastEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Integer> AFFECTION =
            SynchedEntityData.defineId(BeastEntity.class, EntityDataSerializers.INT);

    private static final UUID HEALTH_MOD = UUID.fromString("7f1b3c10-2d55-4c60-9a11-b1e0a0000001");
    private static final UUID SPEED_MOD = UUID.fromString("7f1b3c10-2d55-4c60-9a11-b1e0a0000002");
    private static final UUID DAMAGE_MOD = UUID.fromString("7f1b3c10-2d55-4c60-9a11-b1e0a0000003");

    private static final UUID GROWTH_HEALTH_MOD = UUID.fromString("7f1b3c10-2d55-4c60-9a11-b1e0a0000021");
    private static final UUID GROWTH_DAMAGE_MOD = UUID.fromString("7f1b3c10-2d55-4c60-9a11-b1e0a0000022");
    private static final UUID GENE_HEALTH_MOD = UUID.fromString("7f1b3c10-2d55-4c60-9a11-b1e0a0000011");
    private static final UUID GENE_SPEED_MOD = UUID.fromString("7f1b3c10-2d55-4c60-9a11-b1e0a0000012");
    private static final UUID GENE_DAMAGE_MOD = UUID.fromString("7f1b3c10-2d55-4c60-9a11-b1e0a0000013");

    // growth bookkeeping (saved): ticks since hatching, capped at GrowthRules.ADULT_TICKS
    private int growthTicks = GrowthRules.ADULT_TICKS;

    // breeding bookkeeping (saved)
    private Genes genes = Genes.DEFAULT;
    private int pregnantTicks;
    private int clutchSize;
    private EggRarity mateRarity = EggRarity.COMMON;
    private Genes mateGenes = Genes.DEFAULT;

    // affection bookkeeping (saved; see add/readAdditionalSaveData)
    private int unfedTicks;
    private int sitTicks;
    private int togetherTicks;
    private int sinceInteractTicks;
    private int pendingHitPenalty;
    private int lastHitTick = -100000;
    private int lastPetTick = -100000;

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
        this.entityData.define(AFFECTION, 0);
        this.entityData.define(SADDLED, false);
        this.entityData.define(GROWTH_STAGE, GrowthRules.ADULT_STAGE); // adult unless it hatches
        this.entityData.define(SEX, Sex.NONE.ordinal());
        this.entityData.define(PREGNANT, false);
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
        tag.putBoolean("Saddled", isSaddled());
        tag.putInt("GrowthTicks", growthTicks);
        tag.putInt("Sex", this.entityData.get(SEX));
        tag.putBoolean("Pregnant", isPregnant());
        tag.putInt("PregnantTicks", pregnantTicks);
        tag.putInt("ClutchSize", clutchSize);
        tag.putString("MateRarity", mateRarity.getSerializedName());
        tag.put("MateGenes", mateGenes.save());
        tag.put("Genes", genes.save());
        tag.putInt("Affection", getAffection());
        tag.putInt("UnfedTicks", unfedTicks);
        tag.putInt("SitTicks", sitTicks);
        tag.putInt("TogetherTicks", togetherTicks);
        tag.putInt("SinceInteractTicks", sinceInteractTicks);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        setCoat(tag.getString("Coat"));
        this.entityData.set(PERSONALITY, tag.getString("Personality"));
        if (tag.contains("Command")) {
            this.entityData.set(COMMAND, tag.getInt("Command"));
        }
        this.entityData.set(SADDLED, tag.getBoolean("Saddled"));
        growthTicks = tag.contains("GrowthTicks") ? tag.getInt("GrowthTicks") : GrowthRules.ADULT_TICKS;
        this.entityData.set(GROWTH_STAGE, GrowthRules.stageFor(growthTicks));
        refreshDimensions();
        this.entityData.set(SEX, tag.getInt("Sex"));
        this.entityData.set(PREGNANT, tag.getBoolean("Pregnant"));
        pregnantTicks = tag.getInt("PregnantTicks");
        clutchSize = tag.getInt("ClutchSize");
        mateRarity = EggRarity.COMMON;
        for (EggRarity r : EggRarity.values()) {
            if (r.getSerializedName().equals(tag.getString("MateRarity"))) mateRarity = r;
        }
        mateGenes = Genes.load(tag.getCompound("MateGenes"));
        genes = Genes.load(tag.getCompound("Genes"));
        applyStatMods();
        this.entityData.set(AFFECTION, tag.getInt("Affection"));
        unfedTicks = tag.getInt("UnfedTicks");
        sitTicks = tag.getInt("SitTicks");
        togetherTicks = tag.getInt("TogetherTicks");
        sinceInteractTicks = tag.getInt("SinceInteractTicks");
        applyAffectionBuffs(); // buffs are not saved; rebuild them from the saved affection
    }

    @Nullable
    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty,
                                        MobSpawnType reason, @Nullable SpawnGroupData spawnData,
                                        @Nullable CompoundTag dataTag) {
        RandomSource random = level.getRandom();
        if (spawnData == null) {
            // Vanilla animals spawn as babies 5% of the time. Beasts are always spawned as adults.
            spawnData = new AgeableMob.AgeableMobGroupData(false);
        }
        if (getSex() == Sex.NONE) {
            setSex(random.nextBoolean() ? Sex.MALE : Sex.FEMALE);
        }
        if (getCoat().isEmpty()) {
            // Natural spawns are Common (85%) or Uncommon (15%). Placeholder odds.
            List<String> pool = random.nextFloat() < 0.15F ? species().uncommonCoats() : species().commonCoats();
            setCoat(pool.get(random.nextInt(pool.size())));
        }
        if (this.entityData.get(PERSONALITY).isEmpty()) {
            setPersonality(Personality.random(random));
        }
        SpawnGroupData result = super.finalizeSpawn(level, difficulty, reason, spawnData, dataTag);
        applyStatMods();
        return result;
    }

    // --------------------------------------------------------------- affection

    public int getAffection() {
        return this.entityData.get(AFFECTION);
    }

    public AffectionTier getAffectionTier() {
        return AffectionTier.of(getAffection());
    }

    /** Below 0 affection a tamed beast refuses to work (won't fight for you; later: won't be ridden or use abilities). */
    public boolean refusesToWork() {
        return isTame() && getAffectionTier() == AffectionTier.DISTRUSTFUL;
    }

    /** Server side only. Clamps to the allowed range and refreshes the tier buffs. */
    public void addAffection(int delta) {
        if (this.level().isClientSide() || delta == 0) return;
        this.entityData.set(AFFECTION, Mth.clamp(getAffection() + delta, AffectionRules.MIN, AffectionRules.MAX));
        applyAffectionBuffs();
    }

    /** Temporary buffs: present only while the beast is at (or above) the tier that grants them. */
    private void applyAffectionBuffs() {
        AffectionTier tier = isTame() ? getAffectionTier() : AffectionTier.NEUTRAL;
        applyBuff(Attributes.MAX_HEALTH, HEALTH_MOD, "Affection health", tier.healthBonus);
        applyBuff(Attributes.MOVEMENT_SPEED, SPEED_MOD, "Affection speed", tier.speedBonus);
        applyBuff(Attributes.ATTACK_DAMAGE, DAMAGE_MOD, "Affection damage", tier.damageBonus);
    }

    private void applyBuff(Attribute attribute, UUID id, String name, double bonus) {
        AttributeInstance instance = getAttribute(attribute);
        if (instance == null) return;
        instance.removeModifier(id);
        if (bonus > 0.0) {
            instance.addTransientModifier(new AttributeModifier(id, name, bonus, AttributeModifier.Operation.MULTIPLY_BASE));
        }
    }

    private void showAffection(Player player) {
        MutableComponent sexText = Component.translatable("sex.benignbeasts." + getSex().id());
        if (!isAdult()) {
            sexText.append(Component.translatable("growth.benignbeasts.suffix." + getGrowthStage()));
        }
        if (isPregnant()) {
            sexText.append(Component.translatable("sex.benignbeasts.pregnant_suffix"));
        }
        player.displayClientMessage(Component.translatable("message.benignbeasts.affection",
                getDisplayName(), sexText, getAffection(),
                Component.translatable("affection.benignbeasts.tier." + getAffectionTier().id())), true);
    }

    private void feed(Player player, ItemStack stack, boolean favorite) {
        if (!player.getAbilities().instabuild) {
            stack.shrink(1);
        }
        unfedTicks = 0;
        sinceInteractTicks = 0;
        heal(getMaxHealth() * (favorite ? 0.20F : 0.10F));
        addAffection(favorite ? AffectionRules.FAVORITE_FOOD : AffectionRules.OTHER_FOOD);
        this.level().broadcastEntityEvent(this, (byte) 7); // hearts
        showAffection(player);
        if (favorite) {
            tryEnterLove(player);
        }
    }

    private void pet(Player player) {
        if (this.tickCount - lastPetTick >= AffectionRules.PET_COOLDOWN_TICKS) {
            lastPetTick = this.tickCount;
            sinceInteractTicks = 0;
            int gain = AffectionRules.PET;
            // Petting soon after an accidental hit takes the hit back
            if (pendingHitPenalty > 0 && this.tickCount - lastHitTick <= AffectionRules.ACCIDENT_WINDOW_TICKS) {
                gain += pendingHitPenalty;
            }
            pendingHitPenalty = 0;
            addAffection(gain);
            this.level().broadcastEntityEvent(this, (byte) 7); // hearts
        }
        showAffection(player);
    }

    /** Hitting your own beast lowers affection (pet it quickly afterwards to undo an accident). */
    @Override
    public boolean hurt(DamageSource source, float amount) {
        boolean hurt = super.hurt(source, amount);
        if (hurt && !this.level().isClientSide() && isTame()
                && source.getEntity() instanceof LivingEntity attacker && isOwnedBy(attacker)) {
            addAffection(-AffectionRules.HIT_PENALTY);
            pendingHitPenalty = AffectionRules.HIT_PENALTY;
            lastHitTick = this.tickCount;
        }
        return hurt;
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (!this.level().isClientSide()) {
            if (getSex() == Sex.NONE) { // (hybrids will need to stay NONE once they exist)
                setSex(this.random.nextBoolean() ? Sex.MALE : Sex.FEMALE); // beasts saved before sexes existed
            }
            tickGrowth();
            if (isPregnant()) {
                tickPregnancy();
            }
            if (isTame()) {
                tickAffection();
            }
        }
    }

    private void tickAffection() {
        // Not being fed for a long time
        unfedTicks++;
        if (unfedTicks > AffectionRules.UNFED_THRESHOLD && unfedTicks % AffectionRules.UNFED_STEP == 0) {
            addAffection(-1);
        }

        // Sitting around doing nothing for a long time
        if (getCommand() == BeastCommand.SIT) {
            sitTicks++;
            if (sitTicks > AffectionRules.SIT_THRESHOLD && sitTicks % AffectionRules.SIT_STEP == 0) {
                addAffection(-1);
            }
        } else {
            sitTicks = 0;
        }

        // Out and about with the owner (exploring / building / fighting all happen while following)
        if (refusesToWork() && isVehicle()) {
            ejectPassengers(); // a beast that has lost trust won't carry you
        }
        LivingEntity owner = getOwner();
        boolean together = isVehicle() || (getCommand() == BeastCommand.FOLLOW && owner != null
                && distanceToSqr(owner) < (double) AffectionRules.TOGETHER_RADIUS * AffectionRules.TOGETHER_RADIUS);
        if (together) {
            if (++togetherTicks >= AffectionRules.TOGETHER_TICKS) {
                togetherTicks = 0;
                addAffection(1);
            }
        }

        // High-affection beasts ask for attention if left alone for a while
        sinceInteractTicks++;
        if (getAffection() >= AffectionRules.ATTENTION_MIN_AFFECTION
                && sinceInteractTicks >= AffectionRules.ATTENTION_AFTER_TICKS
                && sinceInteractTicks % 200 == 0
                && this.level() instanceof ServerLevel serverLevel) {
            serverLevel.sendParticles(ParticleTypes.NOTE, getX(), getY() + getBbHeight(), getZ(), 3, 0.5, 0.3, 0.5, 0.0);
            SoundEvent sound = getAmbientSound();
            if (sound != null) playSound(sound, 1.0F, 1.3F);
        }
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

        if (isOwnedBy(player) && hand == InteractionHand.MAIN_HAND) {
            // Saddle: right-click with a saddle to equip it; right-click with a saddle again to take it off
            if (!stack.isEmpty() && stack.is(Items.SADDLE)) {
                if (!clientSide) toggleSaddle(player, stack);
                return InteractionResult.sidedSuccess(clientSide);
            }
            // Favorite food: big affection gain
            if (!stack.isEmpty() && stack.getItem() == species().favoriteFood()) {
                if (!clientSide) feed(player, stack, true);
                return InteractionResult.sidedSuccess(clientSide);
            }
            // Any other tame item (raw meat etc.): small gain, resets hunger
            if (!stack.isEmpty() && species().tameItem().test(stack)) {
                if (!clientSide) feed(player, stack, false);
                return InteractionResult.sidedSuccess(clientSide);
            }
            // Empty hand: crouch + click = cycle FOLLOW -> WANDER -> SIT.
            // Normal click = mount if saddled, otherwise pet (affection).
            if (stack.isEmpty()) {
                if (!clientSide) {
                    if (player.isShiftKeyDown()) cycleCommand(player);
                    else if (isSaddled()) tryMount(player);
                    else pet(player);
                }
                return InteractionResult.sidedSuccess(clientSide);
            }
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
            this.entityData.set(AFFECTION, AffectionRules.START);
            applyAffectionBuffs();
            unfedTicks = 0;
            sinceInteractTicks = 0;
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
        this.goalSelector.addGoal(2, new BeastBreedGoal(this, 1.0D));
        this.goalSelector.addGoal(3, new BeastFollowOwnerGoal(this, 1.1D, 12.0F, 5.0F));
        this.targetSelector.addGoal(1, new BeastOwnerHurtByTargetGoal(this));
        this.targetSelector.addGoal(2, new BeastOwnerHurtTargetGoal(this));
    }

    // ------------------------------------------------------------------- growth

    public int getGrowthStage() {
        return this.entityData.get(GROWTH_STAGE);
    }

    public boolean isAdult() {
        return getGrowthStage() >= GrowthRules.ADULT_STAGE;
    }

    /** Size factor for the current stage (1.0 = full size). Used by the renderer and the hitbox. */
    public float getGrowthScale() {
        return GrowthRules.scaleFor(getGrowthStage());
    }

    /** The hitbox grows with the beast. */
    @Override
    public EntityDimensions getDimensions(Pose pose) {
        return super.getDimensions(pose).scale(getGrowthScale());
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (GROWTH_STAGE.equals(key)) {
            refreshDimensions();
        }
    }

    private void setGrowthTicks(int ticks) {
        growthTicks = Mth.clamp(ticks, 0, GrowthRules.ADULT_TICKS);
        this.entityData.set(GROWTH_STAGE, GrowthRules.stageFor(growthTicks));
        refreshDimensions();
        applyStatMods();
    }

    private void tickGrowth() {
        if (growthTicks >= GrowthRules.ADULT_TICKS) return;
        growthTicks++;
        int stage = GrowthRules.stageFor(growthTicks);
        if (stage != getGrowthStage()) {
            this.entityData.set(GROWTH_STAGE, stage);
            refreshDimensions();
            applyStatMods();
            this.level().broadcastEntityEvent(this, (byte) 7); // hearts: it just grew
            this.playSound(SoundEvents.PLAYER_LEVELUP, 0.4F, 1.4F);
        }
    }

    /**
     * Called when an egg hatches: start as a Hatchling. If the egg has an owner (it was laid by a tamed mother), the
     * hatchling is already tamed to that owner with MAXIMUM trust (affection), following them.
     */
    public void hatchAsBaby(@Nullable UUID ownerUuid) {
        setGrowthTicks(0);
        if (ownerUuid != null) {
            setTame(true);
            setOwnerUUID(ownerUuid);
            this.entityData.set(AFFECTION, AffectionRules.MAX);
            applyAffectionBuffs();
            unfedTicks = 0;
            sinceInteractTicks = 0;
            setCommand(BeastCommand.FOLLOW);
        }
        setHealth(getMaxHealth());
    }

    /** Like applyBuff but also allows negative amounts. */
    private void applyModifier(Attribute attribute, UUID id, String name, double amount) {
        AttributeInstance instance = getAttribute(attribute);
        if (instance == null) return;
        instance.removeModifier(id);
        if (amount != 0.0) {
            instance.addTransientModifier(new AttributeModifier(id, name, amount, AttributeModifier.Operation.MULTIPLY_BASE));
        }
    }

    // ---------------------------------------------------------------- breeding

    public Sex getSex() {
        return Sex.byOrdinal(this.entityData.get(SEX));
    }

    public void setSex(Sex sex) {
        this.entityData.set(SEX, sex.ordinal());
    }

    public boolean isPregnant() {
        return this.entityData.get(PREGNANT);
    }

    public Genes getGenes() {
        return genes;
    }

    public void setGenes(Genes genes) {
        this.genes = genes;
        applyStatMods();
    }

    /** Rarity of this beast's coat, read from the coat id ("rare/lagoon" -> RARE). Test coats count as Common. */
    public EggRarity getCoatRarity() {
        String coat = getCoat();
        int slash = coat.indexOf('/');
        if (slash > 0) {
            String prefix = coat.substring(0, slash);
            for (EggRarity r : EggRarity.values()) {
                if (r.getSerializedName().equals(prefix)) return r;
            }
        }
        return EggRarity.COMMON;
    }

    /** Final stats = base x coat-rarity multiplier x genes. Done with attribute modifiers on top of the base. */
    private void applyStatMods() {
        // growing beasts are weaker: health and bite scale with size (negative modifiers, so applied directly)
        double growth = GrowthRules.scaleFor(getGrowthStage()) - 1.0;
        applyModifier(Attributes.MAX_HEALTH, GROWTH_HEALTH_MOD, "Growth health", growth);
        applyModifier(Attributes.ATTACK_DAMAGE, GROWTH_DAMAGE_MOD, "Growth damage", growth);

        double rarity = BreedingRules.statMultiplier(getCoatRarity());
        applyBuff(Attributes.MAX_HEALTH, GENE_HEALTH_MOD, "Genes health", rarity * genes.health() - 1.0);
        applyBuff(Attributes.MOVEMENT_SPEED, GENE_SPEED_MOD, "Genes speed", rarity * genes.speed() - 1.0);
        applyBuff(Attributes.ATTACK_DAMAGE, GENE_DAMAGE_MOD, "Genes damage", rarity * genes.damage() - 1.0);
    }

    /** Feeding the favorite food to a trusting, grown-up, not-pregnant beast puts it in love. */
    private void tryEnterLove(Player player) {
        if (getSex() == Sex.NONE || !isAdult() || getAge() != 0 || isInLove() || isPregnant() || refusesToWork()) return;
        if (getAffection() < BreedingRules.MIN_AFFECTION) {
            player.displayClientMessage(Component.translatable("message.benignbeasts.breed.too_low", getDisplayName()), true);
            return;
        }
        setInLove(player);
        player.displayClientMessage(Component.translatable("message.benignbeasts.breed.in_love", getDisplayName()), true);
    }

    /** Same species, one male and one female, both in love, both tamed by the same owner, neither pregnant. */
    @Override
    public boolean canMate(Animal other) {
        if (other == this || !(other instanceof BeastEntity mate) || mate.getType() != getType()) return false;
        if (!isTame() || !mate.isTame() || getOwnerUUID() == null || !getOwnerUUID().equals(mate.getOwnerUUID())) return false;
        if (!isAdult() || !mate.isAdult()) return false;
        if (!isInLove() || !mate.isInLove() || isPregnant() || mate.isPregnant()) return false;
        return getSex() != Sex.NONE && mate.getSex() != Sex.NONE && getSex() != mate.getSex();
    }

    /** Called by BeastBreedGoal when the pair meet. The female becomes pregnant; both go on cooldown. */
    public void startBreeding(ServerLevel level, BeastEntity mate) {
        BeastEntity female = getSex() == Sex.FEMALE ? this : mate;
        BeastEntity male = female == this ? mate : this;

        female.pregnantTicks = BreedingRules.PREGNANCY_TICKS;
        female.clutchSize = 1 + this.random.nextInt(BreedingRules.MAX_CLUTCH);
        female.mateRarity = male.getCoatRarity();
        female.mateGenes = male.getGenes();
        female.entityData.set(PREGNANT, true);

        resetLove();
        mate.resetLove();
        setAge(BreedingRules.COOLDOWN_TICKS);
        mate.setAge(BreedingRules.COOLDOWN_TICKS);
        level.broadcastEntityEvent(this, (byte) 18); // love hearts
        level.broadcastEntityEvent(mate, (byte) 18);

        if (female.getOwner() instanceof Player owner) {
            owner.displayClientMessage(Component.translatable("message.benignbeasts.pregnant", female.getDisplayName()), true);
        }
    }

    private void tickPregnancy() {
        if (--pregnantTicks <= 0 && this.level() instanceof ServerLevel serverLevel) {
            layEggs(serverLevel);
        }
    }

    private void layEggs(ServerLevel level) {
        EggRarity selfRarity = getCoatRarity();
        Set<BlockPos> used = new HashSet<>();
        int laid = 0;

        for (int i = 0; i < Math.max(1, clutchSize); i++) {
            EggRarity rarity = BreedingRules.rollEggRarity(selfRarity, mateRarity, this.random);
            Genes childGenes = Genes.child(genes, mateGenes, this.random);
            BlockPos spot = findEggSpot(level, used);
            if (spot != null) {
                used.add(spot);
                level.setBlock(spot, ModBlocks.BEAST_EGG.get().defaultBlockState().setValue(BeastEggBlock.RARITY, rarity), 3);
                if (level.getBlockEntity(spot) instanceof BeastEggBlockEntity egg) {
                    egg.setSpeciesId(species().id());
                    egg.setGenes(childGenes);
                    egg.setOwner(getOwnerUUID());
                }
            } else {
                spawnAtLocation(BeastEggItem.makeStack(species().id(), rarity, childGenes, getOwnerUUID())); // nowhere to place it
            }
            laid++;
        }

        pregnantTicks = 0;
        clutchSize = 0;
        this.entityData.set(PREGNANT, false);
        level.playSound(null, blockPosition(), SoundEvents.TURTLE_LAY_EGG, net.minecraft.sounds.SoundSource.NEUTRAL, 1.0F, 0.8F);
        if (getOwner() instanceof Player owner) {
            owner.displayClientMessage(Component.translatable("message.benignbeasts.laid_eggs", getDisplayName(), laid), true);
        }
    }

    /** A free spot with something solid under it, a little way out from the body (far enough for a big beast). */
    private BlockPos findEggSpot(ServerLevel level, Set<BlockPos> used) {
        BlockPos base = blockPosition();
        int min = (int) Math.ceil(getBbWidth() / 2.0F) + 1;
        List<BlockPos> candidates = new ArrayList<>();
        for (int dx = -(min + 3); dx <= min + 3; dx++) {
            for (int dz = -(min + 3); dz <= min + 3; dz++) {
                if (Math.max(Math.abs(dx), Math.abs(dz)) < min) continue;
                for (int dy = 1; dy >= -2; dy--) {
                    BlockPos pos = base.offset(dx, dy, dz);
                    if (used.contains(pos)) continue;
                    if (level.getBlockState(pos).canBeReplaced() && level.getFluidState(pos).isEmpty()
                            && Block.canSupportCenter(level, pos.below(), Direction.UP)) {
                        candidates.add(pos);
                        break;
                    }
                }
            }
        }
        return candidates.isEmpty() ? null : candidates.get(this.random.nextInt(candidates.size()));
    }

    // ------------------------------------------------------------------ riding

    public boolean isSaddled() {
        return this.entityData.get(SADDLED);
    }

    private void toggleSaddle(Player player, ItemStack stack) {
        if (!species().rideable()) {
            player.displayClientMessage(Component.translatable("message.benignbeasts.not_rideable", getDisplayName()), true);
            return;
        }
        if (isVehicle()) return; // not while someone is on it
        if (!isAdult()) {
            player.displayClientMessage(Component.translatable("message.benignbeasts.too_young", getDisplayName()), true);
            return;
        }
        if (isSaddled()) {
            this.entityData.set(SADDLED, false);
            spawnAtLocation(Items.SADDLE);
            player.displayClientMessage(Component.translatable("message.benignbeasts.unsaddled", getDisplayName()), true);
        } else {
            this.entityData.set(SADDLED, true);
            if (!player.getAbilities().instabuild) {
                stack.shrink(1);
            }
            player.displayClientMessage(Component.translatable("message.benignbeasts.saddled", getDisplayName()), true);
        }
        this.playSound(SoundEvents.HORSE_SADDLE, 0.5F, 1.0F);
    }

    private void tryMount(Player player) {
        if (!isAdult()) {
            player.displayClientMessage(Component.translatable("message.benignbeasts.too_young", getDisplayName()), true);
            return;
        }
        if (refusesToWork()) {
            player.displayClientMessage(Component.translatable("message.benignbeasts.refuses_ride", getDisplayName()), true);
            this.level().broadcastEntityEvent(this, (byte) 6); // smoke
            return;
        }
        if (!isVehicle()) {
            sinceInteractTicks = 0;
            player.startRiding(this);
        }
    }

    /** Only the owner steers, and only when saddled. */
    @Nullable
    @Override
    public LivingEntity getControllingPassenger() {
        Entity passenger = getFirstPassenger();
        if (passenger instanceof Player player && isSaddled() && isOwnedBy(player)) {
            return player;
        }
        return null;
    }

    /** Seat on the back, placed per species (height and distance forward of the model origin). */
    @Override
    protected void positionRider(Entity passenger, Entity.MoveFunction callback) {
        if (!hasPassenger(passenger)) return;
        double scale = species().modelScale();
        double yaw = Math.toRadians(this.yBodyRot);
        double forward = species().riderForward() * scale;
        callback.accept(passenger,
                getX() - Math.sin(yaw) * forward,
                getY() + species().riderHeight() * scale,
                getZ() + Math.cos(yaw) * forward);
    }

    /** While ridden the rider steers (look direction = facing, WASD = move). */
    @Override
    public void travel(Vec3 travelVector) {
        LivingEntity rider = getControllingPassenger();
        if (rider != null && isAlive()) {
            setYRot(rider.getYRot());
            this.yRotO = getYRot();
            setXRot(rider.getXRot() * 0.5F);
            setRot(getYRot(), getXRot());
            this.yBodyRot = getYRot();
            this.yHeadRot = this.yBodyRot;

            float strafe = rider.xxa * 0.5F;
            float forward = rider.zza;
            if (forward <= 0.0F) {
                forward *= 0.25F;
            }
            if (isControlledByLocalInstance()) {
                setSpeed((float) getAttributeValue(Attributes.MOVEMENT_SPEED));
                super.travel(new Vec3(strafe, travelVector.y, forward));
            } else {
                setDeltaMovement(Vec3.ZERO);
            }
        } else {
            super.travel(travelVector);
        }
    }

    /**
     * Pauses the beast's own AI (wander/follow/fight) while someone is steering it. Marking it "immobile" makes
     * the game skip the AI step; riding still works because travel() reads the rider's input directly.
     */
    @Override
    protected boolean isImmobile() {
        return getControllingPassenger() != null || super.isImmobile();
    }

    @Override
    public void die(DamageSource source) {
        if (!this.level().isClientSide() && isSaddled()) {
            spawnAtLocation(Items.SADDLE);
        }
        super.die(source);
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
