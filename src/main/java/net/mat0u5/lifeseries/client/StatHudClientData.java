package net.mat0u5.lifeseries.client;

//? if >= 26.1 {
import net.mat0u5.lifeseries.network.packets.StatHudPayload;
import net.minecraft.world.item.ItemStack;
import java.util.*;

public final class StatHudClientData {
    private static final long SNAPSHOT_TIMEOUT_MS = 1500L;
    private static final Map<UUID, Snapshot> snapshots = new HashMap<>();
    private StatHudClientData() {}

    public static void update(StatHudPayload payload) {
        if (payload.playerUUID().isEmpty()) {
            clear();
            return;
        }
        try {
            UUID playerUUID = UUID.fromString(payload.playerUUID());
            List<ItemStack> hotbar = new ArrayList<>(payload.hotbar().size());
            for (ItemStack stack : payload.hotbar()) hotbar.add(stack.copy());
            snapshots.put(playerUUID, new Snapshot(hotbar, payload.health(), payload.maxHealth(), payload.saturation(),
                    payload.cooldownRemaining(), payload.selectedSlot(), payload.foodLevel(), System.currentTimeMillis()));
        } catch (IllegalArgumentException ignored) {}
    }

    public static Snapshot get(UUID playerUUID) {
        Snapshot snapshot = snapshots.get(playerUUID);
        if (snapshot == null) return null;
        if (System.currentTimeMillis() - snapshot.receivedAt() > SNAPSHOT_TIMEOUT_MS) {
            snapshots.remove(playerUUID);
            return null;
        }
        return snapshot;
    }

    public static void clear() {
        snapshots.clear();
    }

    public record Snapshot(List<ItemStack> hotbar, float health, float maxHealth, float saturation,
                           long cooldownRemaining, int selectedSlot, int foodLevel, long receivedAt) {
        public long getRemainingCooldown() {
            return Math.max(0L, cooldownRemaining - (System.currentTimeMillis() - receivedAt));
        }
    }
}
//?}