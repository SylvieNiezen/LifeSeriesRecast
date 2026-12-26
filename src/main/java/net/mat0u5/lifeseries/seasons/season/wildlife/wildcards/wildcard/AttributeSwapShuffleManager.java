package net.mat0u5.lifeseries.seasons.season.wildlife.wildcards.wildcard;

import net.mat0u5.lifeseries.LifeSeries;
import net.minecraft.resources.Identifier;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;

public final class AttributeSwapShuffleManager {
    private static Map<Identifier, AttributeSwapProfileRegistry.ItemProfile> armorAssignments = Map.of();
    private static Map<Identifier, AttributeSwapProfileRegistry.ItemProfile> equipmentAssignments = Map.of();
    private static Map<Identifier, AttributeSwapProfileRegistry.ItemProfile> allAssignments = Map.of();
    private static boolean initialized;

    private AttributeSwapShuffleManager() {
    }

    public static synchronized void shuffleAll() {
        List<AttributeSwapProfileRegistry.ItemProfile> armorProfiles =
                AttributeSwapProfileRegistry.getArmorProfiles();
        List<AttributeSwapProfileRegistry.ItemProfile> equipmentProfiles =
                AttributeSwapProfileRegistry.getEquipmentProfiles();

        armorAssignments = createAssignments(armorProfiles, "ARMOR");
        equipmentAssignments = createAssignments(equipmentProfiles, "EQUIPMENT");

        Map<Identifier, AttributeSwapProfileRegistry.ItemProfile> combined = new LinkedHashMap<>();
        combined.putAll(armorAssignments);
        combined.putAll(equipmentAssignments);
        allAssignments = Collections.unmodifiableMap(combined);

        initialized = true;

        LifeSeries.LOGGER.info(
                "[Attribute Swap] Shuffle complete: {} armor assignments and {} equipment assignments.",
                armorAssignments.size(),
                equipmentAssignments.size()
        );
    }

    private static Map<Identifier, AttributeSwapProfileRegistry.ItemProfile> createAssignments(
            List<AttributeSwapProfileRegistry.ItemProfile> profiles,
            String categoryName
    ) {
        if (profiles.size() < 2) {
            LifeSeries.LOGGER.warn(
                    "[Attribute Swap] Cannot shuffle {}: at least two profiles are required.",
                    categoryName
            );
            return Map.of();
        }

        List<AttributeSwapProfileRegistry.ItemProfile> shuffledProfiles = new ArrayList<>(profiles);

        for (int i = shuffledProfiles.size() - 1; i > 0; i--) {
            int j = ThreadLocalRandom.current().nextInt(i);
            Collections.swap(shuffledProfiles, i, j);
        }

        Map<Identifier, AttributeSwapProfileRegistry.ItemProfile> assignments = new LinkedHashMap<>();

        for (int i = 0; i < profiles.size(); i++) {
            AttributeSwapProfileRegistry.ItemProfile target = profiles.get(i);
            AttributeSwapProfileRegistry.ItemProfile assignedProfile = shuffledProfiles.get(i);

            if (target.id().equals(assignedProfile.id())) {
                throw new IllegalStateException(
                        "Shuffle generated an unchanged assignment for " + target.id()
                );
            }

            assignments.put(target.id(), assignedProfile);
        }


        return Collections.unmodifiableMap(assignments);
    }

    public static AttributeSwapProfileRegistry.ItemProfile getAssignedProfile(Identifier targetItemId) {
        ensureInitialized();
        return allAssignments.get(targetItemId);
    }

    public static Map<Identifier, AttributeSwapProfileRegistry.ItemProfile> getArmorAssignments() {
        ensureInitialized();
        return Collections.unmodifiableMap(new LinkedHashMap<>(armorAssignments));
    }

    public static Map<Identifier, AttributeSwapProfileRegistry.ItemProfile> getEquipmentAssignments() {
        ensureInitialized();
        return Collections.unmodifiableMap(new LinkedHashMap<>(equipmentAssignments));
    }

    public static Map<Identifier, AttributeSwapProfileRegistry.ItemProfile> getAllAssignments() {
        ensureInitialized();
        return Collections.unmodifiableMap(new LinkedHashMap<>(allAssignments));
    }

    public static boolean isInitialized() {
        return initialized;
    }

    private static void ensureInitialized() {
        if (!initialized) {
            shuffleAll();
        }
    }
}
