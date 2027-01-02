package net.mat0u5.lifeseries.seasons.season.wildlife.wildcards.wildcard.passiveaggressive;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ambient.Bat;
import net.minecraft.world.phys.Vec3;

public class BatPower extends MobPower {
    public BatPower() {
        super(1.0, 1.0F, 0.0, 60, 16);
    }

    @Override
    public void move(Mob mob, ServerPlayer target, PowerState state) {
    }

    @Override
    public void act(Mob mob, ServerPlayer target, PowerState state) {
        if (mob instanceof Bat bat) bat.setResting(false);
        Vec3 towards = target.getEyePosition().subtract(mob.position());
        face(mob, target);
        if (state.dashTicks > 0) {
            state.dashTicks--;
            mob.setDeltaMovement(towards.normalize().scale(0.45));
            if (isTouching(mob, target, 0.5)) {
                hit(mob, target);
                state.dashTicks = 0;
            }
            return;
        }
        if (state.windup > 0) {
            mob.setDeltaMovement(0.0, 0.0, 0.0);
        } else {
            Vec3 spot = target.getEyePosition().subtract(towards.normalize().scale(3.0)).add(0.0, 0.8, 0.0);
            mob.setDeltaMovement(spot.subtract(mob.position()).scale(0.1));
        }
        super.act(mob, target, state);
    }

    @Override
    protected boolean canStart(Mob mob, ServerPlayer target, PowerState state) {
        return isWithin(mob, target, 6.0) && mob.hasLineOfSight(target);
    }

    @Override
    protected void signal(Mob mob, ServerPlayer target, PowerState state) {
        sound(mob, SoundEvents.BAT_AMBIENT, 0.7F);
    }

    @Override
    protected void winding(Mob mob, ServerPlayer target, PowerState state) {
        if (state.windup % 4 == 0) {
            sound(mob, SoundEvents.BAT_AMBIENT, 1.4F);
            particles(mob, ParticleTypes.SMOKE, mob.position().add(0.0, 0.3, 0.0), 4, 0.15);
        }
    }

    @Override
    protected void strike(Mob mob, ServerPlayer target, PowerState state) {
        state.dashTicks = 24;
        state.cooldown = cooldownTicks;
    }
}
