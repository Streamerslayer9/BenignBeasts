package com.benignbeasts.entity;

import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;

/**
 * How each personality is tamed, straight from the client's notes.
 *
 * Two kinds of rule:
 *  - "requirement" personalities (Confident, Shy, Arrogant, Loner): if the player isn't doing the right
 *    thing, the beast refuses and the item is NOT used up. If they are, there is a chance to tame.
 *  - "more likely" personalities (Protective, Playful): no hard requirement, the chance just goes up.
 *
 * Every number here is a PLACEHOLDER to tune once the client gives real odds.
 * Approximations: "walking speed" = not sprinting, "crouched/head lowered" = holding sneak,
 * "running and jumping" = sprinting and/or in the air at the moment of the attempt.
 */
public final class TamingRules {
    private TamingRules() {}

    public static final double EASY_CHANCE = 0.60;
    public static final double NORMAL_CHANCE = 0.35;
    public static final double WEAK_BASE = 0.10;
    public static final double LONER_RADIUS = 24.0;

    public record Result(boolean conditionsMet, double chance) {}

    public static Result evaluate(BeastEntity beast, Player player) {
        switch (beast.getPersonality()) {
            case CONFIDENT:
                return new Result(!player.isSprinting(), EASY_CHANCE);
            case SHY:
                return new Result(player.isShiftKeyDown() && !player.isSprinting(), NORMAL_CHANCE);
            case ARROGANT:
                return new Result(player.isShiftKeyDown() && wearingFullArmor(player), NORMAL_CHANCE);
            case LONER:
                return new Result(isAlone(beast, player), NORMAL_CHANCE);
            case PROTECTIVE: {
                double armorBonus = 0.30 * (1.0 - Math.min(player.getArmorValue(), 20) / 20.0);
                double healthBonus = (player.getHealth() / player.getMaxHealth()) < 0.5 ? 0.25 : 0.0;
                return new Result(true, Mth.clamp(WEAK_BASE + armorBonus + healthBonus, 0.0, 0.75));
            }
            case PLAYFUL: {
                double chance = WEAK_BASE
                        + (player.isSprinting() ? 0.25 : 0.0)
                        + (!player.onGround() ? 0.25 : 0.0);
                return new Result(true, Math.min(0.60, chance));
            }
            default:
                return new Result(true, NORMAL_CHANCE);
        }
    }

    private static boolean wearingFullArmor(Player player) {
        for (ItemStack piece : player.getInventory().armor) {
            if (piece.isEmpty()) return false;
        }
        return true;
    }

    /** Alone = no other tamed beast of yours and no other player within LONER_RADIUS. */
    private static boolean isAlone(BeastEntity beast, Player player) {
        Level level = beast.level();
        AABB area = beast.getBoundingBox().inflate(LONER_RADIUS);
        boolean otherBeast = !level.getEntitiesOfClass(BeastEntity.class, area,
                b -> b != beast && b.isTame() && b.isOwnedBy(player)).isEmpty();
        boolean otherPlayer = !level.getEntitiesOfClass(Player.class, area,
                p -> p != player && !p.isSpectator()).isEmpty();
        return !otherBeast && !otherPlayer;
    }
}
