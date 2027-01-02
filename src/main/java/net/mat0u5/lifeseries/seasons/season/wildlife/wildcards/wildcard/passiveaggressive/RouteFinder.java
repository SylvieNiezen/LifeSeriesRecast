package net.mat0u5.lifeseries.seasons.season.wildlife.wildcards.wildcard.passiveaggressive;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

final class RouteFinder {
    private static final int RADIUS = 40;
    private static final int LIMIT = 6000;
    private static final int LAVA_RADIUS = 36;
    private static final int[] STEPS = {0, 1, -1, -2, -3};

    private final ServerLevel level;
    private final Map<BlockPos, Boolean> passable = new HashMap<>();
    private final List<BlockPos> pools = new ArrayList<>();

    private RouteFinder(ServerLevel level) {
        this.level = level;
    }

    record Route(List<BlockPos> steps, Vec3 lava) {
    }

    static Route find(ServerLevel level, Vec3 from, boolean downward, boolean seekLava) {
        RouteFinder finder = new RouteFinder(level);
        BlockPos start = BlockPos.containing(from.x - 0.5, from.y + 0.2, from.z - 0.5);
        if (seekLava) finder.findLava(start);
        return finder.search(start, downward);
    }

    private void findLava(BlockPos start) {
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int x = -LAVA_RADIUS; x <= LAVA_RADIUS; x++) {
            for (int z = -LAVA_RADIUS; z <= LAVA_RADIUS; z++) {
                for (int y = -24; y <= 4; y++) {
                    pos.set(start.getX() + x, start.getY() + y, start.getZ() + z);
                    if (isLavaPool(pos)) pools.add(pos.immutable());
                }
            }
        }
    }

    private boolean isLavaPool(BlockPos corner) {
        for (int x = 0; x < 2; x++) {
            for (int z = 0; z < 2; z++) {
                BlockPos pos = corner.offset(x, 0, z);
                if (!level.isLoaded(pos) || !level.getFluidState(pos).is(FluidTags.LAVA)) return false;
                if (!isPassable(pos.above())) return false;
            }
        }
        return true;
    }

    private Vec3 poolNear(BlockPos node) {
        for (BlockPos pool : pools) {
            int drop = node.getY() - pool.getY();
            if (drop >= 1 && drop <= 8 && Math.abs(pool.getX() - node.getX()) <= 3
                    && Math.abs(pool.getZ() - node.getZ()) <= 3) {
                return new Vec3(pool.getX() + 1.0, pool.getY() + 0.5, pool.getZ() + 1.0);
            }
        }
        return null;
    }

    private Route search(BlockPos start, boolean downward) {
        Map<BlockPos, BlockPos> parents = new HashMap<>();
        ArrayDeque<BlockPos> queue = new ArrayDeque<>();
        parents.put(start, start);
        queue.add(start);
        BlockPos best = start;
        Vec3 lava = null;
        while (!queue.isEmpty() && parents.size() < LIMIT) {
            BlockPos node = queue.poll();
            lava = poolNear(node);
            if (lava != null) {
                best = node;
                break;
            }
            for (Direction direction : Direction.Plane.HORIZONTAL) {
                BlockPos next = step(node, node.relative(direction));
                if (next == null || parents.containsKey(next)) continue;
                if (Math.abs(next.getX() - start.getX()) > RADIUS
                        || Math.abs(next.getZ() - start.getZ()) > RADIUS) continue;
                parents.put(next, node);
                queue.add(next);
                if (downward ? next.getY() < best.getY() : next.getY() > best.getY()) best = next;
            }
        }
        List<BlockPos> route = new ArrayList<>();
        for (BlockPos node = best; !node.equals(start); node = parents.get(node)) {
            route.add(node);
        }
        Collections.reverse(route);
        return new Route(route, lava);
    }

    private BlockPos step(BlockPos node, BlockPos side) {
        for (int change : STEPS) {
            BlockPos next = side.above(change);
            if (change > 0 && !clear(node.above(change))) continue;
            boolean open = true;
            for (int height = change; height <= 0 && open; height++) {
                open = clear(side.above(height));
            }
            if (change > 0) open = clear(next);
            if (open && grounded(next)) return next;
        }
        return null;
    }

    private boolean clear(BlockPos corner) {
        for (int x = 0; x < 2; x++) {
            for (int z = 0; z < 2; z++) {
                for (int y = 0; y < 3; y++) {
                    if (!isPassable(corner.offset(x, y, z))) return false;
                }
            }
        }
        return true;
    }

    private boolean grounded(BlockPos corner) {
        for (int x = 0; x < 2; x++) {
            for (int z = 0; z < 2; z++) {
                BlockPos floor = corner.offset(x, -1, z);
                if (!level.isLoaded(floor)) return false;
                BlockState block = level.getBlockState(floor);
                if (block.getFluidState().isEmpty() && !block.getCollisionShape(level, floor).isEmpty()) return true;
            }
        }
        return false;
    }

    private boolean isPassable(BlockPos pos) {
        Boolean known = passable.get(pos);
        if (known != null) return known;
        boolean result = false;
        if (level.isLoaded(pos)) {
            BlockState block = level.getBlockState(pos);
            result = block.getFluidState().isEmpty() && !block.is(BlockTags.FIRE)
                    && block.getCollisionShape(level, pos).isEmpty();
        }
        passable.put(pos.immutable(), result);
        return result;
    }
}
