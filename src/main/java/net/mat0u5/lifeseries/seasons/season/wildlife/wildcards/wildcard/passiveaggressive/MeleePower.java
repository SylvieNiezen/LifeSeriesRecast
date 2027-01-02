package net.mat0u5.lifeseries.seasons.season.wildlife.wildcards.wildcard.passiveaggressive;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.Mob;

public class MeleePower extends MobPower {
    public MeleePower(double speed, float damage, double knockback, int cooldownTicks) {
        super(speed, damage, knockback, cooldownTicks, 8);
    }

    @Override
    protected boolean canStart(Mob mob, ServerPlayer target, PowerState state) {
        return isTouching(mob, target, 1.0);
    }

    @Override
    protected void signal(Mob mob, ServerPlayer target, PowerState state) {
        sound(mob, SoundEvents.FISH_SWIM, 1.6F);
        particles(mob, ParticleTypes.BUBBLE, nose(mob), 16, 0.25);
    }

    @Override
    protected void strike(Mob mob, ServerPlayer target, PowerState state) {
        state.cooldown = cooldownTicks;
        if (isTouching(mob, target, 1.2)) hit(mob, target);
    }
}
