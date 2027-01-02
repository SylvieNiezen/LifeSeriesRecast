package net.mat0u5.lifeseries.seasons.season.wildlife.wildcards.wildcard.passiveaggressive;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.phys.Vec3;

public class TonguePower extends MobPower {
    private static final double REACH = 7.0;

    public TonguePower() {
        super(1.2, 2.0F, 0.0, 60, 20);
    }

    @Override
    public void act(Mob mob, ServerPlayer target, PowerState state) {
        if (state.timer > 0) {
            face(mob, target);
            if (--state.timer == 0) mob.setPose(Pose.STANDING);
            return;
        }
        super.act(mob, target, state);
    }

    @Override
    protected boolean canStart(Mob mob, ServerPlayer target, PowerState state) {
        return isWithin(mob, target, REACH) && mob.hasLineOfSight(target);
    }

    @Override
    protected void signal(Mob mob, ServerPlayer target, PowerState state) {
        mob.setPose(Pose.CROAKING);
        sound(mob, SoundEvents.FROG_AMBIENT);
    }

    @Override
    protected void strike(Mob mob, ServerPlayer target, PowerState state) {
        state.cooldown = cooldownTicks;
        if (!isWithin(mob, target, REACH + 1.0) || !mob.hasLineOfSight(target)) {
            mob.setPose(Pose.STANDING);
            return;
        }
        mob.setPose(Pose.USING_TONGUE);
        state.timer = 10;
        MobAnimations.play(mob, MobAnimation.TONGUE, 10, mob.distanceTo(target));
        sound(mob, SoundEvents.FROG_TONGUE);
        if (hit(mob, target)) {
            Vec3 pull = mob.position().subtract(target.position()).scale(0.18);
            launch(target, pull.x, 0.25 + pull.y * 0.5, pull.z);
        }
    }

    @Override
    public void stop(Mob mob, PowerState state) {
        mob.setPose(Pose.STANDING);
        super.stop(mob, state);
    }
}
