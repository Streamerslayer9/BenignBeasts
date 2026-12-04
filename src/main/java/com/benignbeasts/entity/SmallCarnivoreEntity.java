package com.benignbeasts.entity;

import com.benignbeasts.entity.ai.PackFollowGoal;
import com.benignbeasts.entity.ai.PackSpacingGoal;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.animal.Chicken;
import net.minecraft.world.entity.animal.Rabbit;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

/**
 * AI TYPE 3 - small carnivore (Dakotaraptor, Velociraptor, Smilodon).
 * Shared behaviour: fast melee chaser, higher jump, optional pack cohesion, hunts small prey in the wild.
 *
 * Placeholder choices: wild ones hunt chickens and rabbits; when one of a pack is hurt, the pack joins in.
 * Per-species quirks (Smilodon's burst-then-rest sprint, etc.) come later as small tweaks.
 */
public abstract class SmallCarnivoreEntity extends BeastEntity {
    protected SmallCarnivoreEntity(EntityType<? extends SmallCarnivoreEntity> type, Level level) {
        super(type, level);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        registerTameGoals(); // Sit (1) and Follow (3), plus owner-defense targeting
        this.goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.3D, true));
        if (species().packAnimal()) {
            this.goalSelector.addGoal(3, new PackSpacingGoal(this, 1.0D));
            this.goalSelector.addGoal(4, new PackFollowGoal(this, 1.0D));
        }
        this.goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 1.0D));
        this.goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 10.0F));
        this.goalSelector.addGoal(7, new RandomLookAroundGoal(this));

        this.targetSelector.addGoal(3, new HurtByTargetGoal(this).setAlertOthers());
        this.targetSelector.addGoal(4, new NearestAttackableTargetGoal<>(this, Animal.class, 10, true, false,
                e -> e instanceof Chicken || e instanceof Rabbit) {
            @Override
            public boolean canUse() {
                return !SmallCarnivoreEntity.this.isTame() && super.canUse();
            }
        });
    }

    /** "Higher jump": scales vanilla jump power by the species' jumpBoost. */
    protected float getJumpPower() {
        return super.getJumpPower() * species().jumpBoost();
    }
}
