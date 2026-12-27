package net.mat0u5.lifeseries.seasons.season.wildlife.wildcards.wildcard;

import net.mat0u5.lifeseries.seasons.season.wildlife.WildLifeConfig;
import net.mat0u5.lifeseries.seasons.season.wildlife.wildcards.Wildcard;
import net.mat0u5.lifeseries.seasons.season.wildlife.wildcards.Wildcards;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.network.chat.MutableComponent;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import net.mat0u5.matlib.config.entry.ConfigurableValue;

import static net.mat0u5.matlib.MatLib.server;

public class GravitySwap extends Wildcard {

    // Timing.
    private static final int RAMP_DOWN_TICKS = 20 * 60 * 90;
    private static final int REVERSE_TICKS = 20 * 60 * 60;
    private static final int FLIP_DELAY_TICKS = 20 * 18;
    private static final int SPAWN_GRACE_TICKS = 20 * 30;

    // Who says what, and how many ticks after /gravityswap flip. Voice 1 is dark purple, voice 2 is light purple.
    private record VoiceLine(int tick, int voice, String text) {}

    private static final List<VoiceLine> VOICE_LINES = List.of(
            new VoiceLine(0, 1, "I sense another disturbance, investigate for me."),
            new VoiceLine(20 * 5, 2, "There might be an issue, our integer handling didn't account for this."),
            new VoiceLine(20 * 8, 1, "What do you mean? I thought you had this under control?"),
            new VoiceLine(20 * 14, 2, "The world...")
    );

    // Said by voice 2 at the moment the flip happens.
    private static final String FLIP_LINE = "is flipping...";

    // Limits for the config settings. Below 0.04 players can't touch the floor, and above 2 the server rubber-bands them.
    private static final double MIN_SAFE_GRAVITY = 0.04;
    private static final double MAX_FLIPPED_GRAVITY = 2.0;
    private static final double MAX_NORMAL_GRAVITY = 20.0;

    // Jump strength multiplier at the lowest gravity. 1.0 means no change.
    private static final double JUMP_MAX = 1.0;

    // How high players can jump (in blocks) right after the flip, and at the end of it.
    private static final double JUMP_HEIGHT_START = 3.0;
    private static final double JUMP_HEIGHT_END = 0.8;

    // Height where players start suffocating.
    private static final double SPACE_Y = 330;

    private static final int REFRESH_INTERVAL = 20;

    private static final Identifier MODIFIER_ID =
            Identifier.fromNamespaceAndPath("lifeseries", "gravity_swap");

    // Dropped items currently falling upwards.
    private final java.util.Set<net.minecraft.world.entity.item.ItemEntity> flippedItems = new java.util.HashSet<>();

    // Used by the command to find this wildcard.
    private static GravitySwap instance;

    private int rampTicks = 0;
    private int reverseTicks = 0;
    private int flipCountdown = 0;
    private boolean flipped = false;
    private double multiplier = 1.0;

    // Air left for each player in space.
    private final Map<UUID, Integer> spaceAir = new HashMap<>();

