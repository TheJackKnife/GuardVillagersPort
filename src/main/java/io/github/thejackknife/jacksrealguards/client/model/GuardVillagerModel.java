package io.github.thejackknife.jacksrealguards.client.model;

import io.github.thejackknife.jacksrealguards.common.entity.GuardEntity;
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

    public static LayerDefinition createBodyLayer() {
        MeshDefinition meshdefinition = HumanoidModel.createMesh(CubeDeformation.NONE, 0.0F);
        PartDefinition partdefinition = meshdefinition.getRoot();
        PartDefinition torso = partdefinition.addOrReplaceChild("body", CubeListBuilder.create().texOffs(52, 50)
                .addBox(-4.0F, 0.0F, -2.0F, 8, 12, 4, new CubeDeformation(0.25F)), PartPose.offset(0.0F, 0.0F, 0.0F));
        // The head is drawn by GuardVillagerHeadLayer with the vanilla villager head and skin,
        // so the head, nose and hat here carry no cubes (the parts stay for posing).
        PartDefinition head = partdefinition.addOrReplaceChild("head", CubeListBuilder.create(), PartPose.offset(0.0F, 1.0F, 0.0F));
        PartDefinition rightArm = partdefinition.addOrReplaceChild("right_arm", CubeListBuilder.create().texOffs(32, 75)
                        .mirror().addBox(-3.0F, -2.0F, -2.0F, 4, 12, 4, new CubeDeformation(0.0F)),
                PartPose.offset(-5.0F, 2.0F, 0.0F));
        PartDefinition leftArm = partdefinition.addOrReplaceChild("left_arm", CubeListBuilder.create().texOffs(33, 48)
                .addBox(-1.0F, -2.0F, -2.0F, 4, 12, 4, new CubeDeformation(0.0F)), PartPose.offset(5.0F, 2.0F, 0.0F));
        torso.addOrReplaceChild("quiver", CubeListBuilder.create().texOffs(100, 0).addBox(-2.5F, -2.0F, 0.0F, 5, 10, 5,
                new CubeDeformation(0.0F)), PartPose.offset(0.5F, 3.0F, 2.3F));
        head.addOrReplaceChild("nose", CubeListBuilder.create(), PartPose.offset(0.0F, -3.0F, -4.0F));
        partdefinition.addOrReplaceChild("right_leg", CubeListBuilder.create().texOffs(16, 48).mirror().addBox(-2.0F,
                0.0F, -2.0F, 4, 12, 4, new CubeDeformation(0.0F)), PartPose.offset(-1.9F, 12.0F, 0.0F));
        partdefinition.addOrReplaceChild("left_leg", CubeListBuilder.create().texOffs(16, 28).addBox(-2.0F, 0.0F, -2.0F,
                4, 12, 4, new CubeDeformation(0.0F)), PartPose.offset(1.9F, 12.0F, 0.0F));
        leftArm.addOrReplaceChild("shoulderPad_right",
                CubeListBuilder.create().texOffs(72, 33).mirror().addBox(0.0F, 0.0F, -3.0F, 5, 3, 6, new CubeDeformation(0.0F)),
                PartPose.offset(-0.5F, -3.5F, 0.0F));
        rightArm.addOrReplaceChild("shoulderPad_left",
                CubeListBuilder.create().texOffs(72, 33).addBox(-5.0F, 0.0F, -3.0F, 5, 3, 6, new CubeDeformation(0.0F)),
                PartPose.offset(0.5F, -3.5F, 0.0F));
        head.addOrReplaceChild("hat", CubeListBuilder.create(), PartPose.ZERO);
        return LayerDefinition.create(meshdefinition, 128, 128);
    }

    /**
     * Head-only model with the vanilla villager head and nose geometry and UVs (64x64 villager skin),
     * placed where the guard's head sits. Every other part is empty.
     */
    public static LayerDefinition createHeadLayer() {
        MeshDefinition mesh = HumanoidModel.createMesh(CubeDeformation.NONE, 0.0F);
        PartDefinition root = mesh.getRoot();
        PartDefinition head = root.addOrReplaceChild("head", CubeListBuilder.create().texOffs(0, 0)
                .addBox(-4.0F, -10.0F, -4.0F, 8, 10, 8), PartPose.offset(0.0F, 1.0F, 0.0F));
        head.addOrReplaceChild("hat", CubeListBuilder.create(), PartPose.ZERO);
        head.addOrReplaceChild("nose", CubeListBuilder.create().texOffs(24, 0)
                .addBox(-1.0F, -1.0F, -6.0F, 2, 4, 2), PartPose.offset(0.0F, -2.0F, 0.0F));
        for (String part : new String[]{"body", "right_arm", "left_arm", "right_leg", "left_leg"}) {
            root.addOrReplaceChild(part, CubeListBuilder.create(), PartPose.ZERO);
        }
        return LayerDefinition.create(mesh, 64, 64);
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
            this.hat.loadPose(head.storePose());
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
            this.hat.loadPose(head.storePose());
        }
    }


}