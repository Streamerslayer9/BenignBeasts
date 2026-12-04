package com.benignbeasts.registry;

import com.benignbeasts.BenignBeasts;
import com.benignbeasts.entity.BeastEntity;
import com.benignbeasts.entity.BeastSpecies;
import com.benignbeasts.entity.DakotaraptorEntity;
import com.benignbeasts.entity.TrexEntity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public class ModEntities {
    public static final DeferredRegister<EntityType<?>> ENTITY_TYPES =
            DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, BenignBeasts.MODID);

    public static final RegistryObject<EntityType<TrexEntity>> TREX = ENTITY_TYPES.register("trex",
            () -> EntityType.Builder.of(TrexEntity::new, MobCategory.CREATURE)
                    .sized(BeastSpecies.TREX.width(), BeastSpecies.TREX.height())
                    .clientTrackingRange(12)
                    .build("trex"));

    public static final RegistryObject<EntityType<DakotaraptorEntity>> DAKOTARAPTOR = ENTITY_TYPES.register("dakotaraptor",
            () -> EntityType.Builder.of(DakotaraptorEntity::new, MobCategory.CREATURE)
                    .sized(BeastSpecies.DAKOTARAPTOR.width(), BeastSpecies.DAKOTARAPTOR.height())
                    .clientTrackingRange(10)
                    .build("dakotaraptor"));

    /** Entity type for a species id (used when an egg hatches). */
    public static EntityType<? extends BeastEntity> typeFor(String speciesId) {
        return "dakotaraptor".equals(speciesId) ? DAKOTARAPTOR.get() : TREX.get();
    }
}
