package net.mat0u5.lifeseries.seasons.season.wildlife.wildcards.wildcard.passiveaggressive;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.Vec3;

public class OcelotPower extends CatPower {
    private static final int RETREAT_TICKS = 24;

    public OcelotPower() {
        super(1.8, 3.0F, 0.4, 10, 8, 7.0);
    }

    @Override
    public void move(Mob mob, ServerPlayer target, PowerState state) {
        if (state.timer <= 0) {
            super.move(mob, target, state);
            return;
        }
        if (state.timer % 6 == 0 || mob.getNavigation().isDone()) {
            Vec3 away = mob.position().subtract(target.position()).normalize().scale(7.0);
            mob.getNavigation().moveTo(mob.getX() + away.x, mob.getY(), mob.getZ() + away.z, 2.0);
        }
    }

    @Override
    public void act(Mob mob, ServerPlayer target, PowerState state) {
        if (state.timer > 0) {
            state.timer--;
            return;
        }
        super.act(mob, target, state);
    }

    @Override
    protected void landed(Mob mob, ServerPlayer target, PowerState state, boolean hit) {
        if (hit) state.timer = RETREAT_TICKS;
    }
}
