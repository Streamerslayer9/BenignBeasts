package com.benignbeasts.client;

import com.benignbeasts.BenignBeasts;
import com.benignbeasts.entity.BeastEntity;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import software.bernie.geckolib.constant.DataTickets;
import software.bernie.geckolib.core.animatable.model.CoreGeoBone;
import software.bernie.geckolib.core.animation.AnimationState;
import software.bernie.geckolib.model.GeoModel;
import software.bernie.geckolib.model.data.EntityModelData;

/**
 * One model class for every species. File locations are derived from the species id:
 *   assets/benignbeasts/geo/<id>.geo.json
 *   assets/benignbeasts/animations/<id>.animation.json
 *   assets/benignbeasts/textures/entity/<id>/<coat>.png
 */
public class BeastModel<T extends BeastEntity> extends GeoModel<T> {

    @Override
    public ResourceLocation getModelResource(T animatable) {
        return new ResourceLocation(BenignBeasts.MODID, "geo/" + animatable.species().id() + ".geo.json");
    }

    @Override
    public ResourceLocation getTextureResource(T animatable) {
        return new ResourceLocation(BenignBeasts.MODID,
                "textures/entity/" + animatable.species().id() + "/" + animatable.getCoatOrDefault() + ".png");
    }

    @Override
    public ResourceLocation getAnimationResource(T animatable) {
        return new ResourceLocation(BenignBeasts.MODID, "animations/" + animatable.species().id() + ".animation.json");
    }

    /** Placeholder animation files can mention bones the model lacks; don't crash on that. */
    public boolean crashIfBoneMissing() {
        return false;
    }

    /** Head follows where the beast is looking (bone must be called "head"). */
    @Override
    public void setCustomAnimations(T animatable, long instanceId, AnimationState<T> animationState) {
        super.setCustomAnimations(animatable, instanceId, animationState);

        CoreGeoBone head = getAnimationProcessor().getBone("head");
        if (head == null) head = getAnimationProcessor().getBone("Head"); // the raptor model capitalises it
        if (head != null) {
            EntityModelData data = animationState.getData(DataTickets.ENTITY_MODEL_DATA);
            // Clamp so the head can never swing around wildly (e.g. right after the body turns fast).
            float pitch = Mth.clamp(data.headPitch(), -30.0F, 30.0F);
            float yaw = Mth.clamp(Mth.wrapDegrees(data.netHeadYaw()), -45.0F, 45.0F);
            head.setRotX(head.getRotX() + pitch * Mth.DEG_TO_RAD);
            head.setRotY(head.getRotY() + yaw * Mth.DEG_TO_RAD);
        }
    }
}
