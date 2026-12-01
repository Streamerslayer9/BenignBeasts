package com.benignbeasts.entity;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;

public class TrexEntity extends LargeCarnivoreEntity {
    public TrexEntity(EntityType<? extends TrexEntity> type, Level level) {
        super(type, level);
    }

    @Override
    public BeastSpecies species() {
        return BeastSpecies.TREX;
    }
}
