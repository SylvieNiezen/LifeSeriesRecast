package net.mat0u5.lifeseries.seasons.season.wildlife.wildcards.wildcard.passiveaggressive;

import net.mat0u5.lifeseries.mixin.PassiveAggressiveSquidAccessor;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.Vec3;

public class InkPower extends MobPower {
    private static final double REACH = 4.0;
    private final boolean glowing;

    public InkPower(boolean glowing) {
        super(1.0, 1.0F, 0.0, 40, 16);
        this.glowing = glowing;
    }

    @Override
    public void move(Mob mob, ServerPlayer target, PowerState state) {
    }

    @Override
    public void act(Mob mob, ServerPlayer target, PowerState state) {
        if (state.timer > 0) {
            state.timer = target.hasEffect(MobEffects.BLINDNESS) ? state.timer - 1 : 0;
            swim(mob, mob.position().subtract(target.position()), 0.4);
            return;
        }
        swim(mob, target.position().subtract(mob.position()), state.windup > 0 ? 0.02 : 0.18);
        super.act(mob, target, state);
    }

    @Override
    protected boolean canStart(Mob mob, ServerPlayer target, PowerState state) {
        return isWithin(mob, target, REACH) && mob.hasLineOfSight(target);
    }

    @Override
    protected void signal(Mob mob, ServerPlayer target, PowerState state) {
        sound(mob, glowing ? SoundEvents.GLOW_SQUID_SQUIRT : SoundEvents.SQUID_SQUIRT, 0.6F);
        particles(mob, ink(), mob.position().add(0.0, 0.4, 0.0), 8, 0.4);
    }

    @Override
    protected void strike(Mob mob, ServerPlayer target, PowerState state) {
        state.cooldown = cooldownTicks;
        if (!isWithin(mob, target, REACH + 1.0)) return;
        particles(mob, ink(), target.getEyePosition(), 30, 0.4);
        sound(mob, glowing ? SoundEvents.GLOW_SQUID_SQUIRT : SoundEvents.SQUID_SQUIRT);
        if (hit(mob, target)) state.timer = 200;
    }

    private ParticleOptions ink() {
        return glowing ? ParticleTypes.GLOW_SQUID_INK : ParticleTypes.SQUID_INK;
    }

    private static void swim(Mob mob, Vec3 direction, double speed) {
        if (mob.isInWater() && mob instanceof PassiveAggressiveSquidAccessor squid) {
            squid.lifeseries$setMovementVector(direction.normalize().scale(speed));
        }
    }
}
