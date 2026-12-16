package io.github.thejackknife.jacksrealguards.entity;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.village.poi.PoiManager;
import net.minecraft.world.entity.ai.village.poi.PoiTypes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.tags.BlockTags;

import java.util.EnumSet;
import java.util.Optional;

/**
 * When a guard has nothing to fight and any of its gear is below half durability, it walks to an
 * anvil (or, if there's none close by, a smith's workstation: blast furnace, grindstone or smithing
 * table), works on it for 3 seconds and comes away with its gear fully repaired. Guards carry iron,
 * so everything up to iron is free; diamond and netherite gear uses diamonds from the guard's
 * diamond slot, one per quarter of durability, as at a player's anvil. The
 * anvil isn't damaged. Gear is checked every 5 seconds; a guard looks for a station at most once a minute.
 */
public class GuardRepairGearGoal extends Goal {
    private static final int CHECK_EVERY_TICKS = 100;
    private static final int SEARCH_COOLDOWN_TICKS = 1200;
    private static final int WORK_TICKS = 60;
    private static final int GIVE_UP_TICKS = 400;
    private static final int ANVIL_RANGE = 12;
    private static final int STATION_RANGE = 32;
    private static final double AT_STATION_SQR = 2.5 * 2.5;

    private final GuardEntity guard;
    private BlockPos station;
    private long nextSearchTime;
    private int ticks;
    private int workTicks;

    public GuardRepairGearGoal(GuardEntity guard) {
        this.guard = guard;
        this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    private static boolean needsDiamonds(ItemStack stack) {
        return stack.isValidRepairItem(new ItemStack(Items.DIAMOND)) || stack.isValidRepairItem(new ItemStack(Items.NETHERITE_INGOT));
    }

    /**
     * Guards carry iron, so anything up to iron is fixed for free. Diamond and netherite gear
     * needs diamonds from the guard's diamond slot.
     */
    private boolean canFix(ItemStack stack) {
        return stack.isDamaged() && (!needsDiamonds(stack) || !this.guard.getDiamonds().isEmpty());
    }

    private boolean gearWorn() {
        for (EquipmentSlot slot : EquipmentSlot.values()) {
            ItemStack stack = this.guard.getItemBySlot(slot);
            if (this.canFix(stack) && stack.getDamageValue() * 2 >= stack.getMaxDamage()) return true;
        }
        return false;
    }

    @Override
    public boolean canUse() {
        if (this.guard.getTarget() != null || this.guard.tickCount % CHECK_EVERY_TICKS != 0) return false;
        if (!(this.guard.level() instanceof ServerLevel level) || level.getGameTime() < this.nextSearchTime) return false;
        if (!this.gearWorn()) return false;
        this.nextSearchTime = level.getGameTime() + SEARCH_COOLDOWN_TICKS;
        this.station = this.findAnvil(level).or(() -> level.getPoiManager().findClosest(
                type -> type.is(PoiTypes.ARMORER) || type.is(PoiTypes.WEAPONSMITH) || type.is(PoiTypes.TOOLSMITH),
                this.guard.blockPosition(), STATION_RANGE, PoiManager.Occupancy.ANY)).orElse(null);
        return this.station != null;
    }

    /** Anvils aren't tracked by the game, so look in a small box around the guard. */
    private Optional<BlockPos> findAnvil(ServerLevel level) {
        BlockPos centre = this.guard.blockPosition();
        BlockPos best = null;
        double bestSqr = Double.MAX_VALUE;
        for (BlockPos pos : BlockPos.betweenClosed(centre.offset(-ANVIL_RANGE, -3, -ANVIL_RANGE), centre.offset(ANVIL_RANGE, 3, ANVIL_RANGE))) {
            if (level.getBlockState(pos).is(BlockTags.ANVIL)) {
                double d = pos.distSqr(centre);
                if (d < bestSqr) {
                    bestSqr = d;
                    best = pos.immutable();
                }
            }
        }
        return Optional.ofNullable(best);
    }

    @Override
    public boolean canContinueToUse() {
        return this.station != null && this.guard.getTarget() == null && this.ticks < GIVE_UP_TICKS;
    }

    @Override
    public void start() {
        this.ticks = 0;
        this.workTicks = 0;
        this.walk();
    }

    @Override
    public void tick() {
        this.ticks++;
        this.guard.getLookControl().setLookAt(this.station.getX() + 0.5, this.station.getY() + 0.5, this.station.getZ() + 0.5);
        if (this.guard.blockPosition().distSqr(this.station) > AT_STATION_SQR) {
            if (this.guard.getNavigation().isDone() || this.ticks % 20 == 0) this.walk();
            return;
        }
        this.guard.getNavigation().stop();
        if (++this.workTicks % 20 == 0) {
            this.guard.swingForAttack(InteractionHand.MAIN_HAND);
            this.guard.playSound(SoundEvents.ANVIL_USE, 0.4F, 0.9F + this.guard.getRandom().nextFloat() * 0.2F);
        }
        if (this.workTicks >= WORK_TICKS) {
            for (EquipmentSlot slot : EquipmentSlot.values()) {
                ItemStack stack = this.guard.getItemBySlot(slot);
                if (!this.canFix(stack)) continue;
                if (!needsDiamonds(stack)) {
                    stack.setDamageValue(0);
                    continue;
                }
                // Like a player's anvil: each diamond restores a quarter of the item's durability.
                ItemStack diamonds = this.guard.getDiamonds();
                int quarter = Math.max(1, stack.getMaxDamage() / 4);
                while (stack.isDamaged() && !diamonds.isEmpty()) {
                    stack.setDamageValue(Math.max(0, stack.getDamageValue() - quarter));
                    diamonds.shrink(1);
                }
                this.guard.setDiamonds(diamonds);
            }
            this.station = null;
        }
    }

    @Override
    public void stop() {
        this.station = null;
        this.guard.getNavigation().stop();
    }

    private void walk() {
        this.guard.getNavigation().moveTo(this.station.getX() + 0.5, this.station.getY(), this.station.getZ() + 0.5, 0.7);
    }
}
