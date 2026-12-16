package io.github.thejackknife.jacksrealguards;

import io.github.thejackknife.jacksrealguards.client.GuardRenderer;
import io.github.thejackknife.jacksrealguards.client.GuardScreen;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.ModelLayerRegistry;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.player.PlayerModel;

public class JacksRealGuardsClient implements ClientModInitializer {
    /** The guard body: the player's shape (wide arms), baked under the mod's own name. */
    public static final ModelLayerLocation GUARD_LAYER = new ModelLayerLocation(JacksRealGuards.id("guard_steve"), "main");

    @Override
    public void onInitializeClient() {
        ModelLayerRegistry.registerModelLayer(GUARD_LAYER,
                () -> LayerDefinition.create(PlayerModel.createMesh(CubeDeformation.NONE, false), 64, 64));
        EntityRendererRegistry.register(JacksRealGuards.GUARD, GuardRenderer::new);
        MenuScreens.register(JacksRealGuards.GUARD_MENU, GuardScreen::new);
    }
}
