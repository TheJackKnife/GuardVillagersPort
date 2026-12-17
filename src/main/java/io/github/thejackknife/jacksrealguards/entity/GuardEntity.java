package io.github.thejackknife.jacksrealguards.entity;

import io.github.thejackknife.jacksrealguards.JacksRealGuards;
import io.github.thejackknife.jacksrealguards.JacksRealGuardsConfig;
import io.github.thejackknife.jacksrealguards.menu.GuardMenu;
import io.github.thejackknife.jacksrealguards.menu.GuardMenuData;
import net.fabricmc.fabric.api.menu.v1.ExtendedMenuProvider;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.RandomSource;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.GolemRandomStrollInVillageGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MoveBackToVillageGoal;
import net.minecraft.world.entity.ai.goal.OpenDoorGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.ai.navigation.GroundPathNavigation;
import net.minecraft.world.entity.animal.golem.IronGolem;
import net.minecraft.world.entity.monster.CrossbowAttackMob;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.monster.RangedAttackMob;
import net.minecraft.world.entity.npc.villager.AbstractVillager;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.ProjectileWeaponItem;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/**
 * A village guard. Guards fight every mob that would attack a player (creepers aside), go after anything that attacks a villager and call
 * other guards and iron golems in to help. They carry a sword or a crossbow and wear leather
 * armour dyed in their biome's colours. A shield in the off-hand is raised against close or shooting enemies, and food in the food slot is eaten to heal. Right-clicking one opens its gear screen.
 */
public class GuardEntity extends PathfinderMob implements CrossbowAttackMob, RangedAttackMob {
    private static final EntityDataAccessor<Integer> VARIANT = SynchedEntityData.defineId(GuardEntity.class, EntityDataSerializers.INT);

    /** Old saves keep the guard's gear in a six-slot list, in this order. */
    private static final EquipmentSlot[] OLD_INVENTORY_ORDER = {
            EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET,
            EquipmentSlot.OFFHAND, EquipmentSlot.MAINHAND};

    private boolean gearScreenOpen;
    private boolean eating;
    private int nextCallForHelpTick;
    /** Bell a player rang, and the game time the guard stops waiting at it. Not saved. */
    private BlockPos rallyPoint;
    private long rallyUntil;
    /** Food the guard eats to heal. Kept apart from the off-hand, which holds the shield. */
    private ItemStack food = ItemStack.EMPTY;
    /** Diamonds the player gave the guard for repairing diamond and netherite gear. */
    private ItemStack diamonds = ItemStack.EMPTY;
    private boolean needsStartingGear;

