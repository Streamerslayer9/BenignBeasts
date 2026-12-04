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

    /**
     * Head follows where the beast is looking (bone must be called "head" or "Head").
     *
     * A bone that the current animation doesn't animate keeps whatever value we wrote last frame, so simply
     * adding the look offset every frame piles up and the head spins. To avoid that we remember the value the
     * bone had before our offset (the "base") and always set base + offset. If the bone no longer holds our
     * last written value, an animation (or the model's resting pose) has set a fresh base, so we take that.
     */
    @Override
    public void setCustomAnimations(T animatable, long instanceId, AnimationState<T> animationState) {
        super.setCustomAnimations(animatable, instanceId, animationState);

        CoreGeoBone head = getAnimationProcessor().getBone("head");
        if (head == null) head = getAnimationProcessor().getBone("Head"); // the raptor model capitalises it
        if (head == null) return;

        EntityModelData data = animationState.getData(DataTickets.ENTITY_MODEL_DATA);
        float pitch = Mth.clamp(data.headPitch(), -30.0F, 30.0F) * Mth.DEG_TO_RAD;
        float yaw = Mth.clamp(Mth.wrapDegrees(data.netHeadYaw()), -45.0F, 45.0F) * Mth.DEG_TO_RAD;

        BeastEntity.HeadLookState state = animatable.headLook;

        float currentX = head.getRotX();
        float currentY = head.getRotY();
        if (currentX != state.lastX) state.baseX = currentX; // not ours: animation/rest pose set a new base
        if (currentY != state.lastY) state.baseY = currentY;

        state.lastX = state.baseX + pitch;
        state.lastY = state.baseY + yaw;
        head.setRotX(state.lastX);
        head.setRotY(state.lastY);
    }
}
