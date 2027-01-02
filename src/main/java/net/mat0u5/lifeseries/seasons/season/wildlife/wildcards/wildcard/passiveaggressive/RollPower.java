package net.mat0u5.lifeseries.seasons.season.wildlife.wildcards.wildcard.passiveaggressive;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.animal.armadillo.Armadillo;

public class RollPower extends ChargePower {
    public RollPower() {
        super(1.4, 3.0F, 1.0, 50, 0.9, 16);
    }

    @Override
    protected void signal(Mob mob, ServerPlayer target, PowerState state) {
        if (mob instanceof Armadillo armadillo) armadillo.rollUp();
        sound(mob, SoundEvents.GOAT_PREPARE_RAM, 1.5F);
    }

    @Override
    protected void strike(Mob mob, ServerPlayer target, PowerState state) {
        super.strike(mob, target, state);
        MobAnimations.play(mob, MobAnimation.ROLL, DASH_TICKS);
    }

    @Override
    protected void end(Mob mob, PowerState state) {
        super.end(mob, state);
        MobAnimations.play(mob, MobAnimation.ROLL, 0);
        if (mob instanceof Armadillo armadillo) armadillo.rollOut();
    }
}
