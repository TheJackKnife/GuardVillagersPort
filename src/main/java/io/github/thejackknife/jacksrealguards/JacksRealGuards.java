package io.github.thejackknife.jacksrealguards;

import io.github.thejackknife.jacksrealguards.entity.GuardEntity;
import io.github.thejackknife.jacksrealguards.entity.GuardHelp;
import io.github.thejackknife.jacksrealguards.menu.GuardMenu;
import io.github.thejackknife.jacksrealguards.menu.GuardMenuData;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.fabricmc.fabric.api.menu.v1.ExtendedMenuType;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.core.dispenser.DispenseBehaviorIds;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.npc.villager.AbstractVillager;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.entity.npc.villager.VillagerProfession;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SpawnEggItem;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BellBlock;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;

import java.util.ArrayDeque;

public class JacksRealGuards implements ModInitializer {
    public static final String MODID = "realguards";
    /** Put on villagers placed by village generation; each one gets a single roll for a guard. */
    public static final String STRUCTURE_SPAWNED_TAG = "realguards.structure_spawned";

    public static final ResourceKey<EntityType<?>> GUARD_KEY = ResourceKey.create(Registries.ENTITY_TYPE, id("guard"));
    public static final EntityType<GuardEntity> GUARD = EntityType.Builder.of(GuardEntity::new, MobCategory.CREATURE)
            .sized(0.6F, 1.95F)
            .build(GUARD_KEY);

    public static final ResourceKey<Item> GUARD_SPAWN_EGG_KEY = ResourceKey.create(Registries.ITEM, id("guard_spawn_egg"));
    public static final Item GUARD_SPAWN_EGG = new SpawnEggItem(new Item.Properties().spawns(GUARD).dispensed(DispenseBehaviorIds.SPAWN_EGG).setId(GUARD_SPAWN_EGG_KEY));

    public static final MenuType<GuardMenu> GUARD_MENU = new ExtendedMenuType<GuardMenu, GuardMenuData>(GuardMenu::new, GuardMenuData.STREAM_CODEC);

    public static final SoundEvent GUARD_AMBIENT = SoundEvent.createVariableRangeEvent(id("entity.guard.ambient"));
    public static final SoundEvent GUARD_HURT = SoundEvent.createVariableRangeEvent(id("entity.guard.hurt"));
    public static final SoundEvent GUARD_DEATH = SoundEvent.createVariableRangeEvent(id("entity.guard.death"));