    // Players who have already been told about the respawn protection.
    private final Map<UUID, ServerPlayer> pitied = new HashMap<>();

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
        applyToAll();
    }

    @Override
    public void deactivate() {
        super.deactivate();
        removeFromAll();
        resetState();
    }

    private void resetState() {
        rampTicks = 0;
        reverseTicks = 0;
        flipCountdown = 0;
        flipped = false;
        spaceAir.clear();
        pitied.clear();
        multiplier = currentMultiplier();
    }

    // Drowning damage with a custom death message.
    private DamageSource driftDamage(LivingEntity entity) {
        return new DamageSource(entity.damageSources().drown().typeHolder()) {
            @Override
            public Component getLocalizedDeathMessage(LivingEntity victim) {
                return Component.empty()
                        .append(victim.getDisplayName())
                        .append(Component.literal(" drifted too far from home."));
            }
        };
    }

    // Starts the flip countdown. Returns an error message, or null if it worked.
    public String triggerFlip() {
        if (!active) return "The gravity swap wildcard isn't active.";
        if (flipped) return "Gravity has already flipped.";
        if (flipCountdown > 0) return "The flip is already counting down.";
        flipCountdown = FLIP_DELAY_TICKS;
        return null;
    }

    // Moves the current phase forward. Used for testing.
    public String skipMinutes(int minutes) {
        if (!active) return "The gravity swap wildcard isn't active.";
        int ticks = minutes * 20 * 60;
        if (flipped) reverseTicks += ticks;
        else rampTicks += ticks;
        multiplier = currentMultiplier();
        applyToAll();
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

        // Only counts while the session is running.
        if (flipped) reverseTicks++;
        else rampTicks++;

        multiplier = currentMultiplier();
    }

    @Override
    public void tick() {
        if (!active || server == null) return;

        // Run the flip countdown.
        if (flipCountdown > 0) {
            int elapsed = FLIP_DELAY_TICKS - flipCountdown;
            for (VoiceLine line : VOICE_LINES) {
                if (line.tick() == elapsed) broadcastVoice(line.voice(), line.text());
            }

            flipCountdown--;
            if (flipCountdown == 0) performFlip();
        }

        // Tell respawned players about the protection.
        if (multiplier < 0) {
            pityRespawned();
        }

        if (multiplier < 0 && WildLifeConfig.get().WILDCARD_GRAVITYSWAP_FLIP_ITEMS.get()) liftItems();
        else releaseItems();

        int serverTick = server.getTickCount();

        // Refresh players and mobs once a second.
        if (serverTick % REFRESH_INTERVAL == 0) {
            for (LivingEntity entity : affectedEntities()) {
                apply(entity);

                // Mobs in space take damage too.
                if (multiplier < 0 && entity instanceof Mob && entity.getY() > SPACE_Y) {
                    entity.hurtServer((ServerLevel) entity.level(), driftDamage(entity), 2.0f);
                }
            }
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

    private void liftItems() {
        for (ServerLevel level : server.getAllLevels()) {
            for (Entity entity : level.getAllEntities()) {
                if (!(entity instanceof net.minecraft.world.entity.item.ItemEntity item)) continue;
                // Leave alone items that something else has already made weightless
                if (item.isNoGravity() && !flippedItems.contains(item)) continue;
                flippedItems.add(item);
                item.setNoGravity(true);
                var velocity = item.getDeltaMovement();
                double up = Math.min(0.5, velocity.y + 0.04 * -multiplier);
                item.setDeltaMovement(velocity.x, up, velocity.z);
                item.setOnGround(false);
                if (item.tickCount % 4 == 0) item.syncVelocity = true;
            }
        }
        flippedItems.removeIf(Entity::isRemoved);
    }

    private void releaseItems() {
        flippedItems.forEach(item -> item.setNoGravity(false));
        flippedItems.clear();
    }

    private void performFlip() {
        flipped = true;
        reverseTicks = 0;
        multiplier = currentMultiplier();
        applyToAll();
        broadcastVoice(2, FLIP_LINE);
    }

    private double currentMultiplier() {
        if (flipped) {
            // Gentle rise to strong rise.
            double p = Math.min(1.0, reverseTicks / (double) REVERSE_TICKS);
            return -lerpLog(reverseStart(), reverseMax(), p);
        }
        // Heavy to light, then stays light until the flip.
        double p = Math.min(1.0, rampTicks / (double) RAMP_DOWN_TICKS);
        return lerpLog(heavy(), light(), p);
    }

    // Settings from the config menu. They are kept in a safe range, so a bad number can't break the wildcard.
    private static double heavy() {
        return setting(WildLifeConfig.get().WILDCARD_GRAVITYSWAP_MAX_GRAVITY, 4.0, MIN_SAFE_GRAVITY, MAX_NORMAL_GRAVITY);
    }

    private static double light() {
        return setting(WildLifeConfig.get().WILDCARD_GRAVITYSWAP_MIN_GRAVITY, 0.0632, MIN_SAFE_GRAVITY, MAX_NORMAL_GRAVITY);
    }

    private static double reverseStart() {
        return setting(WildLifeConfig.get().WILDCARD_GRAVITYSWAP_FLIPPED_MIN_GRAVITY, 0.0532, MIN_SAFE_GRAVITY, MAX_FLIPPED_GRAVITY);
    }

    private static double reverseMax() {
        return setting(WildLifeConfig.get().WILDCARD_GRAVITYSWAP_FLIPPED_MAX_GRAVITY, 1.5, MIN_SAFE_GRAVITY, MAX_FLIPPED_GRAVITY);
    }

    private static double setting(ConfigurableValue<Double> value, double fallback, double min, double max) {
        Double number = value.get();
        if (number == null || number.isNaN()) return fallback;
        return Math.max(min, Math.min(max, number));
    }

    // Blends between two values on a log scale.
    private static double lerpLog(double from, double to, double progress) {
        return from * Math.pow(to / from, progress);
    }

    // Players and mobs that gravity applies to. This is a copy, so it's safe to damage them while looping.
    private List<LivingEntity> affectedEntities() {
        List<LivingEntity> entities = new ArrayList<>();
        if (server == null) return entities;

        entities.addAll(server.getPlayerList().getPlayers());
        for (ServerLevel level : server.getAllLevels()) {
            for (Entity entity : level.getAllEntities()) {
                // Mobs that already ignore gravity, like ghasts, are left alone.
                if (entity instanceof Mob mob && !mob.isRemoved() && !mob.isNoGravity()) {
                    entities.add(mob);
                }
            }
        }
        return entities;
    }

    private void applyToAll() {
        for (LivingEntity entity : affectedEntities()) {
            apply(entity);
        }
    }

    private void apply(LivingEntity entity) {
        // Normal gravity for a while after respawning, once gravity has flipped.
        double gravity = inSpawnGrace(entity) ? 1.0 : multiplier;
        setScaled(entity, Attributes.GRAVITY, gravity);

        // Less fall damage when gravity is low.
        double fallScale = multiplier > 0 ? Math.min(1.0, multiplier) : 1.0;
        setScaled(entity, Attributes.FALL_DAMAGE_MULTIPLIER, fallScale);

        // Jump strength follows gravity.
        setScaled(entity, Attributes.JUMP_STRENGTH, jumpScale(gravity));
    }

    // A respawned player is a new entity, so its tick count starts again from zero. Mobs don't get this.
    private boolean inSpawnGrace(LivingEntity entity) {
        return multiplier < 0 && entity instanceof ServerPlayer player && player.tickCount < SPAWN_GRACE_TICKS;
    }

    private void removeFromAll() {
        releaseItems();
        for (LivingEntity entity : affectedEntities()) {
            remove(entity, Attributes.GRAVITY);
            remove(entity, Attributes.FALL_DAMAGE_MULTIPLIER);
            remove(entity, Attributes.JUMP_STRENGTH);
        }
    }

    // Jump strength is only worked out again when gravity changes.
    private double cachedJumpGravity = Double.NaN;
    private double cachedJumpScale = 1.0;

    private double jumpScale(double gravity) {
        if (gravity >= 1.0) return 1.0;

        // Upside down, the jump height goes from JUMP_HEIGHT_START down to JUMP_HEIGHT_END.
        if (gravity < 0) {
            if (gravity != cachedJumpGravity) {
                double progress = Math.min(1.0, reverseTicks / (double) REVERSE_TICKS);
                double height = JUMP_HEIGHT_START + (JUMP_HEIGHT_END - JUMP_HEIGHT_START) * progress;

                // 0.08 is vanilla gravity and 0.42 is vanilla jump strength.
                cachedJumpScale = jumpStrengthFor(height, -gravity * 0.08) / 0.42;
                cachedJumpGravity = gravity;
            }
            return cachedJumpScale;
        }

        // Jump gets stronger as gravity drops below vanilla.
        double lightest = light();
        if (lightest >= 1.0) return 1.0;
        double t = Math.log(1.0 / gravity) / Math.log(1.0 / lightest);
        return 1.0 + (JUMP_MAX - 1.0) * Math.min(1.0, t);
    }

    // Finds the jump strength that reaches the given height at the given gravity.
    private static double jumpStrengthFor(double height, double gravity) {
        double low = 0.0;
        double high = 3.0;
        for (int i = 0; i < 30; i++) {
            double middle = (low + high) / 2.0;
            if (jumpHeight(middle, gravity) < height) low = middle;
            else high = middle;
        }
        return high;
    }

    // Steps through a jump the same way the game does, tick by tick.
    private static double jumpHeight(double strength, double gravity) {
        double height = 0.0;
        double velocity = strength;
        while (velocity > 0.0) {
            height += velocity;
            velocity = (velocity - gravity) * 0.98;
        }
        return height;
    }

    // Sets the attribute to its base value times the target.
    private void setScaled(LivingEntity entity, Holder<Attribute> attribute, double target) {
        AttributeInstance attributeInstance = entity.getAttribute(attribute);
        if (attributeInstance == null) return;

        AttributeModifier existing = attributeInstance.getModifier(MODIFIER_ID);
        if (existing != null) {
            double current = existing.amount() + 1.0;
            // Skip the update if it's already close enough.
            if (Math.abs(target - current) <= Math.max(1e-4, Math.abs(target) * 0.05)) return;
        }

        attributeInstance.addOrUpdateTransientModifier(new AttributeModifier(
                MODIFIER_ID,
                target - 1.0,
                AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL
        ));
    }

    private void remove(LivingEntity entity, Holder<Attribute> attribute) {
        AttributeInstance attributeInstance = entity.getAttribute(attribute);
        if (attributeInstance != null) attributeInstance.removeModifier(MODIFIER_ID);
    }

    private void suffocate(ServerPlayer player) {
        // Uses its own air count, because the game refills the normal one every tick.
        int air = spaceAir.getOrDefault(player.getUUID(), player.getMaxAirSupply()) - 1;
        if (air <= -20) {
            air = 0;
            // This method may need changing for different versions.
            player.hurtServer((ServerLevel) player.level(), driftDamage(player), 2.0f);
        }
        spaceAir.put(player.getUUID(), air);
        player.setAirSupply(air);
    }

    // The speaker's name uses the obfuscated style, so it keeps flickering into random characters.
    private void broadcastVoice(int voice, String text) {
        if (server == null) return;

        ChatFormatting color = voice == 1 ? ChatFormatting.DARK_PURPLE : ChatFormatting.LIGHT_PURPLE;
        String name = voice == 1 ? "Watcher" : "Observer";

        MutableComponent message = Component.literal("<").withStyle(color)
                .append(Component.literal(name).withStyle(color, ChatFormatting.OBFUSCATED))
                .append(Component.literal("> ").withStyle(color))
                .append(Component.literal(text).withStyle(color, ChatFormatting.ITALIC));

        server.getPlayerList().broadcastSystemMessage(message, false);
    }

    // Sent once to each player who respawns, or joins, after the flip.
    private void pityRespawned() {
        if (server == null) return;
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            if (!inSpawnGrace(player) || pitied.get(player.getUUID()) == player) continue;

            pitied.put(player.getUUID(), player);
            int seconds = SPAWN_GRACE_TICKS / 20;
            player.sendSystemMessage(Component
                    .literal("They take pity on you, gravity will affect you again in " + seconds + " seconds. Take cover.")
                    .withStyle(ChatFormatting.DARK_PURPLE, ChatFormatting.ITALIC));
        }
    }

    private void broadcast(String message) {
        if (server == null) return;
        server.getPlayerList().broadcastSystemMessage(
                Component.literal(message).withStyle(ChatFormatting.DARK_PURPLE, ChatFormatting.ITALIC),
                false
        );
    }
}