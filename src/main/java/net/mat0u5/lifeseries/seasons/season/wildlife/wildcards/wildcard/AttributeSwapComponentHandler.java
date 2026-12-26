package net.mat0u5.lifeseries.seasons.season.wildlife.wildcards.wildcard;

import net.minecraft.core.component.DataComponentMap;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.component.PatchedDataComponentMap;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemAttributeModifiers;

import java.util.List;
import java.util.Objects;

public final class AttributeSwapComponentHandler {
    private static final List<DataComponentType<?>> ARMOR_COMPONENTS = List.of(
            DataComponents.EQUIPPABLE,
            DataComponents.GLIDER,
            DataComponents.DEATH_PROTECTION,
            DataComponents.BLOCK_TRANSFORMER
    );

    private static final List<DataComponentType<?>> EQUIPMENT_COMPONENTS = List.of(
            DataComponents.TOOL,
            DataComponents.WEAPON,
            DataComponents.USE_EFFECTS,
            DataComponents.ATTACK_ANIMATION,
            DataComponents.INTERACT_ANIMATION,
            DataComponents.MINIMUM_ATTACK_CHARGE,
            DataComponents.DAMAGE_TYPE,
            DataComponents.ATTACK_RANGE,
            DataComponents.KINETIC_WEAPON,
            DataComponents.PIERCING_WEAPON,
            DataComponents.BLOCKS_ATTACKS,
            DataComponents.BLOCK_TRANSFORMER,
            DataComponents.EQUIPPABLE,
            DataComponents.GLIDER,
            DataComponents.DEATH_PROTECTION
    );

    private AttributeSwapComponentHandler() {
    }

    public static void apply(ItemStack stack, PatchedDataComponentMap components) {
        if (stack.isEmpty() || !AttributeSwapShuffleManager.isInitialized()) {
            return;
        }
        Identifier itemId = BuiltInRegistries.ITEM.getKey(stack.getItem());
        applyProfile(stack, AttributeSwapShuffleManager.getAssignedProfile(itemId), components);
    }

    public static void applyClient(ItemStack stack, PatchedDataComponentMap components) {
        if (stack.isEmpty() || !AttributeSwapClientData.isActive()) {
            return;
        }
        Identifier itemId = BuiltInRegistries.ITEM.getKey(stack.getItem());
        Identifier assignedProfileId = AttributeSwapClientData.getAssignedProfileId(itemId);
        if (assignedProfileId == null) return;
        applyProfile(stack, AttributeSwapProfileRegistry.getProfile(assignedProfileId), components);
    }

    private static void applyProfile(ItemStack stack, AttributeSwapProfileRegistry.ItemProfile profile,
                                     PatchedDataComponentMap components) {
        if (profile == null) return;

        if (profile.maxDurability() > 0) {
            components.set(DataComponents.MAX_DAMAGE, profile.maxDurability());
        } else {
            components.remove(DataComponents.MAX_DAMAGE);
        }

        if (Objects.equals(components.get(DataComponents.ATTRIBUTE_MODIFIERS),
                stack.getPrototype().get(DataComponents.ATTRIBUTE_MODIFIERS))) {
            components.set(DataComponents.ATTRIBUTE_MODIFIERS, profile.defaults()
                    .getOrDefault(DataComponents.ATTRIBUTE_MODIFIERS, ItemAttributeModifiers.EMPTY));
        }

        List<DataComponentType<?>> types = profile.category() == AttributeSwapItemRegistry.Category.ARMOR
                ? ARMOR_COMPONENTS
                : EQUIPMENT_COMPONENTS;
        for (DataComponentType<?> type : types) {
            copy(profile.defaults(), components, type);
        }
    }

    private static <T> void copy(DataComponentMap source, PatchedDataComponentMap target, DataComponentType<T> type) {
        T value = source.get(type);
        if (value == null) {
            target.remove(type);
        } else {
            target.set(type, value);
        }
    }
}
