package net.mat0u5.lifeseries.seasons.season.wildlife.wildcards.wildcard;

import net.mat0u5.lifeseries.LifeSeries;
import net.mat0u5.lifeseries.network.LifeSeriesNetworkHandlerServer;
import net.mat0u5.lifeseries.seasons.season.wildlife.WildLifeConfig;
import net.mat0u5.lifeseries.seasons.season.wildlife.wildcards.Wildcard;
import net.mat0u5.lifeseries.seasons.season.wildlife.wildcards.Wildcards;
import net.mat0u5.lifeseries.utils.interfaces.IPlayer;
import net.mat0u5.lifeseries.utils.player.PlayerUtils;
import net.mat0u5.matlib.config.entry.ConfigRef;
import net.mat0u5.matlib.utils.other.TextUtils;
import net.mat0u5.matlib.utils.world.LevelUtils;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.protocol.game.ClientboundSoundEntityPacket;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.phys.Vec3;

import java.util.*;
import java.util.concurrent.ThreadLocalRandom;

public class PlayerSwap extends Wildcard {
    private static final long TICKS_PER_SECOND = 20L;
    private static final int PRE_TELEPORT_CUE_TICKS = 102;

    private static final ConfigRef<Integer> MIN_INTERVAL =
            ConfigRef.of(() -> WildLifeConfig.get().WILDCARD_PLAYERSWAP_MIN_INTERVAL);

    private static final ConfigRef<Integer> MAX_INTERVAL =
            ConfigRef.of(() -> WildLifeConfig.get().WILDCARD_PLAYERSWAP_MAX_INTERVAL);

    private final Map<UUID, ServerPlayer> playerAssignments = new HashMap<>();
    private final Map<UUID, String> originalNames = new HashMap<>();
    private final Map<UUID, PlayerLocation> pendingLocations = new HashMap<>();
    private final List<ServerPlayer> pendingPlayers = new ArrayList<>();

    private long ticksUntilNextSwap = -1;
    private int preTeleportTicks = 0;

    private static class PlayerLocation {
        private final ServerLevel level;
        private final Vec3 position;
        private final float yaw;
        private final float pitch;

        private PlayerLocation(ServerPlayer player) {
            this.level = ((IPlayer) player).ls$getServerLevel();
            this.position = player.position();
            this.yaw = player.getYRot();
            this.pitch = player.getXRot();
        }
    }

    @Override
    public Wildcards getType() {
        return Wildcards.PLAYER_SWAP;
    }

    @Override
    public void activate() {
        super.activate();
        if (!isActive()) return;

        clearDisguises();
        playerAssignments.clear();
        originalNames.clear();
        pendingLocations.clear();
        pendingPlayers.clear();
        preTeleportTicks = 0;
        scheduleNextSwap();
    }

    @Override
    public void tick() {
        if (preTeleportTicks > 0) {
            playPreTeleportEffects();
            preTeleportTicks--;
            if (preTeleportTicks == 0) {
                executeSwap();
            }
            return;
        }

        if (ticksUntilNextSwap < 0) return;

        ticksUntilNextSwap--;
        if (ticksUntilNextSwap <= 0) {
            if (prepareSwap()) {
                preTeleportTicks = PRE_TELEPORT_CUE_TICKS;
                LifeSeries.LOGGER.info("[Player Swap] Swap effects starting.");
            } else {
                scheduleNextSwap();
            }
        }
    }

    private void scheduleNextSwap() {
        int minSeconds = Math.max(1, MIN_INTERVAL.get());
        int maxSeconds = Math.max(minSeconds, MAX_INTERVAL.get());
        long randomSeconds = ThreadLocalRandom.current().nextLong(minSeconds, (long) maxSeconds + 1L);
        ticksUntilNextSwap = randomSeconds * TICKS_PER_SECOND;
        LifeSeries.LOGGER.info("[Player Swap] Next swap in {} seconds.", randomSeconds);
    }

    private boolean prepareSwap() {
        List<ServerPlayer> players = new ArrayList<>(PlayerUtils.getAllFunctioningPlayers());
        players.removeIf(ServerPlayer::isSpectator);

        LifeSeries.LOGGER.info("[Player Swap] Found {} eligible players.", players.size());

        playerAssignments.clear();
        pendingLocations.clear();
        pendingPlayers.clear();

        Set<UUID> currentPlayerIds = new HashSet<>();
        for (ServerPlayer player : players) {
            currentPlayerIds.add(player.getUUID());
        }

        Iterator<Map.Entry<UUID, String>> iterator = originalNames.entrySet().iterator();
        while (iterator.hasNext()) {
            Map.Entry<UUID, String> entry = iterator.next();
            if (!currentPlayerIds.contains(entry.getKey())) {
                LifeSeriesNetworkHandlerServer.sendPlayerDisguise(
                        entry.getKey().toString(), entry.getValue(), "", ""
                );
                iterator.remove();
            }
        }

        if (players.size() < 2) {
            clearDisguises();
            originalNames.clear();
            LifeSeries.LOGGER.warn("[Player Swap] Not enough non-spectator players to swap.");
            return false;
        }

        Collections.shuffle(players);

        for (ServerPlayer player : players) {
            originalNames.putIfAbsent(player.getUUID(), player.getName().getString());
            pendingPlayers.add(player);
        }

        for (int i = 0; i < players.size(); i++) {
            ServerPlayer player = players.get(i);
            ServerPlayer assignedPlayer = players.get((i + 1) % players.size());
            playerAssignments.put(player.getUUID(), assignedPlayer);
        }

        return true;
    }

