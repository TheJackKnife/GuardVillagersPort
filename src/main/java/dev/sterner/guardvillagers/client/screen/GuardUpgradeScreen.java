package dev.sterner.guardvillagers.client.screen;

import dev.sterner.guardvillagers.common.entity.GuardEntity;
import dev.sterner.guardvillagers.common.network.GuardUpgradePacket;
import dev.sterner.guardvillagers.common.upgrade.GuardUpgrades;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.StringWidget;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;

/** Emerald upgrade shop for one guard: buttons for the next armour and weapon tier. */
public class GuardUpgradeScreen extends Screen {
    private static final int BUTTON_WIDTH = 260;

    private final GuardEntity guard;
    private int shownArmor = -1;
    private int shownWeapon = -1;
    private int shownEmeralds = -1;

    public GuardUpgradeScreen(GuardEntity guard) {
        super(Component.translatable("guardvillagers.upgrade.title", guard.getDisplayName()));
        this.guard = guard;
    }

    @Override
    protected void init() {
        Player player = Minecraft.getInstance().player;
        int emeralds = player == null ? 0 : GuardUpgrades.countEmeralds(player);
        boolean free = player != null && player.getAbilities().instabuild;
        this.shownArmor = GuardUpgrades.armorTier(this.guard);
        this.shownWeapon = GuardUpgrades.weaponTier(this.guard);
        this.shownEmeralds = emeralds;

        int x = (this.width - BUTTON_WIDTH) / 2;
        int y = this.height / 2 - 50;
        this.addRenderableWidget(new StringWidget(x, y, BUTTON_WIDTH, 12, this.title, this.font));
        this.addRenderableWidget(new StringWidget(x, y + 14, BUTTON_WIDTH, 12,
                Component.translatable("guardvillagers.upgrade.wallet", emeralds), this.font));
        this.addRenderableWidget(upgradeButton(GuardUpgrades.ARMOR, x, y + 34, emeralds, free));
        this.addRenderableWidget(upgradeButton(GuardUpgrades.WEAPON, x, y + 58, emeralds, free));
        this.addRenderableWidget(Button.builder(Component.translatable("gui.done"), b -> this.onClose())
                .bounds(x + BUTTON_WIDTH / 4, y + 88, BUTTON_WIDTH / 2, 20).build());
    }

    private Button upgradeButton(int kind, int x, int y, int emeralds, boolean free) {
        int current = GuardUpgrades.tier(this.guard, kind);
        String kindKey = kind == GuardUpgrades.ARMOR ? "guardvillagers.upgrade.armor" : "guardvillagers.upgrade.weapon";
        Component currentName = Component.translatable(GuardUpgrades.tierKey(this.guard, kind, current));
        Button button;
        if (current >= GuardUpgrades.maxTier(kind)) {
            button = Button.builder(Component.translatable(kindKey + ".maxed", currentName), b -> {})
                    .bounds(x, y, BUTTON_WIDTH, 20).build();
            button.active = false;
            return button;
        }
        int cost = GuardUpgrades.cost(kind, current + 1);
        Component nextName = Component.translatable(GuardUpgrades.tierKey(this.guard, kind, current + 1));
        button = Button.builder(Component.translatable(kindKey + ".next", currentName, nextName, cost),
                        b -> ClientPlayNetworking.send(new GuardUpgradePacket(this.guard.getId(), kind)))
                .bounds(x, y, BUTTON_WIDTH, 20)
                .tooltip(Tooltip.create(Component.translatable("guardvillagers.upgrade.tooltip")))
                .build();
        button.active = free || emeralds >= cost;
        return button;
    }

    @Override
    public void tick() {
        super.tick();
        Player player = Minecraft.getInstance().player;
        if (!this.guard.isAlive() || player == null || player.distanceToSqr(this.guard) > 64.0D) {
            this.onClose();
            return;
        }
        // Refresh after an upgrade goes through, or when the player's emeralds change.
        if (GuardUpgrades.armorTier(this.guard) != this.shownArmor
                || GuardUpgrades.weaponTier(this.guard) != this.shownWeapon
                || GuardUpgrades.countEmeralds(player) != this.shownEmeralds) {
            this.rebuildWidgets();
        }
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
