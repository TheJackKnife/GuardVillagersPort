package io.github.thejackknife.jacksrealguards;

import io.github.thejackknife.jacksrealguards.client.model.GuardArmorModel;
import io.github.thejackknife.jacksrealguards.client.model.GuardSteveModel;
import io.github.thejackknife.jacksrealguards.client.model.GuardVillagerModel;
import io.github.thejackknife.jacksrealguards.client.renderer.GuardRenderer;
import io.github.thejackknife.jacksrealguards.client.screen.GuardVillagerScreen;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.ModelLayerRegistry;
import net.minecraft.client.gui.screens.MenuScreens;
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
        MenuScreens.register(GUARD_SCREEN_HANDLER, GuardVillagerScreen::new);

        ModelLayerRegistry.registerModelLayer(GUARD, GuardVillagerModel::createBodyLayer);
        ModelLayerRegistry.registerModelLayer(GUARD_HEAD, GuardVillagerModel::createHeadLayer);
        ModelLayerRegistry.registerModelLayer(GUARD_STEVE, GuardSteveModel::createMesh);
        ModelLayerRegistry.registerModelLayer(GUARD_ARMOR_OUTER_HEAD, GuardArmorModel::createOuterArmorLayer);
        ModelLayerRegistry.registerModelLayer(GUARD_ARMOR_OUTER_CHEST, GuardArmorModel::createOuterArmorLayer);
        ModelLayerRegistry.registerModelLayer(GUARD_ARMOR_OUTER_FEET, GuardArmorModel::createOuterArmorLayer);
        ModelLayerRegistry.registerModelLayer(GUARD_ARMOR_INNER_LEGS, GuardArmorModel::createInnerArmorLayer);
        EntityRendererRegistry.register(GUARD_VILLAGER, GuardRenderer::new);
    }
}
