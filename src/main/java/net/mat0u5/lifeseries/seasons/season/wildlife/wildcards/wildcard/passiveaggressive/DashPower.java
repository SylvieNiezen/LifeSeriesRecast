package net.mat0u5.lifeseries.seasons.season.wildlife.wildcards.wildcard.passiveaggressive;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.Vec3;

public class DashPower extends MobPower {
    public DashPower() {
        super(1.3, 3.0F, 0.6, 50, 18);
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
        mob.setDeltaMovement(state.dashDirection.scale(0.8));
        mob.needsSync = true;
        particles(mob, ParticleTypes.BUBBLE, mob.position().add(0.0, 0.4, 0.0), 4, 0.2);
        if (isTouching(mob, target, 0.4)) {
            hit(mob, target);
            state.dashTicks = 0;
        }
    }

    @Override
    protected boolean canStart(Mob mob, ServerPlayer target, PowerState state) {
        return mob.isInWater() && isWithin(mob, target, 8.0) && mob.hasLineOfSight(target);
    }

    @Override
    protected void signal(Mob mob, ServerPlayer target, PowerState state) {
        sound(mob, SoundEvents.NAUTILUS_DASH, 0.7F);
    }

    @Override
    protected void winding(Mob mob, ServerPlayer target, PowerState state) {
        if (state.windup % 3 == 0) particles(mob, ParticleTypes.BUBBLE, nose(mob), 10, 0.3);
    }

    @Override
    protected void strike(Mob mob, ServerPlayer target, PowerState state) {
        state.cooldown = cooldownTicks;
        state.dashDirection = target.getEyePosition().subtract(mob.position()).normalize();
        state.dashTicks = 14;
        sound(mob, SoundEvents.NAUTILUS_DASH);
        Vec3 direction = state.dashDirection;
        turn(mob, direction);
    }
}
