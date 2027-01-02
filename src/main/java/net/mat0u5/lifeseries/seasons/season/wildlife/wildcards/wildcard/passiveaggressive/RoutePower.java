package net.mat0u5.lifeseries.seasons.season.wildlife.wildcards.wildcard.passiveaggressive;

import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.Vec3;

public abstract class RoutePower extends KidnapPower {
    protected static final int TRAVEL = 0;
    protected static final int WARN = 1;
    protected static final int AIRBORNE = 2;

    protected RoutePower(SoundEvent warning) {
        super(warning);
    }

    protected static void setRoute(PowerState state, RouteFinder.Route route) {
        state.route = route.steps();
        state.goal = route.lava();
        state.step = 0;
        state.timer = 0;
        state.lastPos = null;
    }

    protected static boolean walk(Mob mob, PowerState state) {
        if (state.route == null) return false;
        while (state.step < state.route.size() && hasReached(mob, point(state.route.get(state.step)))) {
            state.step++;
        }
        if (state.step >= state.route.size()) return false;
        Vec3 point = point(state.route.get(state.step));
        mob.getMoveControl().setWantedPosition(point.x, point.y, point.z, 1.6);
        if (mob.horizontalCollision && mob.onGround()) mob.getJumpControl().jump();
        if (++state.timer % 40 == 0) {
            if (state.lastPos != null && state.lastPos.distanceToSqr(mob.position()) < 1.0) {
                state.route = null;
                return false;
            }
            state.lastPos = mob.position();
        }
        return true;
    }

    private static Vec3 point(BlockPos node) {
        return new Vec3(node.getX() + 1.0, node.getY(), node.getZ() + 1.0);
    }

    private static boolean hasReached(Mob mob, Vec3 point) {
        double x = point.x - mob.getX();
        double z = point.z - mob.getZ();
        return x * x + z * z < 0.6 && Math.abs(point.y - mob.getY()) < 1.2;
    }
}
