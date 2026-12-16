package io.github.thejackknife.jacksrealguards.entity;

import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.animal.golem.IronGolem;

import java.util.EnumSet;

/**
 * When there's nothing to fight, a guard walks over to a damaged iron golem nearby and patches it
 * up for free: 25 health, the same as a player's iron ingot. Each guard can do this once a minute.
 */
public class GuardRepairGolemGoal extends Goal {
    private static final double SEARCH_RANGE = 16.0;
    private static final float REPAIR_AMOUNT = 25.0F;
    private static final int COOLDOWN_TICKS = 1200;
    private static final int GIVE_UP_TICKS = 200;

    private final GuardEntity guard;
    private IronGolem golem;
    private long nextRepairTime;
    private int ticks;

    public GuardRepairGolemGoal(GuardEntity guard) {
        this.guard = guard;
        this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    private static boolean needsRepair(IronGolem golem) {
        return golem.isAlive() && golem.getHealth() < golem.getMaxHealth() * 0.75F && golem.getTarget() == null;
    }

    @Override
    public boolean canUse() {
        if (this.guard.getTarget() != null || this.guard.level().getGameTime() < this.nextRepairTime) return false;
        if (this.guard.getRandom().nextInt(20) != 0) return false;
        this.golem = null;
        double best = Double.MAX_VALUE;
        for (IronGolem candidate : this.guard.level().getEntitiesOfClass(IronGolem.class, this.guard.getBoundingBox().inflate(SEARCH_RANGE, 6.0, SEARCH_RANGE))) {
            double distance = this.guard.distanceToSqr(candidate);
            if (needsRepair(candidate) && distance < best) {
                best = distance;
                this.golem = candidate;
            }
        }
        return this.golem != null;
    }

    @Override
    public boolean canContinueToUse() {
        return this.golem != null && needsRepair(this.golem) && this.guard.getTarget() == null && this.ticks < GIVE_UP_TICKS;
    }

    @Override
    public void start() {
        this.ticks = 0;
        this.guard.getNavigation().moveTo(this.golem, 0.7);
    }

    @Override
    public void tick() {
        this.ticks++;
        this.guard.getLookControl().setLookAt(this.golem);
        if (this.guard.distanceToSqr(this.golem) <= 9.0) {
            this.golem.heal(REPAIR_AMOUNT);
            this.guard.swingForAttack(InteractionHand.MAIN_HAND);
            this.golem.playSound(SoundEvents.IRON_GOLEM_REPAIR, 1.0F, 0.9F + this.guard.getRandom().nextFloat() * 0.2F);
            this.nextRepairTime = this.guard.level().getGameTime() + COOLDOWN_TICKS;
            this.golem = null;
        } else if (this.ticks % 20 == 0) {
            this.guard.getNavigation().moveTo(this.golem, 0.7);
        }
    }

    @Override
    public void stop() {
        this.golem = null;
        this.guard.getNavigation().stop();
    }
}
