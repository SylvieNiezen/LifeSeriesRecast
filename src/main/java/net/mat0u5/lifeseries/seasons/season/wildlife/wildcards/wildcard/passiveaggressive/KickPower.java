package net.mat0u5.lifeseries.seasons.season.wildlife.wildcards.wildcard.passiveaggressive;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.Vec3;

public class KickPower extends MobPower {
    private final double upward;
    private final SoundEvent warning;

    public KickPower(float damage, double knockback, double upward, SoundEvent warning) {
        super(1.4, damage, knockback, 40, 20);
        this.upward = upward;
        this.warning = warning;
    }

    @Override
    public void move(Mob mob, ServerPlayer target, PowerState state) {
        if (state.windup > 0 || state.timer > 0 || isWithin(mob, target, 2.0)) {
            mob.getNavigation().stop();
            return;
        }
        follow(mob, target, state, speed);
    }

    @Override
    public void act(Mob mob, ServerPlayer target, PowerState state) {
        if (state.timer > 0) {
            state.timer--;
        } else {
            super.act(mob, target, state);
        }
        if (state.windup > 0 || state.timer > 0) turnAway(mob, target);
    }

    @Override
    protected boolean canStart(Mob mob, ServerPlayer target, PowerState state) {
        return isWithin(mob, target, 2.5);
    }

    @Override
    protected void signal(Mob mob, ServerPlayer target, PowerState state) {
        sound(mob, warning);
        MobAnimations.play(mob, MobAnimation.KICK_READY, windupTicks + 4, target.getId());
    }

    @Override
    protected void winding(Mob mob, ServerPlayer target, PowerState state) {
        Vec3 away = mob.position().subtract(target.position());
        if (state.windup % 4 == 0) {
            Vec3 hooves = mob.position().subtract(away.normalize().scale(0.8)).add(0.0, 0.1, 0.0);
            particles(mob, ParticleTypes.POOF, hooves, 5, 0.25);
        }
    }

    @Override
    protected void strike(Mob mob, ServerPlayer target, PowerState state) {
        state.cooldown = cooldownTicks;
        state.timer = 8;
        MobAnimations.play(mob, MobAnimation.KICK, 8, target.getId());
        if (isWithin(mob, target, 3.2) && hit(mob, target) && upward > 0) launch(target, 0.0, upward, 0.0);
    }

    private static void turnAway(Mob mob, ServerPlayer target) {
        turn(mob, mob.position().subtract(target.position()));
        mob.setYHeadRot(mob.getYRot());
    }
}
