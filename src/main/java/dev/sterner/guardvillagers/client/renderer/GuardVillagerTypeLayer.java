package dev.sterner.guardvillagers.client.renderer;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.sterner.guardvillagers.GuardVillagersConfig;
import dev.sterner.guardvillagers.client.model.GuardBipedRenderState;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.resources.Identifier;

/**
 * Draws the vanilla villager biome outfit (textures/entity/villager/type/*.png) over the base villager skin,
 * the same way vanilla's VillagerProfessionLayer draws its "type" pass. Guards have no profession, so only
 * the biome outfit is drawn.
 */
public class GuardVillagerTypeLayer extends RenderLayer<GuardBipedRenderState, HumanoidModel<GuardBipedRenderState>> {
    private static final String[] TYPES = {"plains", "desert", "savanna", "swamp", "jungle", "taiga", "snow"};
    private static final Identifier[] TEXTURES = new Identifier[TYPES.length];

    static {
        for (int i = 0; i < TYPES.length; i++) {
            TEXTURES[i] = Identifier.withDefaultNamespace("textures/entity/villager/type/" + TYPES[i] + ".png");
        }
    }

    public GuardVillagerTypeLayer(RenderLayerParent<GuardBipedRenderState, HumanoidModel<GuardBipedRenderState>> renderer) {
        super(renderer);
    }

    @Override
    public void submit(PoseStack poseStack, SubmitNodeCollector collector, int light, GuardBipedRenderState state, float yRot, float xRot) {
        if (state.isInvisible || GuardVillagersConfig.useSteveModel) {
            return;
        }
        int variant = state.guardVariant >= 0 && state.guardVariant < TEXTURES.length ? state.guardVariant : 0;
        renderColoredCutoutModel(this.getParentModel(), TEXTURES[variant], poseStack, collector, light, state, -1, 1);
    }
}
