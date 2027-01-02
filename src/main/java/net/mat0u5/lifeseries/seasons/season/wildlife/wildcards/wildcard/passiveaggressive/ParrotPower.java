package net.mat0u5.lifeseries.seasons.season.wildlife.wildcards.wildcard.passiveaggressive;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.Vec3;

public class ParrotPower extends MobPower {
    public ParrotPower() {
        super(1.0, 2.0F, 0.2, 10, 12);
    }

    @Override
    public double range() {
        return 48.0;
    }

    @Override
    public void move(Mob mob, ServerPlayer target, PowerState state) {
        mob.getNavigation().stop();
    }

    @Override
    public void act(Mob mob, ServerPlayer target, PowerState state) {
        face(mob, target);
        if (state.dashTicks > 0) {
            state.dashTicks--;
            fly(mob, target.getEyePosition().subtract(mob.position()), 0.6);
            if (isTouching(mob, target, 0.4)) {
                hit(mob, target);
                state.dashTicks = 0;
            }
            return;
        }
        Vec3 above = target.position().add(0.0, target.getBbHeight() + 2.2, 0.0).subtract(mob.position());
        fly(mob, above, state.windup > 0 ? 0.15 : 0.45);
        if (mob.getRandom().nextInt(70) == 0) mimic(mob);
        if (state.windup > 0) {
            if (--state.windup == 0) strike(mob, target, state);
        } else if (state.cooldown <= 0 && above.lengthSqr() < 2.0) {
            state.windup = windupTicks;
            signal(mob, target, state);
        }
    }

    @Override
    protected void signal(Mob mob, ServerPlayer target, PowerState state) {
        sound(mob, SoundEvents.PARROT_AMBIENT, 0.6F);
        particles(mob, ParticleTypes.NOTE, mob.position().add(0.0, 0.9, 0.0), 3, 0.2);
    }

    @Override
    protected void strike(Mob mob, ServerPlayer target, PowerState state) {
        state.dashTicks = 20;
        state.cooldown = cooldownTicks;
    }

    private static void fly(Mob mob, Vec3 offset, double speed) {
        mob.setDeltaMovement(offset.length() < speed ? offset : offset.normalize().scale(speed));
        mob.needsSync = true;
    }

    private static void mimic(Mob mob) {
        SoundEvent[] mimics = {SoundEvents.PARROT_IMITATE_CREEPER, SoundEvents.PARROT_IMITATE_SKELETON,
                SoundEvents.PARROT_IMITATE_ZOMBIE};
        sound(mob, mimics[mob.getRandom().nextInt(mimics.length)]);
    }
}