    public static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(MODID, path);
    }

    @Override
    public void onInitialize() {
        JacksRealGuardsConfig.load();

        Registry.register(BuiltInRegistries.ENTITY_TYPE, GUARD_KEY, GUARD);
        FabricDefaultAttributeRegistry.register(GUARD, GuardEntity.createAttributes());
        Registry.register(BuiltInRegistries.ITEM, GUARD_SPAWN_EGG_KEY, GUARD_SPAWN_EGG);
        Registry.register(BuiltInRegistries.MENU, id("guard_screen"), GUARD_MENU);
        Registry.register(BuiltInRegistries.SOUND_EVENT, GUARD_AMBIENT.location(), GUARD_AMBIENT);
        Registry.register(BuiltInRegistries.SOUND_EVENT, GUARD_HURT.location(), GUARD_HURT);
        Registry.register(BuiltInRegistries.SOUND_EVENT, GUARD_DEATH.location(), GUARD_DEATH);

        CreativeModeTabEvents.modifyOutputEvent(ResourceKey.create(Registries.CREATIVE_MODE_TAB, Identifier.withDefaultNamespace("spawn_eggs")))
                .register(output -> output.accept(GUARD_SPAWN_EGG));

        // Only hook into the game for features that are switched on.
        if (JacksRealGuardsConfig.spawnInVillages) {
            ServerEntityEvents.ENTITY_LOAD.register(JacksRealGuards::maybeSpawnVillageGuard);
            ServerTickEvents.END_SERVER_TICK.register(server -> spawnPendingVillageGuards());
            ServerLifecycleEvents.SERVER_STOPPED.register(server -> PENDING_VILLAGE_GUARDS.clear());
        }
        ServerLivingEntityEvents.ALLOW_DAMAGE.register(JacksRealGuards::onDamage);
        if (JacksRealGuardsConfig.convertVillagers) UseEntityCallback.EVENT.register(JacksRealGuards::onUseEntity);
        if (JacksRealGuardsConfig.answerPlayerBell) UseBlockCallback.EVENT.register(JacksRealGuards::onUseBlock);
    }

    /** A guard waiting to be added next to a newly loaded village villager. */
    private record PendingVillageGuard(ServerLevel level, BlockPos pos, float yRot) {}

    private static final ArrayDeque<PendingVillageGuard> PENDING_VILLAGE_GUARDS = new ArrayDeque<>();

    /**
     * New villages: each villager placed with the village may bring a guard along.
     * ENTITY_LOAD fires while the game is still switching on every mob in that chunk
     * section, so adding a guard here would stop the rest of them from ever ticking
     * (frozen, floating, unkillable mobs). The roll happens now; the guard is added
     * at the end of the server tick.
     */
    private static void maybeSpawnVillageGuard(Entity entity, ServerLevel level) {
        if (!(entity instanceof Villager villager) || !villager.entityTags().contains(STRUCTURE_SPAWNED_TAG)) return;
        villager.removeTag(STRUCTURE_SPAWNED_TAG);
        float chance = Math.max(0.0F, Math.min(1.0F, JacksRealGuardsConfig.spawnChancePerVillager));
        if (level.getRandom().nextFloat() >= chance) return;
        PENDING_VILLAGE_GUARDS.add(new PendingVillageGuard(level, villager.blockPosition(), villager.getYRot()));
    }

    private static void spawnPendingVillageGuards() {
        PendingVillageGuard pending;
        while ((pending = PENDING_VILLAGE_GUARDS.poll()) != null) {
            ServerLevel level = pending.level();
            if (!level.isLoaded(pending.pos())) continue;
            GuardEntity guard = GUARD.create(level, EntitySpawnReason.STRUCTURE);
            if (guard == null) continue;
            guard.snapTo(pending.pos(), pending.yRot(), 0.0F);
            guard.finalizeSpawn(level, level.getCurrentDifficultyAt(pending.pos()), EntitySpawnReason.STRUCTURE, null);
            level.addFreshEntityWithPassengers(guard);
        }
    }

    /**
     * Guards never hurt villagers, golems or each other. When anything else hurts a villager,
     * guards and iron golems nearby go after it.
     */
    private static boolean onDamage(LivingEntity victim, DamageSource source, float amount) {
        Entity attacker = source.getEntity();
        if (attacker instanceof GuardEntity && GuardHelp.isVillageFriend(victim)) return false;
        if (JacksRealGuardsConfig.protectInnocentPlayers && attacker instanceof GuardEntity guard
                && victim instanceof Player && guard.getTarget() != victim) return false;
        if (JacksRealGuardsConfig.callForHelp && victim instanceof AbstractVillager && attacker instanceof LivingEntity enemy) {
            GuardHelp.callHelp(victim, enemy);
        }
        return true;
    }

    /** A player ringing a bell calls the guards within 48 blocks to it for 30 seconds. */
    private static InteractionResult onUseBlock(Player player, Level level, InteractionHand hand, BlockHitResult hit) {
        if (level.isClientSide() || player.isSpectator()) return InteractionResult.PASS;
        BlockPos pos = hit.getBlockPos();
        if (!(level.getBlockState(pos).getBlock() instanceof BellBlock)) return InteractionResult.PASS;
        long until = level.getGameTime() + 600;
        for (GuardEntity guard : level.getEntitiesOfClass(GuardEntity.class, new AABB(pos).inflate(48.0, 16.0, 48.0))) {
            guard.rallyTo(pos, until);
        }
        return InteractionResult.PASS;
    }

    /** Sneak and right-click an unemployed or nitwit villager with a sword or crossbow to make it a guard. */
    private static InteractionResult onUseEntity(Player player, Level level, InteractionHand hand, Entity entity, EntityHitResult hit) {
        if (!player.isShiftKeyDown() || !(entity instanceof Villager villager) || villager.isBaby()) return InteractionResult.PASS;
        ItemStack held = player.getItemInHand(hand);
        boolean isWeapon = held.is(ItemTags.SWORDS) || held.getItem() instanceof CrossbowItem;
        var profession = villager.getVillagerData().profession();
        boolean canBecomeGuard = profession.is(VillagerProfession.NONE) || profession.is(VillagerProfession.NITWIT);
        if (!isWeapon || !canBecomeGuard) return InteractionResult.PASS;

        if (level instanceof ServerLevel serverLevel) {
            turnIntoGuard(villager, held.copyWithCount(1), serverLevel);
            if (!player.getAbilities().instabuild) held.shrink(1);
        }
        return InteractionResult.SUCCESS;
    }

    private static void turnIntoGuard(Villager villager, ItemStack weapon, ServerLevel level) {
        GuardEntity guard = GUARD.create(level, EntitySpawnReason.CONVERSION);
        if (guard == null) return;
        guard.snapTo(villager.getX(), villager.getY(), villager.getZ(), villager.getYRot(), villager.getXRot());
        guard.finalizeSpawn(level, level.getCurrentDifficultyAt(villager.blockPosition()), EntitySpawnReason.CONVERSION, null);
        guard.setItemSlot(EquipmentSlot.MAINHAND, weapon);
        guard.setCustomName(villager.getCustomName());
        guard.setCustomNameVisible(villager.isCustomNameVisible());

        villager.releasePoi(MemoryModuleType.HOME);
        villager.releasePoi(MemoryModuleType.JOB_SITE);
        villager.releasePoi(MemoryModuleType.MEETING_POINT);
        villager.discard();
        level.addFreshEntity(guard);
        guard.playSound(SoundEvents.VILLAGER_YES, 1.0F, 1.0F);
    }
}
