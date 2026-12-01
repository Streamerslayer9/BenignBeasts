package com.benignbeasts.entity;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

/**
 * AI TYPE 1 - large carnivore (Trex, Tarbosaurus, Yutyrannus).
 * Species only supply stats/biomes/coats; the behaviour lives here and is shared.
 *
 * Wild behaviour for now: wanders, and fights back if hurt. Whether wild carnivores should be
 * hostile on sight is still an open question for the client.
 */
public abstract class LargeCarnivoreEntity extends BeastEntity {
    protected LargeCarnivoreEntity(EntityType<? extends LargeCarnivoreEntity> type, Level level) {
        super(type, level);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        registerTameGoals(); // Sit (1) and Follow (3), plus owner-defense targeting
        this.goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.2D, true));
        this.goalSelector.addGoal(4, new WaterAvoidingRandomStrollGoal(this, 0.8D));
        this.goalSelector.addGoal(5, new LookAtPlayerGoal(this, Player.class, 12.0F));
        this.goalSelector.addGoal(6, new RandomLookAroundGoal(this));

        this.targetSelector.addGoal(3, new HurtByTargetGoal(this));
    }
}
