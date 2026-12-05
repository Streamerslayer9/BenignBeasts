package com.benignbeasts.client;

import com.benignbeasts.entity.BeastEntity;
import com.benignbeasts.entity.BeastSpecies;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

public class BeastRenderer<T extends BeastEntity> extends GeoEntityRenderer<T> {
    private final BeastSpecies species;

    public BeastRenderer(EntityRendererProvider.Context context, BeastSpecies species) {
        super(context, new BeastModel<>());
        this.species = species;
        withScale(species.modelScale());
        this.shadowRadius = species.width() * 0.6F;
    }

    /** Hatchlings and young beasts are drawn smaller; they reach the species' full size as adults. */
    @Override
    public void render(T entity, float entityYaw, float partialTick, PoseStack poseStack,
                       MultiBufferSource bufferSource, int packedLight) {
        float growth = entity.getGrowthScale();
        withScale(species.modelScale() * growth);
        this.shadowRadius = species.width() * 0.6F * growth;
        super.render(entity, entityYaw, partialTick, poseStack, bufferSource, packedLight);
    }
}
