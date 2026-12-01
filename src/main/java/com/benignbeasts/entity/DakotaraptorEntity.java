package com.benignbeasts.entity;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;

public class DakotaraptorEntity extends SmallCarnivoreEntity {
    public DakotaraptorEntity(EntityType<? extends DakotaraptorEntity> type, Level level) {
        super(type, level);
    }

    @Override
    public BeastSpecies species() {
        return BeastSpecies.DAKOTARAPTOR;
    }
}
