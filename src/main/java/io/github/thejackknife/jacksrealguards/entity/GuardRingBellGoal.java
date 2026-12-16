package io.github.thejackknife.jacksrealguards.entity;

import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.village.poi.PoiManager;
import net.minecraft.world.entity.ai.village.poi.PoiTypes;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.level.block.BellBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import java.util.EnumSet;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

/**
 * When a guard spots a hostile mob, one guard runs to the nearest village bell and rings it.
 * Ringing is vanilla: villagers who hear the bell run indoors and hide, and raiders nearby glow.
 * Each bell is rung at most once every 30 seconds, and only one guard goes for it at a time.
 */
public class GuardRingBellGoal extends Goal {
    private static final int BELL_RANGE = 48;
    private static final int COOLDOWN_TICKS = 600;
    private static final int GIVE_UP_TICKS = 300;
    /** Per bell: the game time until which nobody else goes to ring it. */
    private static final Map<GlobalPos, Long> BUSY_UNTIL = new HashMap<>();

    private final GuardEntity guard;
    private GlobalPos bell;
    private int ticks;
    /** The bell search is a block lookup, so each guard does it at most once a second. */
    private long nextSearchTime;

    public GuardRingBellGoal(GuardEntity guard) {
        this.guard = guard;
        this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    @Override
    public boolean canUse() {
        LivingEntity target = this.guard.getTarget();
        if (!(target instanceof Enemy) || !(this.guard.level() instanceof ServerLevel level)) return false;
        if (level.getGameTime() < this.nextSearchTime) return false;
        this.nextSearchTime = level.getGameTime() + 20;
        Optional<BlockPos> found = level.getPoiManager().findClosest(
                type -> type.is(PoiTypes.MEETING), this.guard.blockPosition(), BELL_RANGE, PoiManager.Occupancy.ANY);
        if (found.isEmpty()) return false;
        GlobalPos pos = GlobalPos.of(level.dimension(), found.get());
        long now = level.getGameTime();
        if (BUSY_UNTIL.getOrDefault(pos, 0L) > now) return false;
        if (BUSY_UNTIL.size() > 64) BUSY_UNTIL.values().removeIf(until -> until <= now);
        BUSY_UNTIL.put(pos, now + COOLDOWN_TICKS);
        this.bell = pos;
        return true;
    }

    @Override
    public boolean canContinueToUse() {
        return this.bell != null && this.ticks < GIVE_UP_TICKS;
    }

    @Override
    public void start() {
        this.ticks = 0;
        this.moveToBell();
    }

    @Override
    public void tick() {
        this.ticks++;
        BlockPos pos = this.bell.pos();
        this.guard.getLookControl().setLookAt(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5);
        if (this.guard.blockPosition().closerToCenterThan(Vec3.atCenterOf(pos), 2.5)) {
            this.ring(pos);
            this.bell = null;
        } else if (this.ticks % 20 == 0) {
            this.moveToBell();
        }
    }

    @Override
    public void stop() {
        this.bell = null;
        this.guard.getNavigation().stop();
    }

    private void moveToBell() {
        BlockPos pos = this.bell.pos();
        this.guard.getNavigation().moveTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, 1.0);
    }

    private void ring(BlockPos pos) {
        BlockState state = this.guard.level().getBlockState(pos);
        if (state.getBlock() instanceof BellBlock bellBlock) {
            this.guard.swingForAttack(net.minecraft.world.InteractionHand.MAIN_HAND);
            bellBlock.attemptToRing(this.guard, this.guard.level(), pos, null);
        }
    }
}
