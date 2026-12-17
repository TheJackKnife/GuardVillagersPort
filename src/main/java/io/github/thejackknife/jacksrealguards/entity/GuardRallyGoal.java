package io.github.thejackknife.jacksrealguards.entity;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.ai.goal.Goal;

import java.util.EnumSet;

/**
 * When a player rings a bell, guards within earshot walk to it and wait there for 30 seconds.
 * They still fight anything that turns up: fighting goals come first.
 */
public class GuardRallyGoal extends Goal {
    private static final double ARRIVED_SQR = 4.0 * 4.0;
    private final GuardEntity guard;

    public GuardRallyGoal(GuardEntity guard) {
        this.guard = guard;
        this.setFlags(EnumSet.of(Flag.MOVE));
    }

    @Override
    public boolean canUse() {
        return this.guard.getRallyPoint() != null && this.guard.getTarget() == null;
    }

    @Override
    public boolean canContinueToUse() {
        return this.canUse();
    }

    @Override
    public void start() {
        this.walk();
    }

    @Override
    public void tick() {
        BlockPos point = this.guard.getRallyPoint();
        if (point == null) return;
        if (this.guard.blockPosition().distSqr(point) <= ARRIVED_SQR) {
            this.guard.getNavigation().stop();
        } else if (this.guard.getNavigation().isDone() || this.guard.tickCount % 20 == 0) {
            this.walk();
        }
    }

    @Override
    public void stop() {
        this.guard.getNavigation().stop();
    }

    private void walk() {
        BlockPos point = this.guard.getRallyPoint();
        if (point != null) this.guard.getNavigation().moveTo(point.getX() + 0.5, point.getY(), point.getZ() + 0.5, 0.8);
    }
}
