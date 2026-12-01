package com.benignbeasts.client;

import com.benignbeasts.BenignBeasts;
import com.benignbeasts.block.BeastEggBlock;
import com.benignbeasts.block.BeastEggBlockEntity;
import com.benignbeasts.block.EggRarity;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.model.GeoModel;

public class BeastEggModel extends GeoModel<BeastEggBlockEntity> {
    @Override
    public ResourceLocation getModelResource(BeastEggBlockEntity egg) {
        return new ResourceLocation(BenignBeasts.MODID, "geo/beast_egg.geo.json");
    }

    @Override
    public ResourceLocation getTextureResource(BeastEggBlockEntity egg) {
        EggRarity rarity = egg.getBlockState().hasProperty(BeastEggBlock.RARITY)
                ? egg.getBlockState().getValue(BeastEggBlock.RARITY) : EggRarity.COMMON;
        return new ResourceLocation(BenignBeasts.MODID, "textures/block/egg/" + rarity.getSerializedName() + ".png");
    }

    @Override
    public ResourceLocation getAnimationResource(BeastEggBlockEntity egg) {
        return new ResourceLocation(BenignBeasts.MODID, "animations/beast_egg.animation.json");
    }
}
