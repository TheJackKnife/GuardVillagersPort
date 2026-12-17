package io.github.thejackknife.jacksrealguards.mixin;

import io.github.thejackknife.jacksrealguards.JacksRealGuardsConfig;
import io.github.thejackknife.jacksrealguards.entity.GuardEntity;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.TamableAnimal;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Tamed wolves never attack guards, even when their owner hits one. */
@Mixin(TamableAnimal.class)
public abstract class WolvesIgnoreGuardsMixin {
    @Inject(method = "canAttack(Lnet/minecraft/world/entity/LivingEntity;)Z", at = @At("HEAD"), cancellable = true)
    private void jacksrealguards$wolvesIgnoreGuards(LivingEntity target, CallbackInfoReturnable<Boolean> cir) {
        if (JacksRealGuardsConfig.wolvesIgnoreGuards && target instanceof GuardEntity
                && ((TamableAnimal) (Object) this).getType() == EntityTypes.WOLF) {
            cir.setReturnValue(false);
        }
    }
}
