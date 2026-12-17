package io.github.thejackknife.jacksrealguards.menu;

import io.github.thejackknife.jacksrealguards.JacksRealGuards;
import io.github.thejackknife.jacksrealguards.entity.GuardEntity;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.Identifier;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * The guard's gear screen: helmet, chestplate, leggings and boots down the left; weapon, off-hand
 * (shield), food and diamonds on the right; the player's inventory below.
 */
public class GuardMenu extends AbstractContainerMenu {
    /** Guard slots in menu order, with where they sit on the screen texture. */
    static final EquipmentSlot[] GEAR = {
            EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET,
            EquipmentSlot.MAINHAND, EquipmentSlot.OFFHAND};
    /** Menu index of the food slot, after the six equipment slots. */
    static final int FOOD_SLOT = GEAR.length;
    /** Menu index of the diamond slot (diamonds for repairing diamond and netherite gear). */
    static final int DIAMOND_SLOT = GEAR.length + 1;
    private static final int[][] SLOT_XY = {{8, 9}, {8, 26}, {8, 44}, {8, 62}, {77, 44}, {77, 62}, {95, 62}, {113, 62}};
    private static final Identifier[] EMPTY_ICONS = {
            InventoryMenu.EMPTY_ARMOR_SLOT_HELMET, InventoryMenu.EMPTY_ARMOR_SLOT_CHESTPLATE,
            InventoryMenu.EMPTY_ARMOR_SLOT_LEGGINGS, InventoryMenu.EMPTY_ARMOR_SLOT_BOOTS,
            null, InventoryMenu.EMPTY_ARMOR_SLOT_SHIELD, null, null};
    private static final int GEAR_SLOTS = GEAR.length + 2;
    private static final int PLAYER_SLOTS_END = GEAR_SLOTS + 36;

    private final GuardEntity guard;

    /** Client side: the guard is looked up from the id the server sent. */
    public GuardMenu(int containerId, Inventory playerInventory, GuardMenuData data) {
        this(containerId, playerInventory,
                playerInventory.player.level().getEntity(data.entityId()) instanceof GuardEntity g ? g : null,
                new SimpleContainer(GEAR_SLOTS));
    }

    /** Server side: the slots read and write the guard's own equipment. */
    public GuardMenu(int containerId, Inventory playerInventory, GuardEntity guard) {
        this(containerId, playerInventory, guard, new GuardGear(guard));
    }

    private GuardMenu(int containerId, Inventory playerInventory, GuardEntity guard, Container gear) {
        super(JacksRealGuards.GUARD_MENU, containerId);
        this.guard = guard;
        for (int i = 0; i < GEAR_SLOTS; i++) {
            this.addSlot(new GearSlot(gear, i, SLOT_XY[i][0], SLOT_XY[i][1]));
        }
        for (int row = 0; row < 3; row++) {
            for (int column = 0; column < 9; column++) {
                this.addSlot(new Slot(playerInventory, 9 + row * 9 + column, 8 + column * 18, 84 + row * 18, Slot.Section.INVENTORY));
            }
        }
        for (int column = 0; column < 9; column++) {
            this.addSlot(new Slot(playerInventory, column, 8 + column * 18, 142, Slot.Section.HOTBAR));
        }
    }

    public GuardEntity getGuard() {
        return this.guard;
    }

    @Override
    public boolean stillValid(Player player) {
        return this.guard != null && this.guard.isAlive() && player.distanceToSqr(this.guard) < 64.0;
    }

    @Override
    public void removed(Player player) {
        super.removed(player);
        if (this.guard != null && !player.level().isClientSide()) this.guard.setGearScreenOpen(false);
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = this.slots.get(index);
        if (!slot.hasItem()) return ItemStack.EMPTY;
        ItemStack stack = slot.getItem();
        ItemStack original = stack.copy();

        if (index < GEAR_SLOTS) {
            // Guard -> player.
            if (!this.moveItemStackTo(stack, GEAR_SLOTS, PLAYER_SLOTS_END, true)) return ItemStack.EMPTY;
        } else if (!this.moveToGuard(stack)) {
            // Nothing on the guard takes it: swap between the main inventory and the hotbar.
            int hotbarStart = GEAR_SLOTS + 27;
            boolean moved = index < hotbarStart
                    ? this.moveItemStackTo(stack, hotbarStart, PLAYER_SLOTS_END, false)
                    : this.moveItemStackTo(stack, GEAR_SLOTS, hotbarStart, false);
            if (!moved) return ItemStack.EMPTY;
        }

        if (stack.isEmpty()) slot.setByPlayer(ItemStack.EMPTY);
        else slot.setChanged();
        if (stack.getCount() == original.getCount()) return ItemStack.EMPTY;
        slot.onTake(player, stack);
        return original;
    }

    /** Food goes to the food slot, armour to its own slot, anything else to an empty hand. */
    private boolean moveToGuard(ItemStack stack) {
        if (this.slots.get(FOOD_SLOT).mayPlace(stack)) return this.moveItemStackTo(stack, FOOD_SLOT, FOOD_SLOT + 1, false);
        if (this.slots.get(DIAMOND_SLOT).mayPlace(stack)) return this.moveItemStackTo(stack, DIAMOND_SLOT, DIAMOND_SLOT + 1, false);
        for (int i = 0; i < GEAR.length; i++) {
            Slot gearSlot = this.slots.get(i);
            if (!gearSlot.hasItem() && gearSlot.mayPlace(stack)) {
                return this.moveItemStackTo(stack, i, i + 1, false);
            }
        }
        return false;
    }

    private class GearSlot extends Slot {
        /** null for the food slot. */
        private final EquipmentSlot equipmentSlot;

        GearSlot(Container gear, int index, int x, int y) {
            super(gear, index, x, y, Slot.Section.EQUIPMENT);
            this.equipmentSlot = index < GEAR.length ? GEAR[index] : null;
        }

        @Override
        public boolean mayPlace(ItemStack stack) {
            if (this.getContainerSlot() == DIAMOND_SLOT) return stack.is(Items.DIAMOND);
            if (this.equipmentSlot == null) return stack.has(DataComponents.FOOD);
            if (!this.equipmentSlot.isArmor()) return true;
            return GuardMenu.this.guard != null && GuardMenu.this.guard.getEquipmentSlotForItem(stack) == this.equipmentSlot;
        }

        @Override
        public int getMaxStackSize() {
            return this.equipmentSlot != null && this.equipmentSlot.isArmor() ? 1 : super.getMaxStackSize();
        }

        @Override
        public Identifier getNoItemIcon() {
            return EMPTY_ICONS[this.getContainerSlot()];
        }
    }

    /** Mirrors the guard's six equipment slots and its food; every change is written straight back to the guard. */
    private static class GuardGear extends SimpleContainer {
        private final GuardEntity guard;
        private boolean filled;

        GuardGear(GuardEntity guard) {
            super(GEAR_SLOTS);
            this.guard = guard;
            for (int i = 0; i < GEAR.length; i++) {
                this.setItem(i, guard.getItemBySlot(GEAR[i]));
            }
            this.setItem(FOOD_SLOT, guard.getFood());
            this.setItem(DIAMOND_SLOT, guard.getDiamonds());
            this.filled = true;
        }

        @Override
        public void setChanged() {
            super.setChanged();
            if (!this.filled) return;
            for (int i = 0; i < GEAR.length; i++) {
                this.guard.setItemSlot(GEAR[i], this.getItem(i));
            }
            this.guard.setFood(this.getItem(FOOD_SLOT));
            this.guard.setDiamonds(this.getItem(DIAMOND_SLOT));
        }
    }
}
