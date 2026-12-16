package io.github.thejackknife.jacksrealguards.entity;

import net.minecraft.world.InteractionHand;
import io.github.thejackknife.jacksrealguards.JacksRealGuardsConfig;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

import java.util.EnumSet;

/**
 * Crossbow fighting: walk into range, load, aim, fire, repeat. The guard holds fire while a
 * villager, guard, golem or (with protectInnocentPlayers) a bystander player stands in the line of fire.
 */
public class GuardCrossbowGoal extends Goal {
    private enum Step { LOAD, LOADING, AIM, FIRE }

    private final GuardEntity guard;
    private final double speed;
    private final double rangeSqr;
    private Step step = Step.LOAD;
    private int seeTicks;
    private int aimTicks;
    private int repathTicks;

    public GuardCrossbowGoal(GuardEntity guard, double speed, double range) {
        this.guard = guard;
        this.speed = speed;
        this.rangeSqr = range * range;
        this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    @Override
    public boolean canUse() {
        LivingEntity target = this.guard.getTarget();
        return target != null && target.isAlive() && this.guard.isHoldingCrossbow() && !this.guard.isEating();
    }

    @Override
    public boolean canContinueToUse() {
        return this.canUse();
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    @Override
    public void start() {
        this.guard.setAggressive(true);
        ItemStack crossbow = this.guard.getItemInHand(this.crossbowHand());
        this.step = CrossbowItem.isCharged(crossbow) ? Step.AIM : Step.LOAD;
        this.aimTicks = 10;
        this.repathTicks = 0;
    }

    @Override
    public void stop() {
        this.guard.setAggressive(false);
        this.seeTicks = 0;
        if (this.guard.isUsingItem()) this.guard.stopUsingItem();
        this.guard.setChargingCrossbow(false);
        this.guard.getNavigation().stop();
    }

    @Override
    public void tick() {
        LivingEntity target = this.guard.getTarget();
        if (target == null) return;

        boolean canSee = this.guard.getSensing().hasLineOfSight(target);
        this.seeTicks = canSee ? Math.max(this.seeTicks, 0) + 1 : Math.min(this.seeTicks, 0) - 1;
        boolean inRange = this.guard.distanceToSqr(target) <= this.rangeSqr && this.seeTicks >= 5;
        if (inRange) {
            this.guard.getNavigation().stop();
        } else if (--this.repathTicks <= 0 || this.guard.getNavigation().isDone()) {
            // Finding a path is the costly part, so only redo it twice a second.
            this.repathTicks = 10;
            this.guard.getNavigation().moveTo(target, this.step == Step.LOADING ? this.speed * 0.5 : this.speed);
        }
        this.guard.getLookControl().setLookAt(target, 30.0F, 30.0F);

        switch (this.step) {
            case LOAD -> {
                this.guard.startUsingItem(this.crossbowHand());
                this.guard.setChargingCrossbow(true);
                this.step = Step.LOADING;
            }
            case LOADING -> {
                if (!this.guard.isUsingItem()) {
                    this.step = Step.LOAD;
                    break;
                }
                ItemStack crossbow = this.guard.getUseItem();
                if (this.guard.getTicksUsingItem() >= CrossbowItem.getChargeDuration(crossbow, this.guard)) {
                    this.guard.releaseUsingItem();
                    this.guard.setChargingCrossbow(false);
                    this.aimTicks = 15 + this.guard.getRandom().nextInt(15);
                    this.step = Step.AIM;
                }
            }
            case AIM -> {
                if (--this.aimTicks <= 0) this.step = Step.FIRE;
            }
            case FIRE -> {
                if (canSee && inRange && !this.friendInTheWay(target)) {
                    this.guard.performRangedAttack(target, 1.0F);
                    this.step = Step.LOAD;
                }
            }
        }
    }

    private InteractionHand crossbowHand() {
        return this.guard.getMainHandItem().getItem() instanceof CrossbowItem ? InteractionHand.MAIN_HAND : InteractionHand.OFF_HAND;
    }

    /** True when a villager, guard or golem is close to the straight line between the guard and its target. */
    private boolean friendInTheWay(LivingEntity target) {
        Vec3 from = this.guard.getEyePosition();
        Vec3 to = target.getEyePosition();
        Vec3 line = to.subtract(from);
        double lengthSqr = line.lengthSqr();
        if (lengthSqr < 1.0E-4) return false;
        for (LivingEntity other : this.guard.level().getEntitiesOfClass(LivingEntity.class, this.guard.getBoundingBox().minmax(target.getBoundingBox()).inflate(1.0))) {
            boolean bystander = JacksRealGuardsConfig.protectInnocentPlayers && other instanceof Player;
            if (other == this.guard || other == target || !(GuardHelp.isVillageFriend(other) || bystander)) continue;
            Vec3 point = other.getBoundingBox().getCenter();
            double along = point.subtract(from).dot(line) / lengthSqr;
            if (along <= 0.0 || along >= 1.0) continue;
            Vec3 closest = from.add(line.scale(along));
            if (closest.distanceToSqr(point) < 1.0) return true;
        }
        return false;
    }
}
