package dev.sterner.guardvillagers.client.model;

import dev.sterner.guardvillagers.common.entity.GuardEntity;
import net.minecraft.client.model.*;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUseAnimation;
import net.minecraft.world.item.ProjectileWeaponItem;

public class GuardVillagerModel extends HumanoidModel<GuardBipedRenderState> {
    public ModelPart Nose = this.head.getChild("nose");
    public ModelPart quiver = this.body.getChild("quiver");
    public ModelPart ArmLShoulderPad = this.rightArm.getChild("shoulderPad_left");
    public ModelPart ArmRShoulderPad = this.leftArm.getChild("shoulderPad_right");

    public GuardVillagerModel(ModelPart part) {
        super(part);
        this.setRotateAngle(quiver, 0.0F, 0.0F, 0.2617993877991494F);
        this.setRotateAngle(ArmLShoulderPad, 0.0F, 0.0F, -0.3490658503988659F);
        this.setRotateAngle(ArmRShoulderPad, 0.0F, 0.0F, 0.3490658503988659F);
    }

    /**
     * Vanilla villager geometry and UVs (64x64 villager textures), with the two arms split
     * apart like the zombie villager so guards can hold weapons and wear armour.
     * Each arm is the vanilla 4x8 sleeve plus a 4x4 hand taken from the villager's hands region.
     */
    public static LayerDefinition createBodyLayer() {
        MeshDefinition meshdefinition = HumanoidModel.createMesh(CubeDeformation.NONE, 0.0F);
        PartDefinition root = meshdefinition.getRoot();
        PartDefinition head = root.addOrReplaceChild("head", CubeListBuilder.create().texOffs(0, 0)
                .addBox(-4.0F, -10.0F, -4.0F, 8, 10, 8), PartPose.ZERO);
        PartDefinition hat = head.addOrReplaceChild("hat", CubeListBuilder.create().texOffs(32, 0)
                .addBox(-4.0F, -10.0F, -4.0F, 8, 10, 8, new CubeDeformation(0.51F)), PartPose.ZERO);
        hat.addOrReplaceChild("hat_rim", CubeListBuilder.create().texOffs(30, 47)
                .addBox(-8.0F, -8.0F, -6.0F, 16, 16, 1), PartPose.rotation((float) (-Math.PI / 2), 0.0F, 0.0F));
        head.addOrReplaceChild("nose", CubeListBuilder.create().texOffs(24, 0)
                .addBox(-1.0F, -1.0F, -6.0F, 2, 4, 2), PartPose.offset(0.0F, -2.0F, 0.0F));
        PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create().texOffs(16, 20)
                .addBox(-4.0F, 0.0F, -3.0F, 8, 12, 6)
                .texOffs(0, 38).addBox(-4.0F, 0.0F, -3.0F, 8, 20, 6, new CubeDeformation(0.05F)), PartPose.ZERO);
        body.addOrReplaceChild("quiver", CubeListBuilder.create(), PartPose.ZERO);
        PartDefinition rightArm = root.addOrReplaceChild("right_arm", CubeListBuilder.create()
                .texOffs(44, 22).addBox(-3.0F, -2.0F, -2.0F, 4, 8, 4)
                .texOffs(40, 38).addBox(-3.0F, 6.0F, -2.0F, 4, 4, 4), PartPose.offset(-5.0F, 2.0F, 0.0F));
        PartDefinition leftArm = root.addOrReplaceChild("left_arm", CubeListBuilder.create()
                .texOffs(44, 22).mirror().addBox(-1.0F, -2.0F, -2.0F, 4, 8, 4)
                .texOffs(40, 38).mirror().addBox(-1.0F, 6.0F, -2.0F, 4, 4, 4), PartPose.offset(5.0F, 2.0F, 0.0F));
        rightArm.addOrReplaceChild("shoulderPad_left", CubeListBuilder.create(), PartPose.ZERO);
        leftArm.addOrReplaceChild("shoulderPad_right", CubeListBuilder.create(), PartPose.ZERO);
        root.addOrReplaceChild("right_leg", CubeListBuilder.create().texOffs(0, 22)
                .addBox(-2.0F, 0.0F, -2.0F, 4, 12, 4), PartPose.offset(-2.0F, 12.0F, 0.0F));
        root.addOrReplaceChild("left_leg", CubeListBuilder.create().texOffs(0, 22).mirror()
                .addBox(-2.0F, 0.0F, -2.0F, 4, 12, 4), PartPose.offset(2.0F, 12.0F, 0.0F));
        return LayerDefinition.create(meshdefinition, 64, 64);
    }

    public void setRotateAngle(ModelPart ModelRenderer, float x, float y, float z) {
        ModelRenderer.xRot = x;
        ModelRenderer.yRot = y;
        ModelRenderer.zRot = z;
    }

    @Override
    public void setupAnim(GuardBipedRenderState state) {
        super.setupAnim(state);
        ItemStack itemstack = state.getStackInHand(InteractionHand.MAIN_HAND);
        boolean isHoldingShootable = itemstack.getItem() instanceof ProjectileWeaponItem;
        this.quiver.visible = isHoldingShootable;
        boolean hasChestplate = !state.chestEquipment.isEmpty();
        this.ArmLShoulderPad.visible = !hasChestplate;
        this.ArmRShoulderPad.visible = !hasChestplate;
        if (state.kickTicks > 0) {
            float f1 = 1.0F - (float) Mth.abs(10 - 2 * state.kickTicks) / 10.0F;
            this.rightLeg.xRot = Mth.lerp(f1, this.rightLeg.xRot, -1.40F);
        }
        var ageInTicks = state.ageInTicks;
        if (state.mainArm == HumanoidArm.RIGHT) {
            this.eatingAnimationRightHand(InteractionHand.MAIN_HAND, state, ageInTicks);
            this.eatingAnimationLeftHand(InteractionHand.OFF_HAND, state, ageInTicks);
        } else {
            this.eatingAnimationRightHand(InteractionHand.OFF_HAND, state, ageInTicks);
            this.eatingAnimationLeftHand(InteractionHand.MAIN_HAND, state, ageInTicks);
        }
    }

    public void eatingAnimationRightHand(InteractionHand hand, GuardBipedRenderState state, float ageInTicks) {
        ItemStack itemstack = state.getStackInHand(hand);
        boolean drinkingoreating = itemstack.getUseAnimation() == ItemUseAnimation.EAT || itemstack.getUseAnimation() == ItemUseAnimation.DRINK;
        if (state.isEating && drinkingoreating || state.itemUseTimeLeft > 0 && drinkingoreating && state.useItemHand == hand) {
            this.rightArm.yRot = -0.5F;
            this.rightArm.xRot = -1.3F;
            this.rightArm.zRot = Mth.cos(ageInTicks) * 0.1F;
            this.head.xRot = Mth.cos(ageInTicks) * 0.2F;
            this.head.yRot = 0.0F;
            // the hat is a child of the head, so it follows the head without copying its pose
        }
    }

    public void eatingAnimationLeftHand(InteractionHand hand, GuardBipedRenderState state, float ageInTicks) {
        ItemStack itemstack = state.getStackInHand(hand);
        boolean drinkingoreating = itemstack.getUseAnimation() == ItemUseAnimation.EAT
                || itemstack.getUseAnimation() == ItemUseAnimation.DRINK;
        if (state.isEating && drinkingoreating
                || state.itemUseTimeLeft > 0 && drinkingoreating && state.useItemHand == hand) {
            this.leftArm.yRot = 0.5F;
            this.leftArm.xRot = -1.3F;
            this.leftArm.zRot = Mth.cos(ageInTicks) * 0.1F;
            this.head.xRot = Mth.cos(ageInTicks) * 0.2F;
            this.head.yRot = 0.0F;
            // the hat is a child of the head, so it follows the head without copying its pose
        }
    }


}