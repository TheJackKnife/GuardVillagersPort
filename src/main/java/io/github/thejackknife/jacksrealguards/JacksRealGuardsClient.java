package io.github.thejackknife.jacksrealguards;

import io.github.thejackknife.jacksrealguards.client.model.GuardArmorModel;
import io.github.thejackknife.jacksrealguards.client.model.GuardSteveModel;
import io.github.thejackknife.jacksrealguards.client.model.GuardVillagerModel;
import io.github.thejackknife.jacksrealguards.client.renderer.GuardRenderer;
import io.github.thejackknife.jacksrealguards.client.screen.GuardVillagerScreen;
import io.github.thejackknife.jacksrealguards.common.screenhandler.GuardVillagerScreenHandler;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.rendering.v1.ModelLayerRegistry;
import net.minecraft.client.core.registries.BuiltInClientRegistries;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.client.renderer.entity.EntityRenderers;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.client.model.geom.ModelLayerLocation;

import static io.github.thejackknife.jacksrealguards.JacksRealGuards.*;

public class JacksRealGuardsClient implements ClientModInitializer {

    public static ModelLayerLocation GUARD = new ModelLayerLocation(JacksRealGuards.id( "guard"), "main");
    public static ModelLayerLocation GUARD_HEAD = new ModelLayerLocation(JacksRealGuards.id( "guard_head"), "main");
    public static ModelLayerLocation GUARD_STEVE = new ModelLayerLocation(JacksRealGuards.id( "guard_steve"), "main");

    public static final ModelLayerLocation GUARD_ARMOR_OUTER_HEAD = new ModelLayerLocation(JacksRealGuards.id("guard_armor_outer_head"), "main");
    public static final ModelLayerLocation GUARD_ARMOR_OUTER_CHEST = new ModelLayerLocation(JacksRealGuards.id("guard_armor_outer_chest"), "main");
    public static final ModelLayerLocation GUARD_ARMOR_OUTER_FEET = new ModelLayerLocation(JacksRealGuards.id("guard_armor_outer_feet"), "main");
    public static final ModelLayerLocation GUARD_ARMOR_INNER_LEGS = new ModelLayerLocation(JacksRealGuards.id("guard_armor_inner_legs"), "main");

    @Override
    public void onInitializeClient() {
        // 26.4: menu screens and entity renderers are client registries now. Fabric keeps them
        // unfrozen until the client has finished initialising mods, so registering here is fine.
        MenuScreens.ScreenConstructor<GuardVillagerScreenHandler, GuardVillagerScreen> guardScreen = GuardVillagerScreen::new;
        Registry.register(BuiltInClientRegistries.MENU_SCREEN, BuiltInRegistries.MENU.getKey(GUARD_SCREEN_HANDLER), guardScreen);

        ModelLayerRegistry.registerModelLayer(GUARD, GuardVillagerModel::createBodyLayer);
        ModelLayerRegistry.registerModelLayer(GUARD_HEAD, GuardVillagerModel::createHeadLayer);
        ModelLayerRegistry.registerModelLayer(GUARD_STEVE, GuardSteveModel::createMesh);
        ModelLayerRegistry.registerModelLayer(GUARD_ARMOR_OUTER_HEAD, GuardArmorModel::createOuterArmorLayer);
        ModelLayerRegistry.registerModelLayer(GUARD_ARMOR_OUTER_CHEST, GuardArmorModel::createOuterArmorLayer);
        ModelLayerRegistry.registerModelLayer(GUARD_ARMOR_OUTER_FEET, GuardArmorModel::createOuterArmorLayer);
        ModelLayerRegistry.registerModelLayer(GUARD_ARMOR_INNER_LEGS, GuardArmorModel::createInnerArmorLayer);
        EntityRenderers.register(BuiltInClientRegistries.ENTITY_RENDERER, GUARD_VILLAGER, GuardRenderer::new);
    }
}
