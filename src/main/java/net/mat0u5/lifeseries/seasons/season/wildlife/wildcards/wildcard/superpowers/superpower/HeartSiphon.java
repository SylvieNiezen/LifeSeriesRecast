package net.mat0u5.lifeseries.seasons.season.wildlife.wildcards.wildcard.superpowers.superpower;

//? if >= 26.1 {
import net.mat0u5.lifeseries.seasons.season.wildlife.wildcards.wildcard.superpowers.Superpower;
import net.mat0u5.lifeseries.seasons.season.wildlife.wildcards.wildcard.superpowers.Superpowers;
import net.mat0u5.lifeseries.utils.interfaces.IPlayer;
import net.mat0u5.lifeseries.utils.player.PlayerUtils;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.phys.Vec3;
import java.util.ArrayList;
import java.util.List;

public class HeartSiphon extends Superpower {
    private static final double RADIUS = 5.0;
    private static final int CYCLE_TICKS = 10 * 20;   
    private static final int WINDOW_TICKS = 3 * 20;   
    private static final int FLIGHT_TICKS = 10;       
    private static final int MAX_DRAINS = 10;          
    private static final float MAX_ABSORPTION = 20.0F; 

    private static class Heart {
        final Vec3 start;
        int age = 0;
        Heart(Vec3 start) { this.start = start; }
    }

    private final List<Heart> hearts = new ArrayList<>();
    private int ticks = 0;
    private float drainedTotal = 0;   // health points (2 = one heart)
    private float granted = 0;        // absorption this power is currently giving
    private float lastHealth = 0;
    private int drains = 0;

    public HeartSiphon(ServerPlayer player) {
        super(player);
    }

    @Override
    public Superpowers getSuperpower() {
        return Superpowers.HEART_SIPHON;
    }

    @Override
    public int getCooldownMillis() {
        return 0;
    }

    private boolean windowOpen() {
        return ticks % CYCLE_TICKS >= CYCLE_TICKS - WINDOW_TICKS;
    }

    // Every press during the window drains once, so there is no normal cooldown
    @Override
    public KeyPressResult onKeyPressed() {
        ServerPlayer player = getPlayer();
        if (player == null) return KeyPressResult.ACTIVATED;
        if (!windowOpen()) {
            int seconds = (CYCLE_TICKS - WINDOW_TICKS - ticks % CYCLE_TICKS) / 20 + 1;
            PlayerUtils.displayMessageToPlayer(player, Component.literal("Siphon ready in " + seconds + "s"), 30);
            return KeyPressResult.ACTIVATED;
        }
        siphon(player);
        return KeyPressResult.ACTIVATED;
    }

    private void siphon(ServerPlayer owner) {
        if (drains >= MAX_DRAINS) return;
        ServerLevel level = (ServerLevel) owner.level();
        float drained = 0;
        for (ServerPlayer target : PlayerUtils.getAllPlayers()) {
            if (target == owner || target.level() != level || target.isSpectator() || target.isCreative()) continue;
            if (!((IPlayer) target).ls$isAlive() || target.distanceToSqr(owner) > RADIUS * RADIUS) continue;
            // Half a heart, never going below half a heart
            float amount = Math.min(1.0F, target.getHealth() - 1.0F);
            if (amount <= 0) continue;
            target.setHealth(target.getHealth() - amount);
            drained += amount;
            level.sendParticles(ParticleTypes.HEART, target.getX(), target.getY() + 1.2, target.getZ(), 3, 0.3, 0.3, 0.3, 0.0);
            level.playSound(null, target.getX(), target.getY(), target.getZ(), SoundEvents.PLAYER_HURT, SoundSource.PLAYERS, 0.6F, 1.2F);
            hearts.add(new Heart(target.position().add(0, 1.0, 0)));
        }
        if (drained <= 0) return;
        drains++;

        // Every full heart drained gives half an absorption heart
        drainedTotal += drained;
        float gain = (float) Math.floor(drainedTotal / 2.0F);
        if (gain <= 0) return;
        drainedTotal -= gain * 2.0F;
        granted = Math.min(MAX_ABSORPTION, granted + gain);
        applyAbsorption(owner);
    }

    private void applyAbsorption(ServerPlayer owner) {
        // Each effect level allows 4 health points (2 hearts) of absorption
        int amplifier = Math.max(0, (int) Math.ceil(granted / 4.0F) - 1);
        owner.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, MobEffectInstance.INFINITE_DURATION, amplifier, false, false, true));
        owner.setAbsorptionAmount(granted);
    }

    @Override
    public void tick() {
        ServerPlayer owner = getPlayer();
        if (owner == null) return;
        if (!((IPlayer) owner).ls$isAlive() || owner.isDeadOrDying()) {
            removeAbsorption(owner);
            hearts.clear();
            return;
        }

        // Any damage, to health or absorption, removes all of the absorption hearts
        if (granted > 0 && (owner.getAbsorptionAmount() < granted || owner.getHealth() < lastHealth)) {
            removeAbsorption(owner);
        }
        lastHealth = owner.getHealth();

        ticks++;
        if (!windowOpen()) drains = 0;
        if (ticks % CYCLE_TICKS == CYCLE_TICKS - WINDOW_TICKS) {
            PlayerUtils.displayMessageToPlayer(owner, Component.literal("Siphon ready!"), WINDOW_TICKS);
        }
        moveHearts(owner);
    }

    private void moveHearts(ServerPlayer owner) {
        ServerLevel level = (ServerLevel) owner.level();
        Vec3 end = owner.position().add(0, 1.0, 0);
        hearts.removeIf(heart -> {
            heart.age++;
            Vec3 point = heart.start.lerp(end, (double) heart.age / FLIGHT_TICKS);
            level.sendParticles(ParticleTypes.HEART, point.x, point.y, point.z, 1, 0.0, 0.0, 0.0, 0.0);
            return heart.age >= FLIGHT_TICKS;
        });
    }

    private void removeAbsorption(ServerPlayer owner) {
        if (granted <= 0) return;
        granted = 0;
        drainedTotal = 0;
        owner.removeEffect(MobEffects.ABSORPTION);
    }

    @Override
    public void deactivate() {
        ServerPlayer owner = getPlayer();
        if (owner != null) removeAbsorption(owner);
        hearts.clear();
        super.deactivate();
    }
}
//?}