package com.benignbeasts;

import com.benignbeasts.entity.AffectionRules;
import com.benignbeasts.entity.BeastCommand;
import com.benignbeasts.entity.BeastEntity;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.player.PlayerWakeUpEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Game events that raise affection (Forge bus). */
@Mod.EventBusSubscriber(modid = BenignBeasts.MODID)
public class AffectionEvents {

    /** Sleeping next to them: owner sleeps through the night with the beast nearby. */
    @SubscribeEvent
    public static void onWake(PlayerWakeUpEvent event) {
        Player player = event.getEntity();
        if (player.level().isClientSide() || !event.updateLevel()) return;
        for (BeastEntity beast : player.level().getEntitiesOfClass(BeastEntity.class,
                player.getBoundingBox().inflate(AffectionRules.SLEEP_RADIUS),
                b -> b.isTame() && b.isOwnedBy(player))) {
            beast.addAffection(AffectionRules.SLEEP);
        }
    }

    /** Using them while fighting: a tamed beast gets a kill, or its owner gets one while it follows nearby. */
    @SubscribeEvent
    public static void onDeath(LivingDeathEvent event) {
        if (event.getEntity().level().isClientSide() || event.getEntity() instanceof BeastEntity) return;
        Entity killer = event.getSource().getEntity();
        if (killer instanceof BeastEntity beast) {
            if (beast.isTame()) beast.addAffection(AffectionRules.KILL);
        } else if (killer instanceof Player player) {
            for (BeastEntity beast : player.level().getEntitiesOfClass(BeastEntity.class,
                    player.getBoundingBox().inflate(AffectionRules.KILL_RADIUS),
                    b -> b.isTame() && b.isOwnedBy(player) && b.getCommand() == BeastCommand.FOLLOW)) {
                beast.addAffection(AffectionRules.KILL);
            }
        }
    }
}
