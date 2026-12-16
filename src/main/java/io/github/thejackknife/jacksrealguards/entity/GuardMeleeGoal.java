package io.github.thejackknife.jacksrealguards.entity;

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
        return !this.guard.isHoldingCrossbow() && super.canUse();
    }

    @Override
    public boolean canContinueToUse() {
        return !this.guard.isHoldingCrossbow() && super.canContinueToUse();
    }
}
