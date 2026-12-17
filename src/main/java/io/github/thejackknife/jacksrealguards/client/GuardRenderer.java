package io.github.thejackknife.jacksrealguards.client;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.thejackknife.jacksrealguards.JacksRealGuards;
import io.github.thejackknife.jacksrealguards.JacksRealGuardsClient;
import io.github.thejackknife.jacksrealguards.entity.GuardEntity;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.entity.ArmorModelSet;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.client.renderer.entity.layers.HumanoidArmorLayer;
import net.minecraft.resources.Identifier;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.ItemStack;

/** Draws guards with the player's body shape, a biome skin, armour and held items. */
public class GuardRenderer extends HumanoidMobRenderer<GuardEntity, GuardRenderState, HumanoidModel<GuardRenderState>> {
    private static final Identifier[] SKINS = new Identifier[7];

    static {
        for (int i = 0; i < SKINS.length; i++) {
            SKINS[i] = JacksRealGuards.id("textures/entity/guard/guard_steve_" + i + ".png");
        }
    }

    public GuardRenderer(EntityRendererProvider.Context context) {
        super(context, new HumanoidModel<>(context.bakeLayer(JacksRealGuardsClient.GUARD_LAYER)), 0.5F);
        ArmorModelSet<HumanoidModel<GuardRenderState>> armour = ArmorModelSet.bake(
                ModelLayers.PLAYER_ARMOR, context.getModelSet(), part -> new HumanoidModel<GuardRenderState>(part));
        this.addLayer(new HumanoidArmorLayer(this, armour, armour, context.getEquipmentRenderer()));
    }

    @Override
    public GuardRenderState createRenderState() {
        return new GuardRenderState();
    }

    @Override
    public void extractRenderState(GuardEntity guard, GuardRenderState state, float partialTick) {
        super.extractRenderState(guard, state, partialTick);
        state.variant = guard.getVariant();
        state.mainArm = guard.getMainArm();
        HumanoidModel.ArmPose mainPose = pose(guard, InteractionHand.MAIN_HAND);
        HumanoidModel.ArmPose offPose = pose(guard, InteractionHand.OFF_HAND);
        state.rightArmPose = state.mainArm == HumanoidArm.RIGHT ? mainPose : offPose;
        state.leftArmPose = state.mainArm == HumanoidArm.RIGHT ? offPose : mainPose;
    }

    /** Crossbows are raised while loading and held up while fighting; anything else is just held. */
    private static HumanoidModel.ArmPose pose(GuardEntity guard, InteractionHand hand) {
        ItemStack stack = guard.getItemInHand(hand);
        if (stack.isEmpty()) return HumanoidModel.ArmPose.EMPTY;
        if (stack.getItem() instanceof CrossbowItem) {
            if (guard.isUsingItem() && guard.getUsedItemHand() == hand) return HumanoidModel.ArmPose.CROSSBOW_CHARGE;
            if (guard.isAggressive() || CrossbowItem.isCharged(stack)) return HumanoidModel.ArmPose.CROSSBOW_HOLD;
        }
        return HumanoidModel.ArmPose.ITEM;
    }

    /** Same size as a player. */
    @Override
    protected void scale(GuardRenderState state, PoseStack poseStack) {
        poseStack.scale(0.9375F, 0.9375F, 0.9375F);
    }

    @Override
    public Identifier getTextureLocation(GuardRenderState state) {
        return SKINS[state.variant >= 0 && state.variant < SKINS.length ? state.variant : 0];
    }
}
