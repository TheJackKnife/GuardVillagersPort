package dev.sterner.guardvillagers.client.model;

import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Player-shaped guard body. DEBUG (v13): logs the head/hat state at draw time every few seconds,
 * then forces both visible and full size, to find out what is hiding the guard's head.
 */
public class GuardHumanModel extends HumanoidModel<GuardBipedRenderState> {
    private static final Logger LOGGER = LoggerFactory.getLogger("guardvillagers-headdebug");
    private static long lastLog;

    public GuardHumanModel(ModelPart root) {
        super(root);
    }

    @Override
    public void setupAnim(GuardBipedRenderState state) {
        super.setupAnim(state);
        long now = System.currentTimeMillis();
        if (now - lastLog > 5000L) {
            lastLog = now;
            LOGGER.info("[headdebug] model={} head: {} | hat: {} | body: {} | state: invisible={}",
                    System.identityHashCode(this), describe(this.head), describe(this.hat), describe(this.body),
                    state.isInvisible);
        }
        this.head.visible = true;
        this.head.skipDraw = false;
        this.head.xScale = this.head.yScale = this.head.zScale = 1.0F;
        this.hat.visible = true;
        this.hat.skipDraw = false;
        this.hat.xScale = this.hat.yScale = this.hat.zScale = 1.0F;
    }

    private static String describe(ModelPart p) {
        return "visible=" + p.visible + " skipDraw=" + p.skipDraw + " empty=" + p.isEmpty()
                + " pos=(" + p.x + "," + p.y + "," + p.z + ") rot=(" + p.xRot + "," + p.yRot + "," + p.zRot + ")"
                + " scale=(" + p.xScale + "," + p.yScale + "," + p.zScale + ")";
    }
}
