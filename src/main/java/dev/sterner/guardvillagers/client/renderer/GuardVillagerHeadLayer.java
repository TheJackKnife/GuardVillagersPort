package dev.sterner.guardvillagers.client.renderer;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.sterner.guardvillagers.GuardVillagersConfig;
import dev.sterner.guardvillagers.client.model.GuardBipedRenderState;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;

/**
 * Draws the guard's head as a real villager head (vanilla geometry, built-in villager skin with its face),
 * on top of the guard's own robed body. The skin is read from the game's built-in textures so resource packs
 * that paint the villager face out (e.g. Fresh Animations) don't leave guards faceless.
 */
public class GuardVillagerHeadLayer extends RenderLayer<GuardBipedRenderState, HumanoidModel<GuardBipedRenderState>> {
    private static final String VILLAGER_SKIN = "textures/entity/villager/villager.png";
    private final HumanoidModel<GuardBipedRenderState> headModel;

    public GuardVillagerHeadLayer(RenderLayerParent<GuardBipedRenderState, HumanoidModel<GuardBipedRenderState>> renderer,
                                  HumanoidModel<GuardBipedRenderState> headModel) {
        super(renderer);
        this.headModel = headModel;
    }

    @Override
    public void submit(PoseStack poseStack, SubmitNodeCollector collector, int light, GuardBipedRenderState state, float yRot, float xRot) {
        if (state.isInvisible || GuardVillagersConfig.useSteveModel) {
            return;
        }
        renderColoredCutoutModel(this.headModel, GuardVanillaTextures.get(VILLAGER_SKIN), poseStack, collector, light, state, -1, 0);
    }
}
