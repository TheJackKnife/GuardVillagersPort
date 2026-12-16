package io.github.thejackknife.jacksrealguards.entity;

import net.minecraft.core.component.DataComponents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.ai.goal.Goal;

import java.util.EnumSet;

/**
 * A hurt guard eats the food in its off-hand. It eats when below half health, or whenever it is
 * missing more than two hearts and has nothing to fight. It stands still while eating.
 */
public class GuardEatGoal extends Goal {
    private final GuardEntity guard;

    public GuardEatGoal(GuardEntity guard) {
        this.guard = guard;
        this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    @Override
    public boolean canUse() {
        if (this.guard.isUsingItem() || !this.guard.getOffhandItem().has(DataComponents.FOOD)) return false;
        float health = this.guard.getHealth();
        float max = this.guard.getMaxHealth();
        return health < max * 0.5F || (this.guard.getTarget() == null && health < max - 4.0F);
    }

    @Override
    public boolean canContinueToUse() {
        return this.guard.isUsingItem() && this.guard.getUsedItemHand() == InteractionHand.OFF_HAND;
    }

    @Override
    public void start() {
        this.guard.getNavigation().stop();
        this.guard.startUsingItem(InteractionHand.OFF_HAND);
    }

    @Override
    public void stop() {
        if (this.guard.isUsingItem() && this.guard.getUsedItemHand() == InteractionHand.OFF_HAND) {
            this.guard.stopUsingItem();
        }
    }
}
