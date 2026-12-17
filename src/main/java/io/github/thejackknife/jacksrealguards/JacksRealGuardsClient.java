package io.github.thejackknife.jacksrealguards;

import io.github.thejackknife.jacksrealguards.client.GuardRenderer;
import io.github.thejackknife.jacksrealguards.client.GuardScreen;
import net.fabricmc.api.ClientModInitializer;
import io.github.thejackknife.jacksrealguards.menu.GuardMenu;
import net.fabricmc.fabric.api.client.rendering.v1.ModelLayerRegistry;
import net.minecraft.client.core.registries.BuiltInClientRegistries;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.client.renderer.entity.EntityRenderers;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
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
        // 26.4: entity renderers and menu screens are client registries. Fabric keeps them open until
        // client mod initialisation has finished, so registering here is fine.
        EntityRenderers.register(BuiltInClientRegistries.ENTITY_RENDERER, JacksRealGuards.GUARD, GuardRenderer::new);
        MenuScreens.ScreenConstructor<GuardMenu, GuardScreen> guardScreen = GuardScreen::new;
        Registry.register(BuiltInClientRegistries.MENU_SCREEN, BuiltInRegistries.MENU.getKey(JacksRealGuards.GUARD_MENU), guardScreen);
    }
}
