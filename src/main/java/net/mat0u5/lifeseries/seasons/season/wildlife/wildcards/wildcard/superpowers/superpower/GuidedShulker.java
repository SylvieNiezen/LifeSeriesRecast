
package net.mat0u5.lifeseries.seasons.season.wildlife.wildcards.wildcard.superpowers.superpower;

//? if >= 26.1 {
import net.mat0u5.lifeseries.seasons.season.wildlife.wildcards.wildcard.superpowers.Superpower;
import net.mat0u5.lifeseries.seasons.season.wildlife.wildcards.wildcard.superpowers.Superpowers;
import net.mat0u5.lifeseries.utils.interfaces.IPlayer;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.projectile.ShulkerBullet;
import net.minecraft.world.phys.Vec3;

public class GuidedShulker extends Superpower {
    // Blocks per tick (20 ticks a second)
    private static final double GUIDED_SPEED = 5.0 / 20.0;
    private static final double LAUNCHED_SPEED = 20.0 / 20.0;

    private ShulkerBullet bullet = null;
    private int ticks = 0;

    public GuidedShulker(ServerPlayer player) {
        super(player);
    }

    @Override
    public Superpowers getSuperpower() {
        return Superpowers.GUIDED_SHULKER;
    }

    @Override
    public int getCooldownMillis() {
        return 15000;
    }

    // First press summons, second press launches
    @Override
    public void activate() {
        ServerPlayer player = getPlayer();
        if (player == null) return;

        // If a guided bullet already exists, launch it.
        if (bullet != null && !bullet.isRemoved()) {
            launch(player);
            return;
        }

        ServerLevel level = (ServerLevel) player.level();
        ShulkerBullet newBullet = EntityTypes.SHULKER_BULLET.create(level, EntitySpawnReason.TRIGGERED);
        if (newBullet == null) return;

        Vec3 start = player.getEyePosition().add(player.getLookAngle().scale(1.5));
        newBullet.setPos(start.x, start.y, start.z);
        newBullet.setOwner(player);
        newBullet.setNoGravity(true);

        level.addFreshEntity(newBullet);
        level.playSound(null, start.x, start.y, start.z,
                SoundEvents.SHULKER_SHOOT, SoundSource.PLAYERS, 1.0F, 1.0F);

        bullet = newBullet;
        ticks = 0;
        active = true;
        triggerActivated();
    }

    private void launch(ServerPlayer player) {
        ShulkerBullet launchedBullet = bullet;

        launchedBullet.setDeltaMovement(player.getLookAngle().scale(LAUNCHED_SPEED));
        launchedBullet.syncVelocity = true;

        ServerLevel level = (ServerLevel) launchedBullet.level();
        level.sendParticles(ParticleTypes.WITCH,
                launchedBullet.getX(), launchedBullet.getY(), launchedBullet.getZ(),
                30, 0.25, 0.25, 0.25, 0.1);

        level.playSound(null,
                launchedBullet.getX(), launchedBullet.getY(), launchedBullet.getZ(),
                SoundEvents.SHULKER_SHOOT, SoundSource.PLAYERS, 1.0F, 1.6F);

        // Stop tracking the launched bullet.
        // It continues flying independently.
        bullet = null;
        ticks = 0;
        active = false;

        startCooldown();
    }

    private void startCooldown() {
        cooldown(getCooldownMillis());
        sendCooldownPacket();
    }

    @Override
    public void tick() {
        if (bullet == null) return;

        ServerPlayer player = getPlayer();

        // Bullet disappeared because it hit something or was punched.
        if (bullet.isRemoved()) {
            for (var hit : bullet.level().getEntitiesOfClass(
                    net.minecraft.world.entity.LivingEntity.class,
                    bullet.getBoundingBox().inflate(1.5))) {

                var effect = hit.getEffect(net.minecraft.world.effect.MobEffects.LEVITATION);

                if (effect != null && effect.getDuration() >= 198) {
                    hit.addEffect(new net.minecraft.world.effect.MobEffectInstance(
                            net.minecraft.world.effect.MobEffects.LEVITATION, 100, 2));
                }
            }

            startCooldown();
            clear();
            return;
        }

        ticks++;

        if (player == null || !((IPlayer) player).ls$isAlive()
                || player.level() != bullet.level()) {
            startCooldown();
            clear();
            return;
        }

        // Guide the bullet towards the player's current look direction.
        bullet.setDeltaMovement(player.getLookAngle().scale(GUIDED_SPEED));

        if (ticks % 3 == 0) {
            ((ServerLevel) bullet.level()).sendParticles(
                    ParticleTypes.WITCH,
                    bullet.getX(), bullet.getY(), bullet.getZ(),
                    1, 0.05, 0.05, 0.05, 0.0);
        }

        bullet.syncVelocity = true;
    }

    private void clear() {
        if (bullet != null && !bullet.isRemoved()) {
            bullet.discard();
        }

        bullet = null;
        ticks = 0;
        active = false;
    }

    @Override
    public void deactivate() {
        clear();
        super.deactivate();
    }
}
//?}
