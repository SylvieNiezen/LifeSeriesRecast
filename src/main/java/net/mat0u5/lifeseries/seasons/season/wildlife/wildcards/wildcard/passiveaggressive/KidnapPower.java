package net.mat0u5.lifeseries.seasons.season.wildlife.wildcards.wildcard.passiveaggressive;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.animal.equine.AbstractHorse;
import net.minecraft.world.phys.Vec3;

public abstract class KidnapPower extends MobPower {
    protected final SoundEvent warning;

    protected KidnapPower(SoundEvent warning) {
        super(1.25, 0.0F, 0.0, 60, 24);
        this.warning = warning;
    }

    @Override
    public double range() {
        return 16.0;
    }

    @Override
    public boolean canTarget(Mob mob, ServerPlayer player) {
        return !mob.isBaby() && !mob.isVehicle() && !mob.isPassenger() && !Captives.isCaptive(player);
    }

    @Override
    public void move(Mob mob, ServerPlayer target, PowerState state) {
        if (state.cooldown <= 0 && canTarget(mob, target)) super.move(mob, target, state);
    }

    @Override
    protected boolean canStart(Mob mob, ServerPlayer target, PowerState state) {
        return canTarget(mob, target) && isWithin(mob, target, 2.6);
    }

    @Override
    protected void signal(Mob mob, ServerPlayer target, PowerState state) {
        if (mob instanceof AbstractHorse horse) horse.setStanding(windupTicks);
        sound(mob, warning, 0.8F);
    }

    @Override
    protected void strike(Mob mob, ServerPlayer target, PowerState state) {
        state.cooldown = cooldownTicks;
        if (mob instanceof AbstractHorse horse) horse.clearStanding();
        if (!canTarget(mob, target) || !isWithin(mob, target, 3.5)) return;
        Vec3 look = target.getLookAngle();
        Vec3 away = new Vec3(-look.x, 0.0, -look.z);
        if (!Captives.grab(mob, target, Captives.Hold.MOUNT)) return;
        state.dashDirection = away.lengthSqr() < 0.01 ? new Vec3(1.0, 0.0, 0.0) : away.normalize();
        state.path = null;
        state.route = null;
        state.lastPos = null;
        state.goal = null;
        state.phase = 0;
        state.age = 0;
        state.nextPathTick = 0;
        sound(mob, warning, 1.2F);
    }

    @Override
    public void carry(Mob mob, ServerPlayer captive, PowerState state) {
        if (mob instanceof AbstractHorse horse) {
            horse.setEating(false);
            if (horse.isStanding()) horse.clearStanding();
        }
    }
}
