package io.github.thejackknife.jacksrealguards.entity;

import net.minecraft.core.component.DataComponents;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.ItemStack;

import java.util.EnumSet;

/**
 * A hurt guard eats one item from its food slot. It eats when below half health, or whenever it is
 * missing more than two hearts and has nothing to fight. It stands still for the 1.6 seconds it
 * takes to eat, then heals by the food's value.
 */
public class GuardEatGoal extends Goal {
    private static final int EAT_TICKS = 32;
    private final GuardEntity guard;
    private int ticks;

    public GuardEatGoal(GuardEntity guard) {
        this.guard = guard;
        this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    @Override
    public boolean canUse() {
        if (!this.guard.getFood().has(DataComponents.FOOD)) return false;
        float health = this.guard.getHealth();
        float max = this.guard.getMaxHealth();
        return health < max * 0.5F || (this.guard.getTarget() == null && health < max - 4.0F);
    }

    @Override
    public boolean canContinueToUse() {
        return this.ticks < EAT_TICKS && this.guard.getFood().has(DataComponents.FOOD);
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    @Override
    public void start() {
        this.ticks = 0;
        this.guard.getNavigation().stop();
        if (this.guard.isUsingItem()) this.guard.stopUsingItem();
        this.guard.setEating(true);
    }

    @Override
    public void tick() {
        this.ticks++;
        if (this.ticks % 4 == 0) {
            this.guard.playSound(SoundEvents.GENERIC_EAT.value(), 0.5F, 0.9F + this.guard.getRandom().nextFloat() * 0.2F);
        }
        if (this.ticks == EAT_TICKS) {
            ItemStack food = this.guard.getFood();
            FoodProperties properties = food.get(DataComponents.FOOD);
            if (properties != null) {
                this.guard.heal(properties.nutrition());
                food.shrink(1);
                this.guard.setFood(food);
            }
        }
    }

    @Override
    public void stop() {
        this.guard.setEating(false);
    }
}
