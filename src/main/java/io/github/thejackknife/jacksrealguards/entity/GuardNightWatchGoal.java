package io.github.thejackknife.jacksrealguards.entity;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.village.poi.PoiManager;
import net.minecraft.world.entity.ai.village.poi.PoiTypes;

import java.util.EnumSet;
import java.util.List;
import java.util.Optional;

/**
 * At night, half the guards (picked by their id, so it's always the same ones) walk to a post at
 * the village edge and stand watch there, facing outwards, until morning. The rest keep patrolling.
 */
public class GuardNightWatchGoal extends Goal {
    private static final int BELL_RANGE = 48;
    private static final double ARRIVED_SQR = 2.0 * 2.0;
    private final GuardEntity guard;
    private BlockPos post;
    private BlockPos bell;
    private long postDay = -1;

    public GuardNightWatchGoal(GuardEntity guard) {
        this.guard = guard;
        this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    private boolean isWatcher() {
        return (this.guard.getUUID().getLeastSignificantBits() & 1L) == 0L;
    }

    private static boolean isNight(ServerLevel level) {
        long time = level.getOverworldClockTime() % 24000L;
        return time >= 13000L && time < 23000L;
    }

    @Override
    public boolean canUse() {
        if (!this.isWatcher() || this.guard.getTarget() != null || this.guard.getRallyPoint() != null) return false;
        if (!(this.guard.level() instanceof ServerLevel level) || !isNight(level)) return false;
        long day = level.getOverworldClockTime() / 24000L;
        if (day != this.postDay) {
            // Pick a post once per night; the posts themselves are shared and cached per village.
            this.postDay = day;
            this.post = null;
            Optional<BlockPos> found = level.getPoiManager().findClosest(
                    type -> type.is(PoiTypes.MEETING), this.guard.blockPosition(), BELL_RANGE, PoiManager.Occupancy.ANY);
            if (found.isPresent()) {
                this.bell = found.get();
                List<BlockPos> posts = VillageWatchPosts.forBell(level, this.bell);
                if (!posts.isEmpty()) {
                    int index = (int) Math.floorMod(this.guard.getUUID().getMostSignificantBits(), (long) posts.size());
                    this.post = posts.get(index);
                }
            }
        }
        return this.post != null;
    }

    @Override
    public boolean canContinueToUse() {
        return this.canUse();
    }

    @Override
    public void start() {
        this.walk();
    }

    @Override
    public void tick() {
        if (this.post == null) return;
        if (this.guard.blockPosition().distSqr(this.post) <= ARRIVED_SQR) {
            this.guard.getNavigation().stop();
            // Face away from the village centre.
            double x = this.post.getX() * 2.0 - this.bell.getX();
            double z = this.post.getZ() * 2.0 - this.bell.getZ();
            this.guard.getLookControl().setLookAt(x, this.guard.getEyeY(), z);
        } else if (this.guard.getNavigation().isDone() || this.guard.tickCount % 40 == 0) {
            this.walk();
        }
    }

    @Override
    public void stop() {
        this.guard.getNavigation().stop();
    }

    private void walk() {
        this.guard.getNavigation().moveTo(this.post.getX() + 0.5, this.post.getY(), this.post.getZ() + 0.5, 0.6);
    }
}
