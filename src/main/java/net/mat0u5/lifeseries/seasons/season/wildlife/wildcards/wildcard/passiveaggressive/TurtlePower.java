package net.mat0u5.lifeseries.seasons.season.wildlife.wildcards.wildcard.passiveaggressive;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.Mob;

public class TurtlePower extends MobPower {
    public TurtlePower() {
        super(1.3, 3.0F, 0.2, 30, 16);
    }

    @Override
    public void move(Mob mob, ServerPlayer target, PowerState state) {
        if (state.windup > 0 || isWithin(mob, target, 2.5)) {
            mob.getNavigation().stop();
            return;
        }
        follow(mob, target, state, speed);
    }

    @Override
    protected boolean canStart(Mob mob, ServerPlayer target, PowerState state) {
        return isWithin(mob, target, 3.0) && mob.hasLineOfSight(target);
    }

    @Override
    protected void signal(Mob mob, ServerPlayer target, PowerState state) {
        sound(mob, SoundEvents.TURTLE_AMBIENT_LAND, 0.6F);
        MobAnimations.play(mob, MobAnimation.TURTLE_TUCK, windupTicks);
    }

    @Override
    protected void strike(Mob mob, ServerPlayer target, PowerState state) {
        state.cooldown = cooldownTicks;
        MobAnimations.play(mob, MobAnimation.TURTLE_REACH, 10);
        if (isWithin(mob, target, 3.4) && mob.hasLineOfSight(target)) hit(mob, target);
    }
}
