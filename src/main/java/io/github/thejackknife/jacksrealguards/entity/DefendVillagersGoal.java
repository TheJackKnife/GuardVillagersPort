package io.github.thejackknife.jacksrealguards.entity;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.goal.target.TargetGoal;
import net.minecraft.world.entity.npc.villager.AbstractVillager;

import java.util.EnumSet;

/** Picks out any mob nearby that is going after a villager, and makes it the guard's target. */
public class DefendVillagersGoal extends TargetGoal {
    private static final double RANGE = 16.0;
    private final GuardEntity guard;
    private Mob attacker;

    public DefendVillagersGoal(GuardEntity guard) {
        super(guard, false, false);
        this.guard = guard;
        this.setFlags(EnumSet.of(Flag.TARGET));
    }

    @Override
    public boolean canUse() {
        this.attacker = null;
        // Look around about twice a second rather than every tick.
        if (this.guard.getRandom().nextInt(10) != 0) return false;
        double best = Double.MAX_VALUE;
        for (Mob mob : this.guard.level().getEntitiesOfClass(Mob.class, this.guard.getBoundingBox().inflate(RANGE, 6.0, RANGE))) {
            LivingEntity victim = mob.getTarget();
            if (victim instanceof AbstractVillager && GuardHelp.canBeCalledOn(mob) && GuardHelp.withinHeight(this.guard, mob) && this.guard.canAttack(mob)) {
                double distance = this.guard.distanceToSqr(mob);
                if (distance < best) {
                    best = distance;
                    this.attacker = mob;
                }
            }
        }
        return this.attacker != null;
    }

    @Override
    public void start() {
        this.guard.setTarget(this.attacker);
        super.start();
    }
}
