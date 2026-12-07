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

    public GuardVillagerTypeLayer(RenderLayerParent<GuardBipedRenderState, HumanoidModel<GuardBipedRenderState>> renderer) {
        super(renderer);
    }

    @Override
    public void submit(PoseStack poseStack, SubmitNodeCollector collector, int light, GuardBipedRenderState state, float yRot, float xRot) {
        if (state.isInvisible || GuardVillagersConfig.useSteveModel) {
            return;
        }
        int variant = state.guardVariant >= 0 && state.guardVariant < TYPES.length ? state.guardVariant : 0;
        // Biome robes follow the active resource pack (e.g. Fresh Animations), so guards match the village's villagers.
        // Only the base skin comes from the built-in texture, because some packs remove its face.
        Identifier texture = Identifier.withDefaultNamespace("textures/entity/villager/type/" + TYPES[variant] + ".png");
        renderColoredCutoutModel(this.getParentModel(), texture, poseStack, collector, light, state, -1, 1);
    }
}
