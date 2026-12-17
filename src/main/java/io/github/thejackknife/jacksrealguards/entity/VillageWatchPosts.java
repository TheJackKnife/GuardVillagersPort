package io.github.thejackknife.jacksrealguards.entity;

import io.github.thejackknife.jacksrealguards.JacksRealGuardsConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.PoiTypeTags;
import net.minecraft.world.entity.ai.village.poi.PoiManager;
import net.minecraft.world.entity.ai.village.poi.PoiRecord;
import net.minecraft.world.entity.ai.village.poi.PoiTypes;
import net.minecraft.world.level.levelgen.Heightmap;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Night-watch posts around a village. The village is its beds, bell and job blocks within
 * {@link JacksRealGuardsConfig#villageRadius} of the bell. Buildings standing on their own (no
 * other bed, bell or job block within {@link JacksRealGuardsConfig#villageOutlierGap}) are left out.
 * For each of 8 directions the outermost remaining one is found, and the post is 4 blocks beyond it.
 * Worked out once per bell per night and shared by every guard.
 */
public final class VillageWatchPosts {
    private static final int POST_OFFSET = 4;
    private static final Map<GlobalPos, Cached> CACHE = new HashMap<>();

    private record Cached(long day, List<BlockPos> posts) {
    }

    private VillageWatchPosts() {
    }

    public static List<BlockPos> forBell(ServerLevel level, BlockPos bell) {
        long day = level.getOverworldClockTime() / 24000L;
        GlobalPos key = GlobalPos.of(level.dimension(), bell);
        Cached cached = CACHE.get(key);
        if (cached != null && cached.day() == day) return cached.posts();
        if (CACHE.size() > 64) CACHE.values().removeIf(c -> c.day() != day);
        List<BlockPos> posts = compute(level, bell);
        CACHE.put(key, new Cached(day, posts));
        return posts;
    }

    private static List<BlockPos> compute(ServerLevel level, BlockPos bell) {
        int radius = Math.max(8, JacksRealGuardsConfig.villageRadius);
        List<BlockPos> points = level.getPoiManager().getInRange(
                        type -> type.is(PoiTypes.HOME) || type.is(PoiTypes.MEETING) || type.is(PoiTypeTags.ACQUIRABLE_JOB_SITE),
                        bell, radius, PoiManager.Occupancy.ANY)
                .map(PoiRecord::getPos)
                .toList();

        double gapSqr = (double) JacksRealGuardsConfig.villageOutlierGap * JacksRealGuardsConfig.villageOutlierGap;
        BlockPos[] outermost = new BlockPos[8];
        double[] farthest = new double[8];
        for (BlockPos p : points) {
            if (!hasNeighbour(p, points, gapSqr)) continue;
            int dx = p.getX() - bell.getX();
            int dz = p.getZ() - bell.getZ();
            double distSqr = (double) dx * dx + (double) dz * dz;
            int sector = (int) Math.floorMod(Math.round(Math.atan2(dz, dx) / (Math.PI / 4.0)), 8L);
            if (distSqr > farthest[sector]) {
                farthest[sector] = distSqr;
                outermost[sector] = p;
            }
        }

        List<BlockPos> posts = new ArrayList<>();
        for (int sector = 0; sector < 8; sector++) {
            BlockPos p = outermost[sector];
            if (p == null) continue;
            double angle = sector * Math.PI / 4.0;
            int x = p.getX() + (int) Math.round(Math.cos(angle) * POST_OFFSET);
            int z = p.getZ() + (int) Math.round(Math.sin(angle) * POST_OFFSET);
            int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
            posts.add(new BlockPos(x, y, z));
        }
        return posts;
    }

    private static boolean hasNeighbour(BlockPos p, List<BlockPos> points, double gapSqr) {
        for (BlockPos other : points) {
            if (other != p && other.distSqr(p) <= gapSqr) return true;
        }
        return false;
    }
}
