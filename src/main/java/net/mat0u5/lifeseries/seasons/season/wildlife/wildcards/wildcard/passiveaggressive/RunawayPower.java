package net.mat0u5.lifeseries.seasons.season.wildlife.wildcards.wildcard.passiveaggressive;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.Vec3;

public class RunawayPower extends KidnapPower {
    private static final float[] TURNS = {0.0F, 0.6F, -0.6F, 1.2F, -1.2F, 1.9F, -1.9F, 3.14F};

    public RunawayPower() {
        super(SoundEvents.HORSE_ANGRY);
    }

    @Override
    public void carry(Mob mob, ServerPlayer captive, PowerState state) {
        super.carry(mob, captive, state);
        if (state.path == null || state.path.isDone() || mob.tickCount >= state.nextPathTick) {
            state.path = findPath(mob, state);
            state.nextPathTick = mob.tickCount + 30;
        }
        if (state.path != null) mob.getNavigation().moveTo(state.path, 1.8);
    }

    private static Path findPath(Mob mob, PowerState state) {
        for (float turn : TURNS) {
            Vec3 direction = state.dashDirection.yRot(turn);
            Vec3 goal = mob.position().add(direction.scale(12.0));
            Path path = mob.getNavigation().createPath(BlockPos.containing(goal), 1);
            if (path != null && path.getNodeCount() > 4) {
                state.dashDirection = direction;
                return path;
            }
        }
        state.dashDirection = state.dashDirection.yRot(mob.getRandom().nextFloat() * 6.28F);
        return null;
    }
}
