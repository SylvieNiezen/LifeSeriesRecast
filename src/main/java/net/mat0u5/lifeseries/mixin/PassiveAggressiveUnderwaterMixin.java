package net.mat0u5.lifeseries.mixin;

import dev.kikugie.fletching_table.annotation.MixinEnvironment;
import net.mat0u5.lifeseries.seasons.season.wildlife.wildcards.wildcard.passiveaggressive.Captives;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Entity.class)
@MixinEnvironment(type = MixinEnvironment.Env.MAIN)
public abstract class PassiveAggressiveUnderwaterMixin {
    @Inject(method = "dismountsUnderwater", at = @At("HEAD"), cancellable = true)
    private void passiveAggressive$holdUnderwater(CallbackInfoReturnable<Boolean> cir) {
        Entity entity = (Entity) (Object) this;
        if (!entity.level().isClientSide() && Captives.isCaptor(entity)) cir.setReturnValue(false);
    }
}
