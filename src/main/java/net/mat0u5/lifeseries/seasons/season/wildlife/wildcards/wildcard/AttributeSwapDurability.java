package net.mat0u5.lifeseries.seasons.season.wildlife.wildcards.wildcard;

import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;

public final class AttributeSwapDurability {
    private static final String KEY = "LifeSeriesSwapMaxDamage";

    private AttributeSwapDurability() {
    }

    public static void tickPlayer(ServerPlayer player) {
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            update(player.getInventory().getItem(i));
        }
        for (Slot slot : player.containerMenu.slots) {
            update(slot.getItem());
        }
        update(player.containerMenu.getCarried());
    }

    private static void update(ItemStack stack) {
        if (stack.isEmpty()) return;
        Identifier itemId = BuiltInRegistries.ITEM.getKey(stack.getItem());
        if (AttributeSwapProfileRegistry.getProfile(itemId) == null) return;

        int original = stack.getPrototype().getOrDefault(DataComponents.MAX_DAMAGE, 0);
        CustomData data = stack.get(DataComponents.CUSTOM_DATA);
        int recorded = data == null ? original : data.copyTag().getIntOr(KEY, original);

        Identifier assigned = AttributeSwapBehaviorHandler.getAssignedProfileId(stack);
        var profile = assigned == null ? null : AttributeSwapProfileRegistry.getProfile(assigned);
        int target = profile == null ? original : profile.maxDurability();
        // A profile without durability (totem, spyglass) leaves the stored damage untouched.
        if (target <= 0 || target == recorded) return;

        int damage = stack.getOrDefault(DataComponents.DAMAGE, 0);
        int scaled = 0;
        if (recorded > 0 && damage > 0) {
            scaled = damage >= recorded - 1
                    ? target - 1
                    : Math.clamp(Math.round((double) damage * target / recorded), 1, target - 1);
        }
        stack.set(DataComponents.DAMAGE, scaled);
        CustomData.update(DataComponents.CUSTOM_DATA, stack, tag -> {
            if (target == original) {
                tag.remove(KEY);
            } else {
                tag.putInt(KEY, target);
            }
        });
    }
}
