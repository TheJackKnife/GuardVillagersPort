package io.github.thejackknife.jacksrealguards.common.entity.goal;

import io.github.thejackknife.jacksrealguards.JacksRealGuardsConfig;
import io.github.thejackknife.jacksrealguards.common.entity.GuardEntity;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.monster.RangedAttackMob;
import net.minecraft.world.entity.monster.Ravager;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.Items;

public class RaiseShieldGoal extends Goal {

    public final GuardEntity guard;

    public RaiseShieldGoal(GuardEntity guard) {
        this.guard = guard;
    }

    @Override
    public boolean canUse() {
        return !CrossbowItem.isCharged(guard.getMainHandItem()) && (guard.getOffhandItem().getItem() == Items.SHIELD && raiseShield() && guard.shieldCoolDown == 0);
    }

    @Override
    public boolean canContinueToUse() {
        return this.canUse();
    }

    @Override
    public void start() {
        if (guard.getOffhandItem().getItem() == Items.SHIELD)
            guard.startUsingItem(InteractionHand.OFF_HAND);
    }

    @Override
    public void stop() {
        if (!JacksRealGuardsConfig.guardAlwaysShield)
            guard.releaseUsingItem();
    }

    protected boolean raiseShield() {
        LivingEntity target = guard.getTarget();
        if (target != null && guard.shieldCoolDown == 0) {
            boolean ranged = guard.getMainHandItem().getItem() instanceof CrossbowItem || guard.getMainHandItem().getItem() instanceof BowItem;
            return guard.distanceTo(target) <= 4.0D || target instanceof Creeper || target instanceof RangedAttackMob && target.distanceTo(guard) >= 5.0D && !ranged || target instanceof Ravager || JacksRealGuardsConfig.guardAlwaysShield;
        }
        return false;
    }
}