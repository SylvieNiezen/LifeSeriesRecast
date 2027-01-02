package net.mat0u5.lifeseries.seasons.season.wildlife.wildcards.wildcard.passiveaggressive;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Mob;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class SleepPower extends MobPower {
    private static final double RADIUS = 3.0;
    private static final int ASLEEP_AT = 100;
    private static final int SLEEP_TICKS = 120;
    private static final Map<UUID, Drowsiness> DROWSINESS = new HashMap<>();

    private static final class Drowsiness {
        int amount;
        long lastSheepTime;
        long asleepUntil;
    }

    public SleepPower() {
        super(1.25, 4.0F, 0.4, 20, 10);
    }

    static void reset() {
        DROWSINESS.clear();
    }

    @Override
    public void move(Mob mob, ServerPlayer target, PowerState state) {
        if (isWithin(mob, target, 1.7)) {
            mob.getNavigation().stop();
            mob.getLookControl().setLookAt(target, 30.0F, 30.0F);
            return;
        }
        follow(mob, target, state, speed);
    }

    @Override
    public void act(Mob mob, ServerPlayer target, PowerState state) {
        long now = mob.level().getGameTime();
        Drowsiness drowsiness = DROWSINESS.computeIfAbsent(target.getUUID(), id -> new Drowsiness());
        if (now < drowsiness.asleepUntil) {
            super.act(mob, target, state);
            return;
        }
        state.windup = 0;
        if (mob.hurtTime > 0 && mob.getLastHurtByMob() == target) {
            drowsiness.amount = 0;
            target.removeEffect(MobEffects.NAUSEA);
            state.timer = 100;
        }
        if (state.timer > 0) {
            state.timer--;
            return;
        }
        if (!isWithin(mob, target, RADIUS)) return;

        if (now - drowsiness.lastSheepTime > 20) drowsiness.amount = 0;
        drowsiness.lastSheepTime = now;
        drowsiness.amount++;
        if (drowsiness.amount % 20 == 1) {
            sound(mob, SoundEvents.SHEEP_AMBIENT);
            target.addEffect(new MobEffectInstance(MobEffects.NAUSEA, 140, 0), mob);
        }
        if (drowsiness.amount >= ASLEEP_AT) {
            drowsiness.amount = 0;
            drowsiness.asleepUntil = now + SLEEP_TICKS;
            target.removeEffect(MobEffects.NAUSEA);
            target.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, SLEEP_TICKS, 0), mob);
            target.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, SLEEP_TICKS, 3), mob);
        }
    }

    @Override
    protected boolean canStart(Mob mob, ServerPlayer target, PowerState state) {
        return isWithin(mob, target, 2.2);
    }

    @Override
    protected void signal(Mob mob, ServerPlayer target, PowerState state) {
        MobAnimations.play(mob, MobAnimation.HEAD_DOWN, windupTicks + 4);
    }

    @Override
    protected void strike(Mob mob, ServerPlayer target, PowerState state) {
        state.cooldown = cooldownTicks;
        if (isWithin(mob, target, 2.4)) hit(mob, target);
    }
}
