package net.mat0u5.lifeseries.mixin;

import dev.kikugie.fletching_table.annotation.MixinEnvironment;
import net.mat0u5.lifeseries.seasons.season.wildlife.wildcards.wildcard.AttributeSwapBehaviorHandler;
import net.minecraft.core.HolderSet;
import net.minecraft.advancements.predicates.ItemPredicate;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemInstance;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(ItemPredicate.class)
@MixinEnvironment(type = MixinEnvironment.Env.MAIN)
public abstract class AttributeSwapItemPredicateMixin {
    @Redirect(method = "test(Lnet/minecraft/world/item/ItemInstance;)Z",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/ItemInstance;is(Lnet/minecraft/core/HolderSet;)Z"))
    private boolean attributeSwap$matchShears(ItemInstance instance, HolderSet<Item> items) {
        if (instance instanceof ItemStack stack && items.contains(Items.SHEARS.builtInRegistryHolder())) {
            return items.contains(AttributeSwapBehaviorHandler.getBehaviorItem(stack).builtInRegistryHolder());
        }
        return instance.is(items);
    }
}
