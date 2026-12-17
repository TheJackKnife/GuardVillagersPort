package io.github.thejackknife.jacksrealguards.entity;

import io.github.thejackknife.jacksrealguards.JacksRealGuardsConfig;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.animal.golem.IronGolem;
import net.minecraft.world.entity.npc.villager.AbstractVillager;
import net.minecraft.world.entity.player.Player;

/** Who counts as a friend of the village, and how guards and golems are called in to help. */
public final class GuardHelp {
    /** Set while helpers are being sent, so a guard that joins in doesn't start a new call itself. */
    private static boolean calling;

    private GuardHelp() {
    }

    /** With targetHeightLimit on, a target more than 8 blocks above or below is out of reach. */
    public static boolean withinHeight(Entity guard, Entity target) {
        return !JacksRealGuardsConfig.targetHeightLimit || Math.abs(target.getY() - guard.getY()) <= 8.0;
    }

    /** Villagers, guards and iron golems. Guards never fight these and never hurt them. */
    public static boolean isVillageFriend(Entity entity) {
        return entity instanceof AbstractVillager || entity instanceof GuardEntity || entity instanceof IronGolem;
    }

    /** True for an enemy a guard or golem may be sent after. Creative and spectator players are left alone. */
    public static boolean canBeCalledOn(LivingEntity enemy) {
        if (enemy == null || !enemy.isAlive() || isVillageFriend(enemy)) return false;
        return !(enemy instanceof Player player) || !(player.isCreative() || player.isSpectator());
    }

    /**
     * Sends every guard and iron golem near {@code around} that isn't busy fighting after {@code enemy}.
     */
    public static void callHelp(Entity around, LivingEntity enemy) {
        if (calling || !canBeCalledOn(enemy) || around.level().isClientSide()) return;
        double range = JacksRealGuardsConfig.helpRange;
        calling = true;
        try {
            for (Mob helper : around.level().getEntitiesOfClass(Mob.class, around.getBoundingBox().inflate(range, 8.0, range))) {
                if (helper != enemy && helper.getTarget() == null && canHelp(helper, enemy)) {
                    helper.setTarget(enemy);
                }
            }
        } finally {
            calling = false;
        }
    }

    private static boolean canHelp(Mob helper, LivingEntity enemy) {
        if (helper instanceof GuardEntity) return withinHeight(helper, enemy);
        // Golems a player built never turn on players, the same as in vanilla.
        return helper instanceof IronGolem golem && !(golem.isPlayerCreated() && enemy instanceof Player);
    }
}
