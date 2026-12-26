package net.mat0u5.lifeseries.seasons.season.wildlife.wildcards.wildcard;

import net.minecraft.resources.Identifier;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.List;

public final class AttributeSwapClientData {
    private static final Map<Identifier, Identifier> ASSIGNED_PROFILES = new ConcurrentHashMap<>();
    private static volatile boolean active;
    private static volatile boolean revealed;

    private AttributeSwapClientData() {
    }

    public static void receive(List<String> packet) {
        ASSIGNED_PROFILES.clear();
        if (packet == null || packet.size() < 2) {
            active = false;
            revealed = false;
            return;
        }
        active = Boolean.parseBoolean(packet.get(0));
        revealed = active && Boolean.parseBoolean(packet.get(1));
        if (!active) return;

        for (int i = 2; i < packet.size(); i++) {
            String entry = packet.get(i);
            int separator = entry.indexOf('|');
            if (separator <= 0 || separator >= entry.length() - 1) continue;
            Identifier target = Identifier.tryParse(entry.substring(0, separator));
            Identifier source = Identifier.tryParse(entry.substring(separator + 1));
            if (target != null && source != null) {
                ASSIGNED_PROFILES.put(target, source);
            }
        }
    }

    public static boolean isActive() {
        return active;
    }

    public static boolean isVisible() {
        return active && revealed;
    }

    public static Identifier getAssignedProfileId(Identifier targetItemId) {
        return isActive() ? ASSIGNED_PROFILES.get(targetItemId) : null;
    }

    public static void clear() {
        ASSIGNED_PROFILES.clear();
        active = false;
        revealed = false;
    }
}
