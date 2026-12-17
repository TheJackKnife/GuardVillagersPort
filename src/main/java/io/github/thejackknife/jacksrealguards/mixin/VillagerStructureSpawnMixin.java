package io.github.thejackknife.jacksrealguards.mixin;

import io.github.thejackknife.jacksrealguards.JacksRealGuards;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.level.ServerLevelAccessor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Minecraft 26.3 no longer remembers that a villager was placed by structure
 * generation (the old assignProfessionWhenSpawned flag). Structure templates call
 * finalizeSpawn with EntitySpawnReason.STRUCTURE, so tag those villagers here. The tag is
 * saved with the villager (vanilla "Tags" list) and removed again by the ENTITY_LOAD
 * handler in JacksRealGuards when it rolls for a guard.
 */
@Mixin(Villager.class)
public abstract class VillagerStructureSpawnMixin {
    @Inject(method = "finalizeSpawn(Lnet/minecraft/world/level/ServerLevelAccessor;Lnet/minecraft/world/DifficultyInstance;Lnet/minecraft/world/entity/EntitySpawnReason;Lnet/minecraft/world/entity/SpawnGroupData;)Lnet/minecraft/world/entity/SpawnGroupData;", at = @At("HEAD"))
    private void guardvillagers$markStructureSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, EntitySpawnReason reason, SpawnGroupData data, CallbackInfoReturnable<SpawnGroupData> cir) {
        if (reason == EntitySpawnReason.STRUCTURE && io.github.thejackknife.jacksrealguards.JacksRealGuardsConfig.spawnInVillages) {
            ((Villager) (Object) this).addTag(JacksRealGuards.STRUCTURE_SPAWNED_TAG);
        }
    }
}
