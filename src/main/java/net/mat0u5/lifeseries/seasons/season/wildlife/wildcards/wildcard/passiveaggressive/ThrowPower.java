package net.mat0u5.lifeseries.seasons.season.wildlife.wildcards.wildcard.passiveaggressive;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

public abstract class ThrowPower extends MobPower {
    protected ThrowPower(float damage, double knockback, int cooldownTicks, int windupTicks) {
        super(1.1, damage, knockback, cooldownTicks, windupTicks);
    }

    protected double throwRange() {
        return 11.0;
    }

    @Override
    public void move(Mob mob, ServerPlayer target, PowerState state) {
        if (state.windup > 0 || isWithin(mob, target, throwRange() - 3.0) && mob.hasLineOfSight(target)) {
            mob.getNavigation().stop();
            mob.getLookControl().setLookAt(target, 30.0F, 30.0F);
            return;
        }
        follow(mob, target, state, speed);
    }

    @Override
    protected boolean canStart(Mob mob, ServerPlayer target, PowerState state) {
        return isWithin(mob, target, throwRange()) && mob.hasLineOfSight(target);
    }

    @Override
    protected void strike(Mob mob, ServerPlayer target, PowerState state) {
        state.cooldown = cooldownTicks;
        shoot(mob, target, state);
    }

    protected abstract void shoot(Mob mob, ServerPlayer target, PowerState state);

    protected static void launchAt(Mob mob, ServerPlayer target, Projectile projectile, float velocity, double arc) {
        double x = target.getX() - mob.getX();
        double y = target.getY(0.4) - projectile.getY();
        double z = target.getZ() - mob.getZ();
        projectile.shoot(x, y + Math.sqrt(x * x + z * z) * arc, z, velocity, 2.0F);
        mob.level().addFreshEntity(projectile);
    }

    protected boolean struck(MobShot shot, Mob mob, ServerPlayer player) {
        ServerLevel level = (ServerLevel) mob.level();
        DamageSource source = level.damageSources().thrown(shot, mob);
        if (!player.hurtServer(level, source, damage)) return false;
        Vec3 motion = shot.getDeltaMovement();
        if (knockback > 0) player.knockback(knockback, -motion.x, -motion.z, source, damage);
        player.syncVelocity = true;
        return true;
    }

    protected static void hold(Mob mob, PowerState state, ItemStack stack) {
        if (state.held == null) {
            state.held = mob.getItemBySlot(EquipmentSlot.MAINHAND);
            state.heldChance = mob.getDropChances().byEquipment(EquipmentSlot.MAINHAND);
        }
        mob.setDropChance(EquipmentSlot.MAINHAND, 0.0F);
        mob.setItemSlot(EquipmentSlot.MAINHAND, stack);
    }

    protected static void release(Mob mob, PowerState state) {
        if (state.held == null) return;
        mob.setItemSlot(EquipmentSlot.MAINHAND, state.held);
        mob.setDropChance(EquipmentSlot.MAINHAND, state.heldChance);
        state.held = null;
    }

    @Override
    public void stop(Mob mob, PowerState state) {
        release(mob, state);
        super.stop(mob, state);
    }
}
