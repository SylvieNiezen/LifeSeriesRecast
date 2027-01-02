package net.mat0u5.lifeseries.mixin;

import dev.kikugie.fletching_table.annotation.MixinEnvironment;
import net.mat0u5.lifeseries.seasons.season.wildlife.wildcards.wildcard.passiveaggressive.Thieves;
import net.minecraft.world.entity.animal.fox.Fox;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Fox.class)
@MixinEnvironment(type = MixinEnvironment.Env.MAIN)
public abstract class PassiveAggressiveFoxMixin {
    @Inject(method = {"canHoldItem", "canEat"}, at = @At("HEAD"), cancellable = true)
    private void passiveAggressive$keepLoot(ItemStack stack, CallbackInfoReturnable<Boolean> cir) {
        if (Thieves.isThief((Fox) (Object) this)) cir.setReturnValue(false);
    }
}
