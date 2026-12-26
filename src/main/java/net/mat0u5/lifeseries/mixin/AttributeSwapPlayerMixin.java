package net.mat0u5.lifeseries.mixin;

import dev.kikugie.fletching_table.annotation.MixinEnvironment;
import net.mat0u5.lifeseries.seasons.season.wildlife.wildcards.wildcard.AttributeSwapBehaviorHandler;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(Player.class)
@MixinEnvironment(type = MixinEnvironment.Env.MAIN)
public abstract class AttributeSwapPlayerMixin {
    // Lets a bow or crossbow profile find arrows.
    @Redirect(method = "getProjectile",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/ItemStack;getItem()Lnet/minecraft/world/item/Item;"))
    private Item attributeSwap$projectileWeapon(ItemStack stack) {
        return AttributeSwapBehaviorHandler.getBehaviorItem(stack);
    }

    // Mace smash damage.
    @Redirect(method = "attack",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/Item;getAttackDamageBonus(Lnet/minecraft/world/entity/Entity;FLnet/minecraft/world/damagesource/DamageSource;)F"))
    private float attributeSwap$attackBonus(Item item, Entity victim, float damage, DamageSource source) {
        ItemStack weapon = ((Player) (Object) this).getWeaponItem();
        Item behavior = weapon.isEmpty() ? item : AttributeSwapBehaviorHandler.getBehaviorItem(weapon);
        return behavior.getAttackDamageBonus(victim, damage, source);
    }
}
