package net.mat0u5.lifeseries.seasons.season.wildlife.wildcards.wildcard;

import net.minecraft.core.Holder;
import net.minecraft.core.component.BlockTransformer;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.BlocksAttacks;
import net.minecraft.world.item.component.DeathProtection;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.item.component.Tool;
import net.minecraft.world.item.equipment.Equippable;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class AttributeSwapProfileRegistry {
    private static final Map<Identifier, ItemProfile> PROFILES = new LinkedHashMap<>();
    private static boolean initialized;

    private AttributeSwapProfileRegistry() {
    }

    public static void initialize() {
        PROFILES.clear();

        if (!AttributeSwapItemRegistry.isInitialized()) {
            AttributeSwapItemRegistry.initialize();
        }

        for (AttributeSwapItemRegistry.ItemEntry entry : AttributeSwapItemRegistry.getAllItems()) {
            ItemStack defaultStack = new ItemStack(entry.item());

            ItemAttributeModifiers armorModifiers = entry.category() == AttributeSwapItemRegistry.Category.ARMOR
                    ? defaultStack.get(DataComponents.ATTRIBUTE_MODIFIERS)
                    : null;

            Tool tool = defaultStack.get(DataComponents.TOOL);
            Equippable equippable = defaultStack.get(DataComponents.EQUIPPABLE);
            BlocksAttacks blocking = defaultStack.get(DataComponents.BLOCKS_ATTACKS);
            Holder<BlockTransformer> blockTransformer = defaultStack.get(DataComponents.BLOCK_TRANSFORMER);
            boolean glider = defaultStack.has(DataComponents.GLIDER);
            boolean turtleHelmetWaterBreathing = entry.id().toString().equals("minecraft:turtle_helmet");
            DeathProtection deathProtection = defaultStack.get(DataComponents.DEATH_PROTECTION);

            ItemProfile profile = new ItemProfile(
                    entry.id(),
                    entry.category(),
                    entry.maxDurability(),
                    armorModifiers,
                    tool,
                    equippable,
                    blockTransformer,
                    glider,
                    blocking,
                    turtleHelmetWaterBreathing,
                    deathProtection,
                    entry.item().builtInRegistryHolder().components()
            );

            PROFILES.put(entry.id(), profile);
        }

        initialized = true;
    }

    public static ItemProfile getProfile(Identifier itemId) {
        ensureInitialized();
        return PROFILES.get(itemId);
    }

    public static List<ItemProfile> getArmorProfiles() {
        ensureInitialized();
        List<ItemProfile> result = new ArrayList<>();
        for (ItemProfile profile : PROFILES.values()) {
            if (profile.category() == AttributeSwapItemRegistry.Category.ARMOR) {
                result.add(profile);
            }
        }
        return List.copyOf(result);
    }

    public static List<ItemProfile> getEquipmentProfiles() {
        ensureInitialized();
        List<ItemProfile> result = new ArrayList<>();
        for (ItemProfile profile : PROFILES.values()) {
            if (profile.category() == AttributeSwapItemRegistry.Category.EQUIPMENT) {
                result.add(profile);
            }
        }
        return List.copyOf(result);
    }

    public static List<ItemProfile> getAllProfiles() {
        ensureInitialized();
        return List.copyOf(PROFILES.values());
    }

    public static boolean isInitialized() {
        return initialized;
    }

    private static void ensureInitialized() {
        if (!initialized) {
            initialize();
        }
    }

    public record ItemProfile(
            Identifier id,
            AttributeSwapItemRegistry.Category category,
            int maxDurability,
            ItemAttributeModifiers armorModifiers,
            Tool tool,
            Equippable equippable,
            Holder<BlockTransformer> blockTransformer,
            boolean glider,
            BlocksAttacks blocking,
            boolean turtleHelmetWaterBreathing,
            DeathProtection deathProtection,
            DataComponentMap defaults
    ) {
    }
}
