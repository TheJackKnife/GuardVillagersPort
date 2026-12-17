package io.github.thejackknife.jacksrealguards.client;

import io.github.thejackknife.jacksrealguards.JacksRealGuards;
import io.github.thejackknife.jacksrealguards.entity.GuardEntity;
import io.github.thejackknife.jacksrealguards.menu.GuardMenu;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.social.EntityPortraitWidget;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;

/** Gear screen: the guard on the left, its health and armour on the right, gear slots around it. */
public class GuardScreen extends AbstractContainerScreen<GuardMenu> {
    private static final Identifier BACKGROUND = JacksRealGuards.id("textures/gui/inventory.png");
    private static final Identifier HEART_EMPTY = Identifier.withDefaultNamespace("hud/heart/container");
    private static final Identifier HEART_FULL = Identifier.withDefaultNamespace("hud/heart/full");
    private static final Identifier HEART_HALF = Identifier.withDefaultNamespace("hud/heart/half");
    private static final Identifier ARMOUR_EMPTY = Identifier.withDefaultNamespace("hud/armor_empty");
    private static final Identifier ARMOUR_FULL = Identifier.withDefaultNamespace("hud/armor_full");
    private static final Identifier ARMOUR_HALF = Identifier.withDefaultNamespace("hud/armor_half");
    private static final int STATS_X = 80;

    public GuardScreen(GuardMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        this.titleLabelX = STATS_X;
    }

    // 26.4: the extract methods take only the graphics extractor, which carries the mouse position itself.
    @Override
    public void extractBackground(GuiGraphicsExtractor graphics) {
        super.extractBackground(graphics);
        int left = this.leftPos;
        int top = this.topPos;
        graphics.blit(GuiPipeline.TEXTURED, BACKGROUND, left, top, 0.0F, 0.0F, this.imageWidth, this.imageHeight, 256, 256);
        GuardEntity guard = this.menu.getGuard();
        if (guard != null) {
            EntityPortraitWidget.extractEntityInInventoryFollowsMouse(graphics, left + 26, top + 8, left + 76, top + 80,
                    30.0F, 0.0625F, guard);
        }
    }

    @Override
    protected void extractLabels(GuiGraphicsExtractor graphics) {
        super.extractLabels(graphics);
        GuardEntity guard = this.menu.getGuard();
        if (guard == null) return;
        // Ten hearts always mean full health, however much health guards are set to have.
        drawBar(graphics, 20, Mth.ceil(guard.getHealth() / guard.getMaxHealth() * 20.0F), HEART_EMPTY, HEART_FULL, HEART_HALF);
        drawBar(graphics, 30, guard.getArmorValue(), ARMOUR_EMPTY, ARMOUR_FULL, ARMOUR_HALF);
    }

    private static void drawBar(GuiGraphicsExtractor graphics, int y, int points, Identifier empty, Identifier full, Identifier half) {
        for (int i = 0; i < 10; i++) {
            int x = STATS_X + i * 8;
            graphics.blitSprite(GuiPipeline.TEXTURED, empty, x, y, 9, 9);
            int left = points - i * 2;
            if (left >= 2) graphics.blitSprite(GuiPipeline.TEXTURED, full, x, y, 9, 9);
            else if (left == 1) graphics.blitSprite(GuiPipeline.TEXTURED, half, x, y, 9, 9);
        }
    }
}
