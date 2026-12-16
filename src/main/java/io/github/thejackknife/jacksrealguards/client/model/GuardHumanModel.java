package io.github.thejackknife.jacksrealguards.client.model;

import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;

/** Player-shaped guard body, baked from the mod's own guard_steve layer. */
public class GuardHumanModel extends HumanoidModel<GuardBipedRenderState> {
    public GuardHumanModel(ModelPart root) {
        super(root);
    }
}
