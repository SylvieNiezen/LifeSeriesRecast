package net.mat0u5.lifeseries.seasons.season.wildlife.wildcards.wildcard.passiveaggressive;

import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.Vec3;

import java.util.function.Supplier;

public abstract class MobPower {
    protected final double speed;
    protected final float damage;
    protected final double knockback;
    protected final int cooldownTicks;
    protected final int windupTicks;
    private Supplier<MobEffectInstance>[] effects;

    protected MobPower(double speed, float damage, double knockback, int cooldownTicks, int windupTicks) {
        this.speed = speed;
        this.damage = damage;
        this.knockback = knockback;
        this.cooldownTicks = cooldownTicks;
        this.windupTicks = windupTicks;
    }

    @SafeVarargs
    public final MobPower with(Supplier<MobEffectInstance>... effects) {
        this.effects = effects;
        return this;
    }

    public double range() {
        return 12.0;
    }

    public double noticeRange() {
        return Math.min(range(), 12.0);
    }

    public boolean canTarget(Mob mob, ServerPlayer player) {
        return true;
    }

    public void tick(Mob mob, PowerState state) {
    }

    public void shutdown(Mob mob, PowerState state) {
    }

    public void carry(Mob mob, ServerPlayer captive, PowerState state) {
    }

    public void move(Mob mob, ServerPlayer target, PowerState state) {
        if (state.windup > 0) {
            mob.getNavigation().stop();
            return;
        }
        follow(mob, target, state, speed);
    }

    public void act(Mob mob, ServerPlayer target, PowerState state) {
        if (state.windup > 0) {
            face(mob, target);
            winding(mob, target, state);
            if (--state.windup == 0) strike(mob, target, state);
        } else if (state.cooldown <= 0 && canStart(mob, target, state)) {
            state.windup = windupTicks;
            signal(mob, target, state);
        }
    }

    protected boolean canStart(Mob mob, ServerPlayer target, PowerState state) {
        return false;
    }

    protected void signal(Mob mob, ServerPlayer target, PowerState state) {
    }

    protected void winding(Mob mob, ServerPlayer target, PowerState state) {
    }

    protected void strike(Mob mob, ServerPlayer target, PowerState state) {
    }

    public void stop(Mob mob, PowerState state) {
        state.windup = 0;
        state.dashTicks = 0;
        state.timer = 0;
    }

    protected static void follow(Mob mob, ServerPlayer target, PowerState state, double speed) {
        mob.getLookControl().setLookAt(target, 30.0F, 30.0F);
        if (state.path == null || mob.tickCount >= state.nextPathTick) {
            state.path = mob.getNavigation().createPath(target, 1);
            state.nextPathTick = mob.tickCount + 10 + mob.getRandom().nextInt(10);
        }
        if (state.path != null) {
            mob.getNavigation().moveTo(state.path, speed);
        }
    }

    protected static void face(Mob mob, ServerPlayer target) {
        mob.getLookControl().setLookAt(target, 60.0F, 60.0F);
        turn(mob, target.position().subtract(mob.position()));
    }

    protected static void turn(Mob mob, Vec3 direction) {
        float yaw = (float) Math.toDegrees(Math.atan2(-direction.x, direction.z));
        mob.setYRot(yaw);
        mob.setYBodyRot(yaw);
    }

    protected static boolean isTouching(Mob mob, ServerPlayer target, double reach) {
        return mob.getBoundingBox().inflate(reach).intersects(target.getBoundingBox());
    }

    protected static boolean isWithin(Mob mob, ServerPlayer target, double distance) {
        return mob.distanceToSqr(target) < distance * distance;
    }

    protected boolean hit(Mob mob, ServerPlayer target) {
        ServerLevel level = (ServerLevel) mob.level();
        DamageSource source = level.damageSources().mobAttack(mob);
        if (!target.hurtServer(level, source, damage)) return false;
        if (knockback > 0) {
            target.knockback(knockback, mob.getX() - target.getX(), mob.getZ() - target.getZ(), source, damage);
        }
        if (effects != null) {
            for (Supplier<MobEffectInstance> effect : effects) {
                target.addEffect(effect.get(), mob);
            }
        }
        target.syncVelocity = true;
        return true;
    }

    protected static void launch(ServerPlayer target, double x, double y, double z) {
        target.push(x, y, z);
        target.syncVelocity = true;
    }

    protected static void sound(Mob mob, SoundEvent sound) {
        sound(mob, sound, 1.0F);
    }

    protected static void sound(Mob mob, SoundEvent sound, float pitch) {
        mob.playSound(sound, 1.0F, pitch);
    }

    protected static void particles(Mob mob, ParticleOptions particle, Vec3 pos, int count, double spread) {
        ((ServerLevel) mob.level()).sendParticles(particle, pos.x, pos.y, pos.z, count, spread, spread, spread, 0.02);
    }

    protected static Vec3 nose(Mob mob) {
        Vec3 forward = Vec3.directionFromRotation(0.0F, mob.yBodyRot);
        return mob.position().add(forward.scale(mob.getBbWidth() * 0.7)).add(0.0, mob.getBbHeight() * 0.6, 0.0);
    }
}
