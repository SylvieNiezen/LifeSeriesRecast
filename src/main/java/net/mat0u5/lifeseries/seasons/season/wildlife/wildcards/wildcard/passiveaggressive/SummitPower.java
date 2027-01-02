package net.mat0u5.lifeseries.seasons.season.wildlife.wildcards.wildcard.passiveaggressive;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.animal.equine.AbstractHorse;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public class SummitPower extends RoutePower {
    private static final int APPROACH = 3;
    private static final int CLIMB_LIMIT = 1800;
    private static final int APPROACH_LIMIT = 100;
    private static final int WARN_TICKS = 30;
    private static final int MIN_DROP = 10;
    private static final int MAX_DROP = 64;
    private static final int LEDGE_RANGE = 24;

    private record Ledge(Vec3 takeoff, Vec3 direction, int drop) {
    }

    public SummitPower(SoundEvent warning) {
        super(warning);
    }

    @Override
    public void carry(Mob mob, ServerPlayer captive, PowerState state) {
        mob.getNavigation().stop();
        if (state.phase == WARN) {
            mob.getMoveControl().setWait();
            if (--state.timer <= 0) leap(mob, state);
            return;
        }
        super.carry(mob, captive, state);
        if (state.phase == APPROACH) {
            approach(mob, state);
            return;
        }
        if (state.phase == AIRBORNE) {
            if (++state.timer > 10 && (mob.onGround() || mob.isInWater() || mob.isInLava())) {
                retry(mob, state, 100);
            }
            return;
        }
        state.age++;
        boolean climbing = state.age < CLIMB_LIMIT;
        if (walk(mob, state) && climbing) return;
        if (mob.tickCount < state.nextPathTick && climbing) return;
        if (climbing) {
            setRoute(state, RouteFinder.find((ServerLevel) mob.level(), mob.position(), false, false));
            state.nextPathTick = mob.tickCount + 40;
            if (!state.route.isEmpty()) return;
        }
        if (mob.onGround()) prepare(mob, state);
    }

    private static void retry(Mob mob, PowerState state, int delay) {
        state.phase = TRAVEL;
        state.age = 0;
        state.route = null;
        state.nextPathTick = mob.tickCount + delay;
    }

    private void prepare(Mob mob, PowerState state) {
        Ledge ledge = findLedge(mob);
        if (ledge == null) {
            retry(mob, state, 200);
            return;
        }
        state.goal = ledge.takeoff();
        state.dashDirection = ledge.direction();
        state.route = null;
        state.phase = APPROACH;
        state.timer = 0;
    }

    private void approach(Mob mob, PowerState state) {
        double x = state.goal.x - mob.getX();
        double z = state.goal.z - mob.getZ();
        if (x * x + z * z < 2.25) {
            mob.getMoveControl().setWait();
            state.phase = WARN;
            state.timer = WARN_TICKS;
            if (mob instanceof AbstractHorse horse) horse.setStanding(WARN_TICKS);
            sound(mob, warning, 0.5F);
        } else if (++state.timer > APPROACH_LIMIT) {
            retry(mob, state, 100);
        } else {
            mob.getMoveControl().setWantedPosition(state.goal.x, mob.getY(), state.goal.z, 1.2);
            if (mob.horizontalCollision && mob.onGround()) mob.getJumpControl().jump();
        }
    }

    private void leap(Mob mob, PowerState state) {
        if (mob instanceof AbstractHorse horse) horse.clearStanding();
        mob.setDeltaMovement(state.dashDirection.x * 0.45, 0.6, state.dashDirection.z * 0.45);
        mob.needsSync = true;
        state.phase = AIRBORNE;
        state.timer = 0;
        sound(mob, warning, 1.4F);
    }

    private static Ledge findLedge(Mob mob) {
        Ledge best = null;
        for (int step = 0; step < 16; step++) {
            double angle = step * Math.PI / 8.0;
            Vec3 direction = new Vec3(Math.cos(angle), 0.0, Math.sin(angle));
            for (int distance = 1; distance <= LEDGE_RANGE; distance++) {
                if (!isFree(mob, direction.scale(distance).add(0.0, 1.0, 0.0))) break;
                int edge = drop(mob, direction.scale(distance));
                if (edge < MIN_DROP) continue;
                int depth = Math.min(edge, drop(mob, direction.scale(distance + 2)));
                if (depth >= MIN_DROP && (best == null || depth > best.drop())) {
                    Vec3 takeoff = mob.position().add(direction.scale(Math.max(0, distance - 2)));
                    best = new Ledge(takeoff, direction, depth);
                }
                break;
            }
        }
        return best;
    }

    private static boolean isFree(Mob mob, Vec3 offset) {
        AABB box = mob.getBoundingBox().move(offset);
        return mob.level().noCollision(mob, box);
    }

    private static int drop(Mob mob, Vec3 offset) {
        for (int depth = 0; depth <= MAX_DROP; depth++) {
            Vec3 moved = offset.add(0.0, -depth, 0.0);
            if (mob.level().getFluidState(BlockPos.containing(mob.position().add(moved))).is(FluidTags.WATER)) {
                return 0;
            }
            if (!isFree(mob, moved)) return depth - 1;
        }
        return MAX_DROP;
    }

    public static boolean crash(Mob mob, double fallDistance, float damageModifier) {
        if (fallDistance < 10.0 || !(mob.level() instanceof ServerLevel level)) return false;
        ServerPlayer captive = Captives.captiveOf(mob);
        if (captive == null || !(PassivePowers.get(mob) instanceof SummitPower)) return false;
        Captives.release(captive);
        captive.hurtServer(level, level.damageSources().fall(),
                (float) Math.ceil(fallDistance - 3.0) * damageModifier);
        mob.kill(level);
        return true;
    }
}
