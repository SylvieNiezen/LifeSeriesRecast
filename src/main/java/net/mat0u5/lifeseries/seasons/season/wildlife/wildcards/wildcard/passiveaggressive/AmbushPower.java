package net.mat0u5.lifeseries.seasons.season.wildlife.wildcards.wildcard.passiveaggressive;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.Mob;

public class AmbushPower extends LeapPower {
    public AmbushPower() {
        super(1.0, 3.0F, 0.4, 60, 18, 6.0);
    }

    @Override
    public void move(Mob mob, ServerPlayer target, PowerState state) {
        if (mob.isInWater()) mob.getNavigation().stop();
    }

    @Override
    protected boolean canStart(Mob mob, ServerPlayer target, PowerState state) {
        return mob.isInWater() && super.canStart(mob, target, state);
    }

    @Override
    protected void signal(Mob mob, ServerPlayer target, PowerState state) {
        sound(mob, SoundEvents.GENERIC_SPLASH, 1.5F);
    }

    @Override
    protected void winding(Mob mob, ServerPlayer target, PowerState state) {
        if (state.windup % 3 == 0) particles(mob, ParticleTypes.BUBBLE, mob.position().add(0.0, 0.5, 0.0), 8, 0.3);
    }
}
