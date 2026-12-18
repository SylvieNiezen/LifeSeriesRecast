package net.mat0u5.lifeseries.seasons.season.wildlife.wildcards.wildcard;

import net.mat0u5.lifeseries.seasons.season.wildlife.wildcards.Wildcard;
import net.mat0u5.lifeseries.seasons.season.wildlife.wildcards.Wildcards;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import static net.mat0u5.matlib.MatLib.server;

public class GravitySwap extends Wildcard {

    // Timing.
    private static final int RAMP_DOWN_TICKS = 20 * 60 * 90;
    private static final int REVERSE_TICKS = 20 * 60 * 60;
    private static final int FLIP_DELAY_TICKS = 20 * 20;
    private static final int SPAWN_GRACE_TICKS = 20 * 30;

    // Chat messages.
    private static final String MESSAGE_1 = "The watchers whisper: the wildcard is becoming unstable...";
    private static final String MESSAGE_2 = "The watchers warn: it has destabilised. Take cover!";
    private static final String MESSAGE_FLIP = "The world turns over.";

    // Gravity strength.
    private static final double HEAVY = 4.0;
    // Old curve at 45 minutes. Don't go below 0.04 or players can't touch the floor.
    private static final double LIGHT = 0.0632;
    // Old curve at 30 minutes.
    private static final double REVERSE_START = 0.0532;
    private static final double REVERSE_MAX = 1.5;

    // Jump strength multiplier.
    private static final double JUMP_MAX = 1.0;

    // Height where players start suffocating.
    private static final double SPACE_Y = 330;

    private static final int REFRESH_INTERVAL = 20;

    private static final Identifier MODIFIER_ID =
            Identifier.fromNamespaceAndPath("lifeseries", "gravity_swap");

    // Used by the command.
    private static GravitySwap instance;

    private int rampTicks = 0;
    private int reverseTicks = 0;
    private int flipCountdown = 0;
    private boolean flipped = false;
    private double multiplier = HEAVY;

    // Air left in space.
    private final Map<UUID, Integer> spaceAir = new HashMap<>();

    public GravitySwap() {
        instance = this;
    }

    public static GravitySwap getInstance() {
        return instance;
    }

    @Override
    public Wildcards getType() {
        return Wildcards.GRAVITY_SWAP;
    }

    @Override
    public void activate() {
        super.activate();
        resetState();
        applyToAllPlayers();
    }

    @Override
    public void deactivate() {
        super.deactivate();
        removeFromAllPlayers();
        resetState();
    }

    private void resetState() {
        rampTicks = 0;
        reverseTicks = 0;
        flipCountdown = 0;
        flipped = false;
        spaceAir.clear();
        multiplier = currentMultiplier();
    }

    // Starts the flip countdown.
    public String triggerFlip() {
        if (!active) return "The gravity swap wildcard isn't active.";
        if (flipped) return "Gravity has already flipped.";
        if (flipCountdown > 0) return "The flip is already counting down.";
        flipCountdown = FLIP_DELAY_TICKS;
        return null;
    }

    // Used for testing.
    public String skipMinutes(int minutes) {
        if (!active) return "The gravity swap wildcard isn't active.";
        int ticks = minutes * 20 * 60;
        if (flipped) reverseTicks += ticks;
        else rampTicks += ticks;
        multiplier = currentMultiplier();
        applyToAllPlayers();
        return null;
    }

    public String statusText() {
        if (!active) return "Not active.";
        String phase = flipped ? "flipped (rising)" : (flipCountdown > 0 ? "flip counting down" : "falling-to-floating");
        return String.format("Phase: %s | gravity: %.4fx vanilla | ramp: %d/%d min | reverse: %d/%d min",
                phase, multiplier,
                rampTicks / 1200, RAMP_DOWN_TICKS / 1200,
                reverseTicks / 1200, REVERSE_TICKS / 1200);
    }

    @Override
    public void tickSessionOn() {
        if (!active) return;

        // Only counts during sessions.
        if (flipped) reverseTicks++;
        else rampTicks++;

        multiplier = currentMultiplier();
    }

    @Override
    public void tick() {
        if (!active || server == null) return;

        // Run the flip countdown.
        if (flipCountdown > 0) {
            if (flipCountdown == FLIP_DELAY_TICKS) broadcast(MESSAGE_1);
            else if (flipCountdown == FLIP_DELAY_TICKS / 2) broadcast(MESSAGE_2);

            flipCountdown--;
            if (flipCountdown == 0) performFlip();
        }

        int serverTick = server.getTickCount();

        // Refresh players once a second.
        if (serverTick % REFRESH_INTERVAL == 0) {
            applyToAllPlayers();
        }

        // Suffocate players in space.
        if (multiplier < 0) {
            for (ServerPlayer player : server.getPlayerList().getPlayers()) {
                if (!player.isSpectator() && player.getY() > SPACE_Y && !inSpawnGrace(player)) {
                    suffocate(player);
                } else {
                    spaceAir.remove(player.getUUID());
                }
            }
        }
    }

