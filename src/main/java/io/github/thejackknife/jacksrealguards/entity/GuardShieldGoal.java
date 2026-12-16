package io.github.thejackknife.jacksrealguards.entity;

import net.minecraft.core.component.DataComponents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.goal.Goal;

/**
 * A sword guard with a shield in its off-hand raises it while an enemy is close or shooting at it.
 * The melee goal lowers it for each swing; it comes back up straight after.
 */
public class GuardShieldGoal extends Goal {
    private static final double CLOSE = 5.0;
    private final GuardEntity guard;

    public GuardShieldGoal(GuardEntity guard) {
        this.guard = guard;
    }

    private boolean hasShield() {
        return this.guard.getOffhandItem().has(DataComponents.BLOCKS_ATTACKS) && !this.guard.isHoldingCrossbow();
    }

    private boolean threatened() {
        LivingEntity target = this.guard.getTarget();
        if (target == null || !target.isAlive()) return false;
        boolean shootsAtGuard = target.isUsingItem() && target instanceof Mob mob && mob.getTarget() == this.guard;
        return shootsAtGuard || this.guard.distanceTo(target) <= CLOSE;
    }

    @Override
    public boolean canUse() {
        return !this.guard.isUsingItem() && !this.guard.isEating() && this.hasShield() && this.threatened();
    }

    @Override
    public boolean canContinueToUse() {
        return this.hasShield() && this.threatened() && this.guard.isUsingItem() && this.guard.getUsedItemHand() == InteractionHand.OFF_HAND;
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    @Override
    public void start() {
        this.guard.startUsingItem(InteractionHand.OFF_HAND);
    }

    @Override
    public void tick() {
        if (!this.guard.isUsingItem() && !this.guard.isEating() && this.hasShield()) this.guard.startUsingItem(InteractionHand.OFF_HAND);
    }

    @Override
    public void stop() {
        if (this.guard.isUsingItem() && this.guard.getUsedItemHand() == InteractionHand.OFF_HAND) this.guard.stopUsingItem();
    }
}
