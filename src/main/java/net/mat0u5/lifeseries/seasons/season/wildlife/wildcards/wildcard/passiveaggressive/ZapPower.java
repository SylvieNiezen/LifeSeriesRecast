package net.mat0u5.lifeseries.seasons.season.wildlife.wildcards.wildcard.passiveaggressive;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.Vec3;

public class ZapPower extends MobPower {
    private static final double REACH = 5.0;

    public ZapPower() {
        super(1.0, 3.0F, 0.3, 40, 22);
    }

    @Override
    protected boolean canStart(Mob mob, ServerPlayer target, PowerState state) {
        return isWithin(mob, target, REACH) && mob.hasLineOfSight(target);
    }

    @Override
    protected void signal(Mob mob, ServerPlayer target, PowerState state) {
        sound(mob, SoundEvents.COPPER_GOLEM_SPIN);
        MobAnimations.play(mob, MobAnimation.ARMS_UP, windupTicks + 8);
    }

    @Override
    protected void winding(Mob mob, ServerPlayer target, PowerState state) {
        if (state.windup % 3 != 0) return;
        for (Vec3 hand : hands(mob)) particles(mob, ParticleTypes.ELECTRIC_SPARK, hand, 3, 0.1);
    }

    @Override
    protected void strike(Mob mob, ServerPlayer target, PowerState state) {
        state.cooldown = cooldownTicks;
        if (!isWithin(mob, target, REACH + 1.0) || !mob.hasLineOfSight(target)) return;
        for (Vec3 hand : hands(mob)) {
            Vec3 line = target.position().add(0.0, 1.0, 0.0).subtract(hand);
            for (int i = 0; i <= 10; i++) {
                particles(mob, ParticleTypes.ELECTRIC_SPARK, hand.add(line.scale(i / 10.0)), 2, 0.05);
            }
        }
        sound(mob, SoundEvents.COPPER_GOLEM_SPIN, 1.8F);
        hit(mob, target);
    }

    private static Vec3[] hands(Mob mob) {
        Vec3 forward = Vec3.directionFromRotation(0.0F, mob.yBodyRot);
        Vec3 side = new Vec3(-forward.z, 0.0, forward.x).scale(0.35);
        Vec3 chest = mob.position().add(forward.scale(0.5)).add(0.0, mob.getBbHeight() * 0.6, 0.0);
        return new Vec3[]{chest.add(side), chest.subtract(side)};
    }
}
