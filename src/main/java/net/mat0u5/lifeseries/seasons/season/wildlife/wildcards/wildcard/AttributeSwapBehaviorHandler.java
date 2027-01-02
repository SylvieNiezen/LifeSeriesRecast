package net.mat0u5.lifeseries.seasons.season.wildlife.wildcards.wildcard;

import net.mat0u5.lifeseries.seasons.season.wildlife.wildcards.wildcard.trivia.TriviaCurses;
import net.mat0u5.lifeseries.LifeSeries;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

public final class AttributeSwapBehaviorHandler {
    private AttributeSwapBehaviorHandler() {
    }

    public static Identifier getAssignedProfileId(ItemStack stack) {
        if (stack == null || stack.isEmpty()) {
            return null;
        }

        Identifier cursed = TriviaCurses.getCurseItemId(stack);
        if (cursed != null) return cursed;

        Identifier targetId = BuiltInRegistries.ITEM.getKey(stack.getItem());
        if (LifeSeries.isLogicalSide()) {
            if (!AttributeSwap.isEnabled()) {
                return null;
            }
            AttributeSwapProfileRegistry.ItemProfile profile =
                    AttributeSwapShuffleManager.getAssignedProfile(targetId);
            return profile == null ? null : profile.id();
        }

        if (!LifeSeries.hasClient() || !AttributeSwapClientData.isActive()) {
            return null;
        }
        return AttributeSwapClientData.getAssignedProfileId(targetId);
    }

    public static Item getBehaviorItem(ItemStack stack) {
        Identifier assigned = getAssignedProfileId(stack);
        return assigned == null ? stack.getItem() : BuiltInRegistries.ITEM.getValue(assigned);
    }

    public static boolean behavesAs(ItemStack stack, Object item) {
        Identifier assigned = getAssignedProfileId(stack);
        if (assigned == null || !(item instanceof Item expected)) {
            return stack.getItem() == item;
        }
        return assigned.equals(BuiltInRegistries.ITEM.getKey(expected));
    }
}
