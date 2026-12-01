package com.benignbeasts.client;

import com.benignbeasts.entity.BeastEntity;
import com.benignbeasts.entity.BeastSpecies;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

public class BeastRenderer<T extends BeastEntity> extends GeoEntityRenderer<T> {
    public BeastRenderer(EntityRendererProvider.Context context, BeastSpecies species) {
        super(context, new BeastModel<>());
        withScale(species.modelScale());
        this.shadowRadius = species.width() * 0.6F;
    }
}
