package net.mat0u5.lifeseries.seasons.season.wildlife.wildcards.wildcard.passiveaggressive;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.Vec3;

public class SalmonPower extends LeapPower {
    public SalmonPower() {
        super(1.5, 2.0F, 0.4, 60, 12, 6.0);
    }

    @Override
    public void move(Mob mob, ServerPlayer target, PowerState state) {
        if (state.timer > 0) {
            mob.getNavigation().stop();
            return;
        }
        super.move(mob, target, state);
    }

    @Override
    public void act(Mob mob, ServerPlayer target, PowerState state) {
        if (state.timer <= 0) {
            super.act(mob, target, state);
            return;
        }
        state.timer--;
        if (mob.isInWater() && state.timer < 90) {
            state.timer = 0;
        } else if (mob.onGround()) {
            jumpHome(mob, state);
        }
    }

    @Override
    protected boolean canStart(Mob mob, ServerPlayer target, PowerState state) {
        return mob.isInWater() && super.canStart(mob, target, state);
    }

    @Override
    protected void signal(Mob mob, ServerPlayer target, PowerState state) {
        sound(mob, SoundEvents.GENERIC_SPLASH, 1.3F);
    }

    @Override
    protected void winding(Mob mob, ServerPlayer target, PowerState state) {
        if (state.windup % 3 == 0) particles(mob, ParticleTypes.SPLASH, mob.position().add(0.0, 0.6, 0.0), 12, 0.3);
    }

    @Override
    protected void strike(Mob mob, ServerPlayer target, PowerState state) {
        state.anchor = mob.position();
        super.strike(mob, target, state);
    }

    @Override
    protected void landed(Mob mob, ServerPlayer target, PowerState state, boolean hit) {
        state.timer = 100;
        jumpHome(mob, state);
    }

    private static void jumpHome(Mob mob, PowerState state) {
        if (state.anchor == null) return;
        Vec3 home = state.anchor.subtract(mob.position());
        Vec3 flat = new Vec3(home.x * 0.12, 0.0, home.z * 0.12);
        if (flat.length() > 0.8) flat = flat.normalize().scale(0.8);
        mob.setDeltaMovement(flat.x, 0.55, flat.z);
        mob.needsSync = true;
        sound(mob, SoundEvents.SALMON_FLOP);
    }
}