    public GuardEntity(EntityType<? extends GuardEntity> type, Level level) {
        super(type, level);
        this.setPersistenceRequired();
        if (JacksRealGuardsConfig.guardsOpenDoors && this.getNavigation() instanceof GroundPathNavigation ground) {
            ground.setCanOpenDoors(true);
        }
        // Guards can't open trapdoors and get stuck on them, so route around them.
        // 26.4 renamed PathType.TRAPDOOR to DROP_DOWN (block tag pathfinding/drop_down: trapdoors, lily pad, big dripleaf).
        this.setPathfindingMalus(PathType.DROP_DOWN, -1.0F);
        for (EquipmentSlot slot : EquipmentSlot.values()) {
            // Above 1 means the item always drops, undamaged.
            this.setDropChance(slot, 2.0F);
        }
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, JacksRealGuardsConfig.healthModifier)
                .add(Attributes.MOVEMENT_SPEED, JacksRealGuardsConfig.speedModifier)
                .add(Attributes.ATTACK_DAMAGE, 1.0)
                .add(Attributes.FOLLOW_RANGE, JacksRealGuardsConfig.followRangeModifier);
    }

    // ---- AI ----

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        if (JacksRealGuardsConfig.eating) this.goalSelector.addGoal(0, new GuardEatGoal(this));
        if (JacksRealGuardsConfig.ringBell) this.goalSelector.addGoal(0, new GuardRingBellGoal(this));
        if (JacksRealGuardsConfig.shields) this.goalSelector.addGoal(1, new GuardShieldGoal(this));
        this.goalSelector.addGoal(1, new GuardCrossbowGoal(this, 0.9, 12.0));
        this.goalSelector.addGoal(1, new GuardMeleeGoal(this, 0.9));
        if (JacksRealGuardsConfig.guardsOpenDoors) this.goalSelector.addGoal(2, new OpenDoorGoal(this, true));
        if (JacksRealGuardsConfig.answerPlayerBell) this.goalSelector.addGoal(2, new GuardRallyGoal(this));
        if (JacksRealGuardsConfig.repairGolems) this.goalSelector.addGoal(2, new GuardRepairGolemGoal(this));
        if (JacksRealGuardsConfig.repairOwnGear) this.goalSelector.addGoal(2, new GuardRepairGearGoal(this));
        if (JacksRealGuardsConfig.nightWatch) this.goalSelector.addGoal(3, new GuardNightWatchGoal(this));
        this.goalSelector.addGoal(3, new MoveBackToVillageGoal(this, 0.6, false));
        this.goalSelector.addGoal(4, new GolemRandomStrollInVillageGoal(this, 0.6));
        this.goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 0.6));
        this.goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 8.0F));
        this.goalSelector.addGoal(6, new LookAtPlayerGoal(this, AbstractVillager.class, 8.0F));
        this.goalSelector.addGoal(7, new RandomLookAroundGoal(this));

        // Whoever hurts a guard becomes its target, and nearby guards join in.
        this.targetSelector.addGoal(1, new HurtByTargetGoal(this, GuardEntity.class, IronGolem.class, AbstractVillager.class).setAlertOthers());
        if (JacksRealGuardsConfig.defendVillagers) this.targetSelector.addGoal(2, new DefendVillagersGoal(this));
        // Every mob that would attack a player, except ignoredMobs (creepers): all hostile mobs, plus
        // neutral ones (endermen, piglins, wolves, bees...) while they are after a player.
        this.targetSelector.addGoal(3, new NearestAttackableTargetGoal<>(this, Mob.class, 5, true, false,
                (mob, level) -> wouldAttackPlayers(mob) && GuardHelp.withinHeight(this, mob) && this.canAttack(mob)));
    }

    private static boolean wouldAttackPlayers(LivingEntity mob) {
        if (mob instanceof Enemy) return true;
        return mob instanceof Mob neutral && neutral.getTarget() instanceof Player;
    }

    @Override
    public boolean canAttack(LivingEntity target) {
        if (GuardHelp.isVillageFriend(target)) return false;
        Identifier id = EntityType.getKey(target.getType());
        return !JacksRealGuardsConfig.ignoredMobs.contains(id.toString()) && super.canAttack(target);
    }

    @Override
    public void setTarget(LivingEntity target) {
        if (target != null && GuardHelp.isVillageFriend(target)) return;
        LivingEntity before = this.getTarget();
        super.setTarget(target);
        if (JacksRealGuardsConfig.callForHelp && target != null && target != before && this.tickCount >= this.nextCallForHelpTick) {
            // Call out: guards and iron golems nearby come and help. At most once every 2 seconds.
            this.nextCallForHelpTick = this.tickCount + 40;
            GuardHelp.callHelp(this, target);
        }
    }

    @Override
    public void aiStep() {
        if (this.needsStartingGear && !this.level().isClientSide()) {
            this.needsStartingGear = false;
            this.giveStartingGear(this.getRandom());
        }
        if (this.tickCount % 200 == 0 && this.getHealth() < this.getMaxHealth()) {
            this.heal(JacksRealGuardsConfig.amountOfHealthRegenerated);
        }
        super.aiStep();
    }

    /** Guards stand still while someone has their gear screen open. */
    @Override
    public boolean isImmobile() {
        return this.gearScreenOpen || super.isImmobile();
    }

    @Override
    public boolean canBeLeashed() {
        return false;
    }

    public void rallyTo(BlockPos bell, long untilGameTime) {
        this.rallyPoint = bell.immutable();
        this.rallyUntil = untilGameTime;
    }

    public BlockPos getRallyPoint() {
        if (this.rallyPoint != null && this.level().getGameTime() >= this.rallyUntil) this.rallyPoint = null;
        return this.rallyPoint;
    }

    public ItemStack getFood() {
        return this.food;
    }

    public void setFood(ItemStack stack) {
        this.food = stack.isEmpty() ? ItemStack.EMPTY : stack;
    }

    public ItemStack getDiamonds() {
        return this.diamonds;
    }

    public void setDiamonds(ItemStack stack) {
        this.diamonds = stack.isEmpty() ? ItemStack.EMPTY : stack;
    }

    public boolean isEating() {
        return this.eating;
    }

    public void setEating(boolean eating) {
        this.eating = eating;
    }

    @Override
    protected void dropCustomDeathLoot(ServerLevel level, DamageSource source, boolean killedByPlayer) {
        super.dropCustomDeathLoot(level, source, killedByPlayer);
        if (!this.food.isEmpty()) {
            this.spawnAtLocation(level, this.food);
            this.food = ItemStack.EMPTY;
        }
        if (!this.diamonds.isEmpty()) {
            this.spawnAtLocation(level, this.diamonds);
            this.diamonds = ItemStack.EMPTY;
        }
    }

    // ---- Wear ----
    // Vanilla only wears down a player's armour and shield, so guards do it themselves; their
    // gear gets repaired at an anvil.

    @Override
    public void hurtArmor(DamageSource source, float damage) {
        this.doHurtEquipment(source, damage, EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET);
    }

    @Override
    public void hurtHelmet(DamageSource source, float damage) {
        this.doHurtEquipment(source, damage, EquipmentSlot.HEAD);
    }

    /** Same rule as a player's shield: a block of 3 or more damage costs 1 + that much durability. */
    @Override
    protected void blockUsingItem(ServerLevel level, LivingEntity attacker, DamageSource source, float damage, boolean noKnockback) {
        super.blockUsingItem(level, attacker, source, damage, noKnockback);
        if (damage >= 3.0F && this.isUsingItem()) {
            InteractionHand hand = this.getUsedItemHand();
            this.getItemInHand(hand).hurtAndBreak(1 + (int) Math.floor(damage), this, hand.asEquipmentSlot());
        }
    }

    // ---- Weapons ----

    public boolean isHoldingCrossbow() {
        return this.getMainHandItem().getItem() instanceof CrossbowItem;
    }

    @Override
    public boolean canUseNonMeleeWeapon(ItemStack stack) {
        return stack.getItem() instanceof CrossbowItem || super.canUseNonMeleeWeapon(stack);
    }

    /** Guards never run out of bolts. */
    @Override
    public ItemStack getProjectile(ItemStack weapon) {
        return weapon.getItem() instanceof ProjectileWeaponItem ? new ItemStack(Items.ARROW) : ItemStack.EMPTY;
    }

    @Override
    public void performRangedAttack(LivingEntity target, float power) {
        this.performCrossbowAttack(this, 1.6F);
    }

    @Override
    public void setChargingCrossbow(boolean charging) {
        // The crossbow pose is worked out from the item being used, so nothing needs storing here.
    }

    @Override
    public void onCrossbowAttackPerformed() {
        this.noActionTime = 0;
    }

    @Override
    public boolean doHurtTarget(ServerLevel level, net.minecraft.world.entity.Entity target) {
        boolean hit = super.doHurtTarget(level, target);
        if (hit) this.getMainHandItem().hurtAndBreak(1, this, EquipmentSlot.MAINHAND);
        return hit;
    }

    // ---- Spawning and looks ----

    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, EntitySpawnReason reason, SpawnGroupData data) {
        this.setVariant(GuardVariants.forBiome(level, this.blockPosition()));
        // A villager turned into a guard starts with only the weapon it was given: the player dresses it.
        if (reason != EntitySpawnReason.CONVERSION) this.giveStartingGear(level.getRandom());
        return super.finalizeSpawn(level, difficulty, reason, data);
    }

    /** A sword or a crossbow, a chainmail helmet, and leather armour in the biome's colours. */
    public void giveStartingGear(RandomSource random) {
        this.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(random.nextBoolean() ? Items.IRON_SWORD : Items.CROSSBOW));
        this.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.CHAINMAIL_HELMET));
        this.setItemSlot(EquipmentSlot.CHEST, GuardVariants.dyedArmour(Items.LEATHER_CHESTPLATE, this.getVariant(), 0));
        this.setItemSlot(EquipmentSlot.LEGS, GuardVariants.dyedArmour(Items.LEATHER_LEGGINGS, this.getVariant(), 1));
        this.setItemSlot(EquipmentSlot.FEET, GuardVariants.dyedArmour(Items.LEATHER_BOOTS, this.getVariant(), 2));
    }

    public int getVariant() {
        return GuardVariants.clamp(this.entityData.get(VARIANT));
    }

    public void setVariant(int variant) {
        this.entityData.set(VARIANT, GuardVariants.clamp(variant));
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(VARIANT, GuardVariants.PLAINS);
    }

    // ---- Saving ----

    @Override
    public void addAdditionalSaveData(ValueOutput output) {
        super.addAdditionalSaveData(output);
        output.putInt("Type", this.getVariant());
        if (!this.food.isEmpty()) output.store("Food", ItemStack.CODEC, this.food);
        if (!this.diamonds.isEmpty()) output.store("Diamonds", ItemStack.CODEC, this.diamonds);
    }

    @Override
    public void readAdditionalSaveData(ValueInput input) {
        super.readAdditionalSaveData(input);
        this.setVariant(input.getIntOr("Type", GuardVariants.PLAINS));
        this.food = input.read("Food", ItemStack.CODEC).orElse(ItemStack.EMPTY);
        this.diamonds = input.read("Diamonds", ItemStack.CODEC).orElse(ItemStack.EMPTY);

        // Guards saved by earlier versions keep their gear in an "Inventory" list; move it onto the guard.
        input.childrenList("Inventory").ifPresent(list -> {
            for (EquipmentSlot slot : OLD_INVENTORY_ORDER) this.setItemSlot(slot, ItemStack.EMPTY);
            for (ValueInput entry : list) {
                int index = Byte.toUnsignedInt(entry.getByteOr("Slot", (byte) -1));
                if (index < OLD_INVENTORY_ORDER.length) {
                    EquipmentSlot slot = OLD_INVENTORY_ORDER[index];
                    entry.read(ItemStack.MAP_CODEC).ifPresent(stack -> this.setItemSlot(slot, stack));
                }
            }
        });
        // Earlier versions could save a guard before it had been given its starting gear.
        if (input.getBooleanOr("SpawnWithArmor", false)) this.needsStartingGear = true;
    }

    // ---- Gear screen ----

    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (!JacksRealGuardsConfig.gearScreen || player.isSecondaryUseActive() || this.getTarget() == player) return super.mobInteract(player, hand);
        if (player instanceof ServerPlayer serverPlayer) this.openGearScreen(serverPlayer);
        return InteractionResult.SUCCESS;
    }

    private void openGearScreen(ServerPlayer player) {
        this.getNavigation().stop();
        this.setDeltaMovement(0.0, this.getDeltaMovement().y, 0.0);
        this.gearScreenOpen = true;
        player.openMenu(new ExtendedMenuProvider() {
            @Override
            public Component getDisplayName() {
                return GuardEntity.this.getDisplayName();
            }

            @Override
            public AbstractContainerMenu createMenu(int containerId, Inventory inventory, Player opener) {
                return new GuardMenu(containerId, inventory, GuardEntity.this);
            }

            @Override
            public Object getScreenOpeningData(ServerPlayer opener) {
                return new GuardMenuData(GuardEntity.this.getId());
            }
        });
    }

    public void setGearScreenOpen(boolean open) {
        this.gearScreenOpen = open;
    }

    // ---- Sounds ----

    @Override
    protected SoundEvent getAmbientSound() {
        return JacksRealGuards.GUARD_AMBIENT;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return JacksRealGuards.GUARD_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return JacksRealGuards.GUARD_DEATH;
    }
}
