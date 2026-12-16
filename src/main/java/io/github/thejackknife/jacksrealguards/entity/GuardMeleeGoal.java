package io.github.thejackknife.jacksrealguards.entity;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;

/** Sword fighting (or fists): used whenever the guard isn't holding a crossbow. */
public class GuardMeleeGoal extends MeleeAttackGoal {
    private final GuardEntity guard;

    public GuardMeleeGoal(GuardEntity guard, double speed) {
        super(guard, speed, true);
        this.guard = guard;
    }

    @Override
    public boolean canUse() {
        return !this.guard.isHoldingCrossbow() && !this.guard.isEating() && super.canUse();
    }

    /** Lower the shield for the swing; the shield goal raises it again afterwards. */
    @Override
    protected void checkAndPerformAttack(LivingEntity target) {
        if (this.guard.isBlocking() && this.canPerformAttack(target)) this.guard.stopUsingItem();
        super.checkAndPerformAttack(target);
    }

    @Override
    public boolean canContinueToUse() {
        return !this.guard.isHoldingCrossbow() && super.canContinueToUse();
    }
}
