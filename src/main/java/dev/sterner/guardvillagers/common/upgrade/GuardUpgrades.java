package dev.sterner.guardvillagers.common.upgrade;

import dev.sterner.guardvillagers.GuardVillagersConfig;
import dev.sterner.guardvillagers.common.entity.GuardEntity;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.Prediction;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.Level;

/**
 * Emerald upgrade shop rules, shared by the client screen (to show what's next and what it costs)
 * and the server (to check, charge and apply).
 *
 * Armour tiers: 0 = starting kit (leather / chainmail helmet), 1 = chainmail, 2 = iron, 3 = diamond.
 * The armour tier is the lowest tier among the four pieces; an upgrade raises every piece below the new tier.
 * Weapon tiers: sword guards go iron sword -> diamond sword -> diamond sword with Sharpness III;
 * crossbow guards go crossbow -> Quick Charge I -> Quick Charge II with Piercing II.
 * Replaced items are given back to the player.
 */
public final class GuardUpgrades {
    public static final int ARMOR = 0;
    public static final int WEAPON = 1;
    public static final int MAX_ARMOR_TIER = 3;
    public static final int MAX_WEAPON_TIER = 2;

    private static final EquipmentSlot[] ARMOR_SLOTS = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
    private static final int[] ARMOR_INVENTORY_INDEX = {0, 1, 2, 3};
    private static final int MAINHAND_INVENTORY_INDEX = 5;

    private static final Item[][] ARMOR_ITEMS = {
            {Items.CHAINMAIL_HELMET, Items.CHAINMAIL_CHESTPLATE, Items.CHAINMAIL_LEGGINGS, Items.CHAINMAIL_BOOTS},
            {Items.IRON_HELMET, Items.IRON_CHESTPLATE, Items.IRON_LEGGINGS, Items.IRON_BOOTS},
            {Items.DIAMOND_HELMET, Items.DIAMOND_CHESTPLATE, Items.DIAMOND_LEGGINGS, Items.DIAMOND_BOOTS},
    };

    private GuardUpgrades() {
    }

    public static boolean isRanged(GuardEntity guard) {
        return guard.getMainHandItem().getItem() instanceof CrossbowItem;
    }

    private static int pieceTier(ItemStack stack) {
        if (stack.isEmpty()) return 0;
        Item item = stack.getItem();
        for (int t = ARMOR_ITEMS.length - 1; t >= 0; t--) {
            for (Item tierItem : ARMOR_ITEMS[t]) {
                if (item == tierItem) return t + 1;
            }
        }
        if (item == Items.NETHERITE_HELMET || item == Items.NETHERITE_CHESTPLATE
                || item == Items.NETHERITE_LEGGINGS || item == Items.NETHERITE_BOOTS) {
            return MAX_ARMOR_TIER + 1;
        }
        // The chainmail helmet of the starting kit counts as tier 0 when the rest is leather,
        // because the armour tier is the lowest piece.
        return 0;
    }

    public static int armorTier(GuardEntity guard) {
        int tier = Integer.MAX_VALUE;
        for (EquipmentSlot slot : ARMOR_SLOTS) {
            tier = Math.min(tier, pieceTier(guard.getItemBySlot(slot)));
        }
        return Math.min(tier, MAX_ARMOR_TIER);
    }

    private static Holder<Enchantment> enchantment(Level level, ResourceKey<Enchantment> key) {
        return level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(key);
    }

    public static int weaponTier(GuardEntity guard) {
        ItemStack stack = guard.getMainHandItem();
        Level level = guard.level();
        if (stack.getItem() instanceof CrossbowItem) {
            int quickCharge = EnchantmentHelper.getItemEnchantmentLevel(enchantment(level, Enchantments.QUICK_CHARGE), stack);
            return Math.min(quickCharge, MAX_WEAPON_TIER);
        }
        boolean betterSword = stack.is(Items.DIAMOND_SWORD) || stack.is(Items.NETHERITE_SWORD);
        if (!betterSword) return 0;
        int sharpness = EnchantmentHelper.getItemEnchantmentLevel(enchantment(level, Enchantments.SHARPNESS), stack);
        return sharpness >= 3 ? 2 : 1;
    }

    public static int tier(GuardEntity guard, int kind) {
        return kind == ARMOR ? armorTier(guard) : weaponTier(guard);
    }

