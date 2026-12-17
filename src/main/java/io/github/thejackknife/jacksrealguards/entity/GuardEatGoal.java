package io.github.thejackknife.jacksrealguards.entity;

import io.github.thejackknife.jacksrealguards.JacksRealGuardsConfig;
import net.minecraft.core.component.DataComponents;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.util.DefaultRandomPos;
import net.minecraft.world.entity.animal.golem.IronGolem;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.ItemStack;

import java.util.EnumSet;

/**
 * A hurt guard eats one item from its food slot. It eats when below half health, or whenever it is
 * missing more than two hearts and has nothing to fight. If an enemy is close, it first falls back
 * (behind an iron golem if one is near) for up to 3 seconds. Then it stands still for the 1.6
 * seconds it takes to eat and heals by the food's value.
 */
public class GuardEatGoal extends Goal {
    private static final int EAT_TICKS = 32;
    private static final int MAX_RETREAT_TICKS = 60;
    private static final double SAFE_DISTANCE_SQR = 8.0 * 8.0;
    private final GuardEntity guard;
    private int ticks;
    private int retreatTicks;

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
        this.retreatTicks = 0;
        if (this.guard.isUsingItem()) this.guard.stopUsingItem();
        if (JacksRealGuardsConfig.fallBackWhenHurt && this.enemyClose()) {
            this.fallBack();
        } else {
            this.guard.getNavigation().stop();
        }
    }

    private boolean enemyClose() {
        LivingEntity target = this.guard.getTarget();
        return target != null && target.isAlive() && this.guard.distanceToSqr(target) < SAFE_DISTANCE_SQR;
    }

    /** Head for the far side of the nearest iron golem, or just away from the enemy. */
    private void fallBack() {
        LivingEntity enemy = this.guard.getTarget();
        if (enemy == null) return;
        IronGolem golem = null;
        double best = Double.MAX_VALUE;
        for (IronGolem candidate : this.guard.level().getEntitiesOfClass(IronGolem.class, this.guard.getBoundingBox().inflate(16.0, 6.0, 16.0), LivingEntity::isAlive)) {
            double distance = this.guard.distanceToSqr(candidate);
            if (distance < best) {
                best = distance;
                golem = candidate;
            }
        }
        Vec3 spot;
        if (golem != null) {
            Vec3 away = golem.position().subtract(enemy.position()).normalize().scale(3.0);
            spot = golem.position().add(away);
        } else {
            spot = DefaultRandomPos.getPosAway(this.guard, 12, 7, enemy.position());
        }
        if (spot != null) this.guard.getNavigation().moveTo(spot.x, spot.y, spot.z, 1.1);
    }

    @Override
    public void tick() {
        if (this.ticks == 0 && JacksRealGuardsConfig.fallBackWhenHurt && this.retreatTicks < MAX_RETREAT_TICKS && this.enemyClose()) {
            this.retreatTicks++;
            if (this.retreatTicks % 20 == 0 || this.guard.getNavigation().isDone()) this.fallBack();
            return;
        }
        if (this.ticks == 0) {
            this.guard.getNavigation().stop();
            this.guard.setEating(true);
        }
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
