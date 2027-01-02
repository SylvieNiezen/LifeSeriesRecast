package net.mat0u5.lifeseries.seasons.season.wildlife.wildcards.wildcard.passiveaggressive;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.Vec3;

public abstract class LeapPower extends MobPower {
    private final double leapRange;

    protected LeapPower(double speed, float damage, double knockback, int cooldownTicks, int windupTicks,
                        double leapRange) {
        super(speed, damage, knockback, cooldownTicks, windupTicks);
        this.leapRange = leapRange;
    }

    @Override
    public void move(Mob mob, ServerPlayer target, PowerState state) {
        if (state.dashTicks > 0) {
            mob.getNavigation().stop();
            return;
        }
        super.move(mob, target, state);
    }

    @Override
    public void act(Mob mob, ServerPlayer target, PowerState state) {
        if (state.dashTicks <= 0) {
            super.act(mob, target, state);
            return;
        }
        state.dashTicks--;
        if (isTouching(mob, target, 0.4)) {
            state.dashTicks = 0;
            landed(mob, target, state, hit(mob, target));
        } else if (state.dashTicks == 0) {
            landed(mob, target, state, false);
        }
    }

    @Override
    protected boolean canStart(Mob mob, ServerPlayer target, PowerState state) {
        return (mob.onGround() || mob.isInWater()) && isWithin(mob, target, leapRange) && mob.hasLineOfSight(target);
    }

    @Override
    protected void strike(Mob mob, ServerPlayer target, PowerState state) {
        Vec3 offset = target.position().subtract(mob.position());
        Vec3 flat = new Vec3(offset.x, 0.0, offset.z).normalize().scale(Math.min(1.0, 0.25 + offset.length() * 0.12));
        mob.setDeltaMovement(flat.x, 0.42 + Math.max(0.0, offset.y) * 0.1, flat.z);
        mob.needsSync = true;
        state.dashTicks = 20;
        state.cooldown = cooldownTicks;
    }

    protected void landed(Mob mob, ServerPlayer target, PowerState state, boolean hit) {
    }
}
