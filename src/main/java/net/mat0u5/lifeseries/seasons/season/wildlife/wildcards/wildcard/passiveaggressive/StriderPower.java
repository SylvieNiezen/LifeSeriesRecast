package net.mat0u5.lifeseries.seasons.season.wildlife.wildcards.wildcard.passiveaggressive;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Strider;
import net.minecraft.world.phys.Vec3;

public class StriderPower extends MobPower {
    private static final double REACH = 6.0;

    public StriderPower() {
        super(1.2, 3.0F, 0.4, 50, 22);
    }

    @Override
    public void move(Mob mob, ServerPlayer target, PowerState state) {
        if (!mob.isInLava()) return;
        if (state.windup > 0 || isWithin(mob, target, 3.0)) {
            mob.getNavigation().stop();
            return;
        }
        follow(mob, target, state, speed);
    }

    @Override
    protected boolean canStart(Mob mob, ServerPlayer target, PowerState state) {
        return mob.isInLava() && isWithin(mob, target, REACH) && mob.hasLineOfSight(target);
    }

    @Override
    protected void signal(Mob mob, ServerPlayer target, PowerState state) {
        sound(mob, SoundEvents.STRIDER_RETREAT, 0.7F);
    }

    @Override
    protected void winding(Mob mob, ServerPlayer target, PowerState state) {
        if (mob instanceof Strider strider) strider.setSuffocating(true);
        if (state.windup % 4 == 0) particles(mob, ParticleTypes.LAVA, mob.position().add(0.0, 0.5, 0.0), 6, 0.5);
    }

    @Override
    protected void strike(Mob mob, ServerPlayer target, PowerState state) {
        state.cooldown = cooldownTicks;
        sound(mob, SoundEvents.BUCKET_EMPTY_LAVA);
        Vec3 from = mob.position().add(0.0, 0.5, 0.0);
        Vec3 line = target.position().add(0.0, 0.5, 0.0).subtract(from);
        for (int i = 1; i <= 8; i++) {
            double part = i / 8.0;
            Vec3 point = from.add(line.scale(part)).add(0.0, Math.sin(Math.PI * part) * 1.5, 0.0);
            particles(mob, ParticleTypes.LAVA, point, 4, 0.2);
        }
        if (isWithin(mob, target, REACH + 1.0) && mob.hasLineOfSight(target) && hit(mob, target)) {
            target.igniteForSeconds(4.0F);
        }
    }
}
