package net.mat0u5.lifeseries.seasons.season.wildlife.wildcards.wildcard.passiveaggressive;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.Vec3;

public class ChargePower extends MobPower {
    protected static final int DASH_TICKS = 16;
    private final double dashSpeed;

    public ChargePower(double speed, float damage, double knockback, int cooldownTicks, double dashSpeed) {
        this(speed, damage, knockback, cooldownTicks, dashSpeed, 22);
    }

    protected ChargePower(double speed, float damage, double knockback, int cooldownTicks, double dashSpeed,
                          int windupTicks) {
        super(speed, damage, knockback, cooldownTicks, windupTicks);
        this.dashSpeed = dashSpeed;
    }

    @Override
    public void move(Mob mob, ServerPlayer target, PowerState state) {
        if (state.dashTicks > 0) {
            mob.getNavigation().stop();
            return;
        }
        super.move(mob, target, state);
    }

    @Override
    public void act(Mob mob, ServerPlayer target, PowerState state) {
        if (state.dashTicks <= 0) {
            super.act(mob, target, state);
            return;
        }
        state.dashTicks--;
        Vec3 direction = state.dashDirection;
        turn(mob, direction);
        mob.setDeltaMovement(direction.x * dashSpeed, mob.getDeltaMovement().y, direction.z * dashSpeed);
        if (mob.horizontalCollision && mob.onGround()) mob.getJumpControl().jump();
        if (isTouching(mob, target, 0.3)) {
            if (hit(mob, target)) sound(mob, SoundEvents.GOAT_RAM_IMPACT);
            state.dashTicks = 0;
        }
        if (state.dashTicks == 0) end(mob, state);
    }

    @Override
    protected boolean canStart(Mob mob, ServerPlayer target, PowerState state) {
        return mob.onGround() && isWithin(mob, target, 8.0) && mob.hasLineOfSight(target);
    }

    @Override
    protected void signal(Mob mob, ServerPlayer target, PowerState state) {
        sound(mob, SoundEvents.GOAT_PREPARE_RAM);
        MobAnimations.play(mob, MobAnimation.HEAD_DOWN, windupTicks + DASH_TICKS);
    }

    @Override
    protected void winding(Mob mob, ServerPlayer target, PowerState state) {
        if (state.windup % 4 == 0) particles(mob, ParticleTypes.POOF, mob.position().add(0.0, 0.1, 0.0), 4, 0.3);
    }

    @Override
    protected void strike(Mob mob, ServerPlayer target, PowerState state) {
        Vec3 offset = target.position().subtract(mob.position());
        state.dashDirection = new Vec3(offset.x, 0.0, offset.z).normalize();
        state.dashTicks = DASH_TICKS;
    }

    @Override
    public void stop(Mob mob, PowerState state) {
        if (state.windup > 0 || state.dashTicks > 0) end(mob, state);
        super.stop(mob, state);
    }

    protected void end(Mob mob, PowerState state) {
        state.cooldown = cooldownTicks;
    }
}
