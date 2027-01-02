package net.mat0u5.lifeseries.seasons.season.wildlife.wildcards.wildcard.passiveaggressive;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.animal.camel.Camel;

public class CamelPower extends MobPower {
    private static final double REACH = 3.2;
    private static final int WARNING_TICKS = 10;
    private static final int SWALLOW_TICKS = 60;

    public CamelPower() {
        super(1.0, 2.0F, 0.0, 600, 1);
    }

    @Override
    public boolean canTarget(Mob mob, ServerPlayer player) {
        return !mob.isBaby() && !mob.isVehicle() && !mob.isPassenger() && !Captives.isCaptive(player);
    }

    @Override
    public void move(Mob mob, ServerPlayer target, PowerState state) {
    }

    @Override
    public void act(Mob mob, ServerPlayer target, PowerState state) {
        if (state.cooldown > 0 || !canTarget(mob, target) || !isWithin(mob, target, REACH)) {
            state.timer = Math.max(0, state.timer - 2);
            return;
        }
        state.timer++;
        if (state.timer % 16 == WARNING_TICKS) sound(mob, SoundEvents.CAMEL_EAT, 0.6F);
        if (state.timer == WARNING_TICKS) {
            MobAnimations.play(mob, MobAnimation.HEAD_DOWN, SWALLOW_TICKS - WARNING_TICKS);
        }
        if (state.timer >= SWALLOW_TICKS && Captives.grab(mob, target, Captives.Hold.SWALLOW)) {
            state.timer = 0;
            sound(mob, SoundEvents.PLAYER_BURP, 0.5F);
        }
    }

    @Override
    public void carry(Mob mob, ServerPlayer captive, PowerState state) {
        if (mob instanceof Camel camel && camel.isCamelSitting()) camel.standUpInstantly();
        if (++state.timer % 20 == 0) {
            ServerLevel level = (ServerLevel) mob.level();
            captive.hurtServer(level, level.damageSources().indirectMagic(mob, mob), damage);
            sound(mob, SoundEvents.CAMEL_EAT, 0.6F);
        }
    }
}
