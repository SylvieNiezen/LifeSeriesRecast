package net.mat0u5.lifeseries.mixin;

import dev.kikugie.fletching_table.annotation.MixinEnvironment;
import net.mat0u5.lifeseries.seasons.season.wildlife.wildcards.wildcard.AttributeSwapBehaviorHandler;
import net.minecraft.world.entity.animal.pig.Pig;
import net.minecraft.world.entity.monster.Strider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin({Pig.class, Strider.class})
@MixinEnvironment(type = MixinEnvironment.Env.MAIN)
public abstract class AttributeSwapSteeringMixin {
    @Redirect(method = "getControllingPassenger",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/player/Player;isHolding(Lnet/minecraft/world/item/Item;)Z"))
    private boolean attributeSwap$holdingAssignedItem(Player player, Item item) {
        return player.isHolding(stack -> AttributeSwapBehaviorHandler.behavesAs(stack, item));
    }
}
