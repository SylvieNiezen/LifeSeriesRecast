
package net.mat0u5.lifeseries.seasons.season.wildlife.wildcards.wildcard;

import net.mat0u5.lifeseries.LifeSeries;
import net.mat0u5.lifeseries.seasons.season.wildlife.WildLifeConfig;
import net.mat0u5.lifeseries.seasons.season.wildlife.wildcards.Wildcard;
import net.mat0u5.lifeseries.seasons.season.wildlife.wildcards.Wildcards;
import net.mat0u5.lifeseries.utils.player.PlayerUtils;
import net.mat0u5.matlib.config.entry.ConfigRef;
import net.minecraft.server.level.ServerPlayer;


import java.util.*;

public class PlayerSwap extends Wildcard {

    private static final long TICKS_PER_SECOND = 20L;

    private static final ConfigRef<Integer> MIN_INTERVAL =
            ConfigRef.of(() -> WildLifeConfig.get().WILDCARD_PLAYERSWAP_MIN_INTERVAL);

    private static final ConfigRef<Integer> MAX_INTERVAL =
            ConfigRef.of(() -> WildLifeConfig.get().WILDCARD_PLAYERSWAP_MAX_INTERVAL);

    private final Map<UUID, ServerPlayer> playerAssignments = new HashMap<>();

    private long ticksUntilNextSwap = -1;

    @Override
    public Wildcards getType() {
        return Wildcards.PLAYER_SWAP;
    }

    @Override
    public void activate() {
        super.activate();

        if (!isActive()) return;

        playerAssignments.clear();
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

        int randomSeconds = new Random().nextInt(minSeconds, maxSeconds + 1);

        ticksUntilNextSwap = randomSeconds * TICKS_PER_SECOND;

        LifeSeries.LOGGER.info(
                "[Player Swap] Next swap in {} seconds.",
                randomSeconds
        );
    }

    private void generateAssignments() {
        List<ServerPlayer> players =
                new ArrayList<>(PlayerUtils.getAllFunctioningPlayers());

        playerAssignments.clear();

        if (players.size() < 2) {
            LifeSeries.LOGGER.warn("[Player Swap] Not enough players to swap.");
            return;
        }

        Collections.shuffle(players);

        for (int i = 0; i < players.size(); i++) {
            ServerPlayer player = players.get(i);
            ServerPlayer assignedPlayer = players.get((i + 1) % players.size());

            playerAssignments.put(player.getUUID(), assignedPlayer);

            LifeSeries.LOGGER.info(
                    "[Player Swap] {} will appear as {}.",
                    player.getName().getString(),
                    assignedPlayer.getName().getString()
            );
        }
    }

    @Override
    public void deactivate() {
        ticksUntilNextSwap = -1;
        playerAssignments.clear();

        super.deactivate();
    }
}
