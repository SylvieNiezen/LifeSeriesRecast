package net.mat0u5.lifeseries.seasons.season.wildlife.wildcards.wildcard.passiveaggressive;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.Mob;

public class RabbitPower extends LeapPower {
    private static final int BITE_TICKS = 60;

    public RabbitPower() {
        super(1.8, 1.0F, 0.0, 100, 20, 5.0);
    }

    @Override
    public boolean canTarget(Mob mob, ServerPlayer player) {
        return !mob.isBaby() && !mob.isVehicle() && !mob.isPassenger() && !Captives.isCaptive(player);
    }

    @Override
    public void move(Mob mob, ServerPlayer target, PowerState state) {
        if (state.cooldown <= 0 || state.dashTicks > 0) super.move(mob, target, state);
    }

    @Override
    protected boolean canStart(Mob mob, ServerPlayer target, PowerState state) {
        return canTarget(mob, target) && super.canStart(mob, target, state);
    }

    @Override
    protected void signal(Mob mob, ServerPlayer target, PowerState state) {
        sound(mob, SoundEvents.RABBIT_ATTACK, 0.6F);
        MobAnimations.play(mob, MobAnimation.HEAD_DOWN, windupTicks);
    }

    @Override
    protected void landed(Mob mob, ServerPlayer target, PowerState state, boolean hit) {
        if (hit && canTarget(mob, target) && Captives.grab(mob, target, Captives.Hold.HEAD)) state.timer = 0;
    }

    @Override
    public void carry(Mob mob, ServerPlayer captive, PowerState state) {
        mob.getNavigation().stop();
        if (++state.timer % BITE_TICKS == 0) {
            hit(mob, captive);
            sound(mob, SoundEvents.RABBIT_ATTACK);
        }
    }
}
