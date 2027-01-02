package net.mat0u5.lifeseries.seasons.season.wildlife.wildcards.wildcard.passiveaggressive;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.animal.feline.Cat;

public class CatPower extends LeapPower {
    public CatPower(double speed, float damage, double knockback, int cooldownTicks, int windupTicks, double leapRange) {
        super(speed, damage, knockback, cooldownTicks, windupTicks, leapRange);
    }

    @Override
    protected void signal(Mob mob, ServerPlayer target, PowerState state) {
        if (mob instanceof Cat cat) {
            cat.hiss();
        } else {
            sound(mob, SoundEvents.OCELOT_HURT, 0.6F);
        }
        particles(mob, ParticleTypes.ANGRY_VILLAGER, mob.position().add(0.0, mob.getBbHeight() + 0.2, 0.0), 2, 0.2);
    }

    @Override
    protected void winding(Mob mob, ServerPlayer target, PowerState state) {
        mob.setPose(Pose.CROUCHING);
    }

    @Override
    protected void strike(Mob mob, ServerPlayer target, PowerState state) {
        mob.setPose(Pose.STANDING);
        super.strike(mob, target, state);
    }

    @Override
    public void stop(Mob mob, PowerState state) {
        mob.setPose(Pose.STANDING);
        super.stop(mob, state);
    }
}
