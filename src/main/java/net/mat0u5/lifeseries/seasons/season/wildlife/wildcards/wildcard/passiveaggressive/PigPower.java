package net.mat0u5.lifeseries.seasons.season.wildlife.wildcards.wildcard.passiveaggressive;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.Vec3;

public class PigPower extends MobPower {
    private static final int FLEE_TICKS = 120;
    private static final int SHY_TICKS = 6000;

    public PigPower() {
        super(1.0, 4.0F, 0.1, 600, 16);
    }

    @Override
    public double range() {
        return 20.0;
    }

    @Override
    public double noticeRange() {
        return 16.0;
    }

    @Override
    public boolean canTarget(Mob mob, ServerPlayer player) {
        return !mob.isBaby() && !mob.isVehicle();
    }

    @Override
    public void move(Mob mob, ServerPlayer target, PowerState state) {
        if (state.fleeTicks > 0 || state.cooldown > 0 || !canTarget(mob, target)) return;
        if (state.windup > 0 || isWatchedBy(mob, target)) {
            mob.getNavigation().stop();
            state.path = null;
            return;
        }
        if (state.path == null || state.path.isDone() || mob.tickCount >= state.nextPathTick) {
            Vec3 look = target.getLookAngle();
            Vec3 behind = target.position().subtract(new Vec3(look.x, 0.0, look.z).normalize().scale(0.9));
            state.path = mob.getNavigation().createPath(BlockPos.containing(behind), 0);
            state.nextPathTick = mob.tickCount + 8;
        }
        if (state.path != null) mob.getNavigation().moveTo(state.path, speed);
    }

    @Override
    public void act(Mob mob, ServerPlayer target, PowerState state) {
        if (state.fleeTicks <= 0) super.act(mob, target, state);
    }

    @Override
    public void tick(Mob mob, PowerState state) {
        if (state.fleeTicks <= 0) return;
        FoxPower.flee(mob, state);
        if (state.fleeTicks <= 0) vanish(mob);
    }

    private static void vanish(Mob mob) {
        if (mob.hasCustomName() || mob.isSaddled() || mob.isPassenger() || mob.isVehicle() || mob.isLeashed()) return;
        particles(mob, ParticleTypes.POOF, mob.position().add(0.0, 0.5, 0.0), 20, 0.3);
        mob.discard();
    }

    private static boolean isWatchedBy(Mob mob, ServerPlayer player) {
        Vec3 toMob = mob.position().add(0.0, mob.getBbHeight() * 0.5, 0.0).subtract(player.getEyePosition());
        return player.getViewVector(1.0F).dot(toMob.normalize()) > 0.5 && player.hasLineOfSight(mob);
    }

    @Override
    protected boolean canStart(Mob mob, ServerPlayer target, PowerState state) {
        return canTarget(mob, target) && isTouching(mob, target, 0.9) && !isWatchedBy(mob, target);
    }

    @Override
    protected void signal(Mob mob, ServerPlayer target, PowerState state) {
        sound(mob, oink(), 0.5F);
        MobAnimations.play(mob, MobAnimation.HEAD_DOWN, windupTicks);
    }

    @Override
    protected void strike(Mob mob, ServerPlayer target, PowerState state) {
        state.cooldown = cooldownTicks;
        state.path = null;
        if (!isTouching(mob, target, 1.4) || !hit(mob, target)) return;
        BloodTrails.bleed(target, mob);
        sound(mob, oink(), 1.6F);
        state.cooldown = SHY_TICKS;
        state.fleeTicks = FLEE_TICKS;
        state.anchor = target.position();
    }

    private static SoundEvent oink() {
        return SoundEvent.createVariableRangeEvent(Identifier.parse("minecraft:entity.pig.ambient"));
    }
}