    public static int maxTier(int kind) {
        return kind == ARMOR ? MAX_ARMOR_TIER : MAX_WEAPON_TIER;
    }

    /** Cost in emeralds to reach {@code nextTier}, or -1 if there is no such tier. */
    public static int cost(int kind, int nextTier) {
        if (kind == ARMOR) {
            return switch (nextTier) {
                case 1 -> GuardVillagersConfig.armorUpgradeCostChainmail;
                case 2 -> GuardVillagersConfig.armorUpgradeCostIron;
                case 3 -> GuardVillagersConfig.armorUpgradeCostDiamond;
                default -> -1;
            };
        }
        return switch (nextTier) {
            case 1 -> GuardVillagersConfig.weaponUpgradeCostTier1;
            case 2 -> GuardVillagersConfig.weaponUpgradeCostTier2;
            default -> -1;
        };
    }

    /** Translation key naming a tier, for the screen. */
    public static String tierKey(GuardEntity guard, int kind, int tier) {
        if (kind == ARMOR) return "guardvillagers.upgrade.armor.tier" + tier;
        return (isRanged(guard) ? "guardvillagers.upgrade.crossbow.tier" : "guardvillagers.upgrade.sword.tier") + tier;
    }

    public static int countEmeralds(Player player) {
        int count = 0;
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            ItemStack stack = player.getInventory().getItem(i);
            if (stack.is(Items.EMERALD)) count += stack.getCount();
        }
        return count;
    }

    private static void takeEmeralds(Player player, int amount) {
        for (int i = 0; i < player.getInventory().getContainerSize() && amount > 0; i++) {
            ItemStack stack = player.getInventory().getItem(i);
            if (stack.is(Items.EMERALD)) {
                int take = Math.min(amount, stack.getCount());
                stack.shrink(take);
                amount -= take;
            }
        }
    }

    private static void giveBack(Player player, ItemStack stack) {
        if (stack.isEmpty()) return;
        if (!player.getInventory().add(stack)) {
            player.drop(stack, false, Prediction.SERVER_ONLY);
        }
    }

    private static void equip(GuardEntity guard, EquipmentSlot slot, int inventoryIndex, ItemStack stack, Player player) {
        ItemStack old = guard.guardInventory.getItem(inventoryIndex);
        guard.guardInventory.setItem(inventoryIndex, stack.copy());
        guard.setItemSlot(slot, stack);
        giveBack(player, old.copy());
    }

    /** Server side: checks, charges and applies one upgrade. Returns the message to show the player. */
    public static Component tryUpgrade(GuardEntity guard, Player player, int kind) {
        if (!GuardVillagersConfig.upgradeShopEnabled) {
            return Component.translatable("guardvillagers.upgrade.disabled");
        }
        int current = tier(guard, kind);
        int next = current + 1;
        int cost = cost(kind, next);
        if (current >= maxTier(kind) || cost < 0) {
            return Component.translatable("guardvillagers.upgrade.max");
        }
        boolean free = player.getAbilities().instabuild;
        if (!free && countEmeralds(player) < cost) {
            return Component.translatable("guardvillagers.upgrade.not_enough", cost);
        }
        if (!free) takeEmeralds(player, cost);

        if (kind == ARMOR) {
            for (int i = 0; i < ARMOR_SLOTS.length; i++) {
                if (pieceTier(guard.getItemBySlot(ARMOR_SLOTS[i])) < next) {
                    equip(guard, ARMOR_SLOTS[i], ARMOR_INVENTORY_INDEX[i], new ItemStack(ARMOR_ITEMS[next - 1][i]), player);
                }
            }
        } else {
            Level level = guard.level();
            ItemStack weapon;
            if (isRanged(guard)) {
                weapon = new ItemStack(Items.CROSSBOW);
                weapon.enchant(enchantment(level, Enchantments.QUICK_CHARGE), next);
                if (next >= 2) weapon.enchant(enchantment(level, Enchantments.PIERCING), 2);
            } else {
                weapon = new ItemStack(Items.DIAMOND_SWORD);
                if (next >= 2) weapon.enchant(enchantment(level, Enchantments.SHARPNESS), 3);
            }
            equip(guard, EquipmentSlot.MAINHAND, MAINHAND_INVENTORY_INDEX, weapon, player);
        }
        return Component.translatable("guardvillagers.upgrade.done", Component.translatable(tierKey(guard, kind, tier(guard, kind))));
    }
}