    private void playPreTeleportEffects() {
        int elapsedTicks = PRE_TELEPORT_CUE_TICKS - preTeleportTicks;
        float progress = (elapsedTicks + 1.0F) / PRE_TELEPORT_CUE_TICKS;
        int particleCount = 2 + elapsedTicks / 8;
        double spread = 0.15 + progress * 0.2;
        int soundInterval = Math.max(5, 16 - elapsedTicks / 8);

        for (ServerPlayer player : pendingPlayers) {
            if (player.hasDisconnected() || player.isSpectator()) continue;

            ServerLevel level = ((IPlayer) player).ls$getServerLevel();
            Vec3 position = player.position();

            level.sendParticles(
                    ParticleTypes.PORTAL,
                    position.x(), position.y() + 0.9, position.z(),
                    particleCount, spread, 0.45 + progress * 0.35, spread, 0.02 + progress * 0.04
            );

            if (elapsedTicks == 0) {
                playSoundForEveryone(player, SoundEvents.PORTAL_AMBIENT, 1.0F, 1.0F);
            }

            if (elapsedTicks < 80 && elapsedTicks % soundInterval == 0) {
                float pitch = 0.8F + progress * 0.6F;
                playSoundForEveryone(player, SoundEvents.END_PORTAL_FRAME_FILL, 0.8F, pitch);
            }
        }
    }

    private void playSoundForEveryone(ServerPlayer source, SoundEvent sound, float volume, float pitch) {
        ClientboundSoundEntityPacket packet = new ClientboundSoundEntityPacket(
                BuiltInRegistries.SOUND_EVENT.wrapAsHolder(sound),
                SoundSource.MASTER,
                source,
                volume,
                pitch,
                ThreadLocalRandom.current().nextLong()
        );

        for (ServerPlayer listener : PlayerUtils.getAllPlayers()) {
            listener.connection.send(packet);
        }
    }

    private void executeSwap() {
        pendingLocations.clear();

        for (ServerPlayer player : pendingPlayers) {
            if (player.hasDisconnected() || player.isSpectator()) {
                LifeSeries.LOGGER.warn("[Player Swap] Swap canceled because a participant is no longer eligible.");
                pendingPlayers.clear();
                playerAssignments.clear();
                pendingLocations.clear();
                scheduleNextSwap();
                return;
            }

            pendingLocations.put(player.getUUID(), new PlayerLocation(player));
        }

        for (ServerPlayer player : pendingPlayers) {
            if (player.hasDisconnected() || player.isSpectator()) continue;

            ServerPlayer assignedPlayer = playerAssignments.get(player.getUUID());
            if (assignedPlayer == null || assignedPlayer.hasDisconnected() || assignedPlayer.isSpectator()) continue;

            LifeSeriesNetworkHandlerServer.sendPlayerDisguise(
                    player.getUUID().toString(),
                    player.getName().getString(),
                    assignedPlayer.getUUID().toString(),
                    TextUtils.textToLegacyString(assignedPlayer.getDisplayName())
            );
        }

        for (ServerPlayer player : pendingPlayers) {
            if (player.hasDisconnected() || player.isSpectator()) continue;

            ServerPlayer assignedPlayer = playerAssignments.get(player.getUUID());
            if (assignedPlayer == null || assignedPlayer.hasDisconnected() || assignedPlayer.isSpectator()) continue;

            PlayerLocation destination = pendingLocations.get(assignedPlayer.getUUID());
            if (destination == null) continue;

            LevelUtils.teleport(
                    player,
                    destination.level,
                    destination.position,
                    destination.yaw,
                    destination.pitch
            );

            playSoundForEveryone(player, SoundEvents.ENDERMAN_TELEPORT, 1.0F, 1.0F);

            LifeSeries.LOGGER.info(
                    "[Player Swap] Teleported {} to {}'s previous location.",
                    player.getName().getString(),
                    assignedPlayer.getName().getString()
            );
        }

        pendingPlayers.clear();
        pendingLocations.clear();
        playerAssignments.clear();
        scheduleNextSwap();
    }

    private void clearDisguises() {
        for (Map.Entry<UUID, String> entry : originalNames.entrySet()) {
            LifeSeriesNetworkHandlerServer.sendPlayerDisguise(
                    entry.getKey().toString(),
                    entry.getValue(),
                    "",
                    ""
            );
        }
    }

    @Override
    public void deactivate() {
        ticksUntilNextSwap = -1;
        preTeleportTicks = 0;
        clearDisguises();
        playerAssignments.clear();
        originalNames.clear();
        pendingLocations.clear();
        pendingPlayers.clear();
        super.deactivate();
    }
}
