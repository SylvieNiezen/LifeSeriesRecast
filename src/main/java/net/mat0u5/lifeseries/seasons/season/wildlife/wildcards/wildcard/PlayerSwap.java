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
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.phys.Vec3;

import java.util.*;
import java.util.concurrent.ThreadLocalRandom;

public class PlayerSwap extends Wildcard {
    private static final long TICKS_PER_SECOND = 20L;

    private static final ConfigRef<Integer> MIN_INTERVAL =
            ConfigRef.of(() -> WildLifeConfig.get().WILDCARD_PLAYERSWAP_MIN_INTERVAL);

    private static final ConfigRef<Integer> MAX_INTERVAL =
            ConfigRef.of(() -> WildLifeConfig.get().WILDCARD_PLAYERSWAP_MAX_INTERVAL);

    private final Map<UUID, ServerPlayer> playerAssignments = new HashMap<>();

    private final Map<UUID, String> originalNames = new HashMap<>();

    private long ticksUntilNextSwap = -1;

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
        scheduleNextSwap();
    }

    @Override
    public void tick() {
        if (ticksUntilNextSwap < 0) return;

        ticksUntilNextSwap--;
        if (ticksUntilNextSwap <= 0) {
            generateAssignments();
            scheduleNextSwap();
        }
    }

    private void scheduleNextSwap() {
        int minSeconds = Math.max(1, MIN_INTERVAL.get());
        int maxSeconds = Math.max(minSeconds, MAX_INTERVAL.get());
        long randomSeconds = ThreadLocalRandom.current().nextLong(minSeconds, (long) maxSeconds + 1L);

        ticksUntilNextSwap = randomSeconds * TICKS_PER_SECOND;

        LifeSeries.LOGGER.info("[Player Swap] Next swap in {} seconds.", randomSeconds);
    }

    private void generateAssignments() {
        List<ServerPlayer> players = new ArrayList<>(PlayerUtils.getAllFunctioningPlayers());
        LifeSeries.LOGGER.info("[Player Swap] Found {} functioning players.", players.size());

        playerAssignments.clear();

        if (players.size() < 2) {
            clearDisguises();
            originalNames.clear();
            LifeSeries.LOGGER.warn("[Player Swap] Not enough players to swap.");
            return;
        }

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

        Collections.shuffle(players);

        Map<UUID, PlayerLocation> originalLocations = new HashMap<>();

        for (ServerPlayer player : players) {
            originalNames.putIfAbsent(player.getUUID(), player.getName().getString());
            originalLocations.put(player.getUUID(), new PlayerLocation(player));
        }

        for (int i = 0; i < players.size(); i++) {
            ServerPlayer player = players.get(i);
            ServerPlayer assignedPlayer = players.get((i + 1) % players.size());

            playerAssignments.put(player.getUUID(), assignedPlayer);

            LifeSeriesNetworkHandlerServer.sendPlayerDisguise(
                    player.getUUID().toString(),
                    player.getName().getString(),
                    assignedPlayer.getUUID().toString(),
                    TextUtils.textToLegacyString(assignedPlayer.getDisplayName())
            );

            LifeSeries.LOGGER.info(
                    "[Player Swap] {} will appear as {}.",
                    player.getName().getString(),
                    assignedPlayer.getName().getString()
            );
        }

        for (ServerPlayer player : players) {
            PlayerLocation departure = originalLocations.get(player.getUUID());
            if (departure == null) continue;

            spawnTeleportParticles(departure.level, departure.position);
            playTeleportSound(departure.level, departure.position);
        }

        for (ServerPlayer player : players) {
            ServerPlayer assignedPlayer = playerAssignments.get(player.getUUID());
            if (assignedPlayer == null) continue;

            PlayerLocation destination = originalLocations.get(assignedPlayer.getUUID());
            if (destination == null) continue;

            LevelUtils.teleport(
                    player,
                    destination.level,
                    destination.position,
                    destination.yaw,
                    destination.pitch
            );

            LifeSeries.LOGGER.info(
                    "[Player Swap] Teleported {} to {}'s previous location.",
                    player.getName().getString(),
                    assignedPlayer.getName().getString()
            );
        }
    }

    private void spawnTeleportParticles(ServerLevel level, Vec3 position) {
        level.sendParticles(
                ParticleTypes.PORTAL,
                position.x(), position.y() + 0.9, position.z(),
                40, 0.3, 0.5, 0.3, 0
        );
    }

    private void playTeleportSound(ServerLevel level, Vec3 position) {
        level.playSound(
                null,
                position.x(), position.y(), position.z(),
                SoundEvents.ENDERMAN_TELEPORT,
                SoundSource.MASTER,
                1.0F,
                1.0F
        );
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
        clearDisguises();
        playerAssignments.clear();
        originalNames.clear();
        super.deactivate();
    }
}