    private void performFlip() {
        flipped = true;
        reverseTicks = 0;
        multiplier = currentMultiplier();
        applyToAllPlayers();
        broadcast(MESSAGE_FLIP);
    }

    private double currentMultiplier() {
        if (flipped) {
            // i think this rise feels smoother.
            double p = Math.min(1.0, reverseTicks / (double) REVERSE_TICKS);
            return -lerpLog(REVERSE_START, REVERSE_MAX, p);
        }
        // Heavy to light, then stays light until the flip.
        double p = Math.min(1.0, rampTicks / (double) RAMP_DOWN_TICKS);
        return lerpLog(HEAVY, LIGHT, p);
    }

    // Blends values on log so change feels better i think 
    private static double lerpLog(double from, double to, double progress) {
        return from * Math.pow(to / from, progress);
    }

    private void applyToAllPlayers() {
        if (server == null) return;
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            // Normal gravity for a while after respawning.
            double gravity = inSpawnGrace(player) ? 1.0 : multiplier;
            setScaled(player, Attributes.GRAVITY, gravity);

            // Less fall damage when grav is low.
            double fallScale = multiplier > 0 ? Math.min(1.0, multiplier) : 1.0;
            setScaled(player, Attributes.FALL_DAMAGE_MULTIPLIER, fallScale);

            // Jump follows grav.
            setScaled(player, Attributes.JUMP_STRENGTH, jumpScale(gravity));
        }
    }

    // Respawn resets the tick count.
    private boolean inSpawnGrace(ServerPlayer player) {
        return multiplier < 0 && player.tickCount < SPAWN_GRACE_TICKS;
    }

    private void removeFromAllPlayers() {
        if (server == null) return;
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            remove(player, Attributes.GRAVITY);
            remove(player, Attributes.FALL_DAMAGE_MULTIPLIER);
            remove(player, Attributes.JUMP_STRENGTH);
        }
    }

    private double jumpScale(double gravity) {
        // Upside down, jumps about a block high.
        if (gravity < 0) return Math.sqrt(-gravity);
        if (gravity >= 1.0) return 1.0;

        // Jump gets stronger with low gravity.
        double t = Math.log(1.0 / gravity) / Math.log(1.0 / LIGHT);
        return 1.0 + (JUMP_MAX - 1.0) * Math.min(1.0, t);
    }

    // Sets the target attribute value.
    private void setScaled(ServerPlayer player, Holder<Attribute> attribute, double target) {
        AttributeInstance attributeInstance = player.getAttribute(attribute);
        if (attributeInstance == null) return;

        AttributeModifier existing = attributeInstance.getModifier(MODIFIER_ID);
        if (existing != null) {
            double current = existing.amount() + 1.0;
            // Skip if already close enough.
            if (Math.abs(target - current) <= Math.max(1e-4, Math.abs(target) * 0.05)) return;
        }

        attributeInstance.addOrUpdateTransientModifier(new AttributeModifier(
                MODIFIER_ID,
                target - 1.0,
                AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL
        ));
    }

    private void remove(ServerPlayer player, Holder<Attribute> attribute) {
        AttributeInstance attributeInstance = player.getAttribute(attribute);
        if (attributeInstance != null) attributeInstance.removeModifier(MODIFIER_ID);
    }

    private void suffocate(ServerPlayer player) {
        // Uses a separate air count because minecraft sucks and resets air supply every tick
        int air = spaceAir.getOrDefault(player.getUUID(), player.getMaxAirSupply()) - 1;
        if (air <= -20) {
            air = 0;
            // This might need changing?? It works most of the time but sometimes players don't take damage when they should so idrk, should be aight tho.
            player.hurtServer((ServerLevel) player.level(), player.damageSources().drown(), 2.0f);
        }
        spaceAir.put(player.getUUID(), air);
        player.setAirSupply(air);
    }

    private void broadcast(String message) {
        if (server == null) return;
        server.getPlayerList().broadcastSystemMessage(
                Component.literal(message).withStyle(ChatFormatting.DARK_PURPLE, ChatFormatting.ITALIC),
                false
        );
    }
}