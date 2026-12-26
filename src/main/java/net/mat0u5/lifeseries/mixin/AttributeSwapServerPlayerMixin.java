package net.mat0u5.lifeseries.mixin;

import dev.kikugie.fletching_table.annotation.MixinEnvironment;
import net.mat0u5.lifeseries.seasons.season.wildlife.wildcards.wildcard.AttributeSwapDurability;
import net.minecraft.server.level.ServerPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ServerPlayer.class)
@MixinEnvironment(type = MixinEnvironment.Env.MAIN)
public abstract class AttributeSwapServerPlayerMixin {
    @Inject(method = "tick", at = @At("TAIL"))
    private void attributeSwap$keepDurabilityPercentage(CallbackInfo ci) {
        AttributeSwapDurability.tickPlayer((ServerPlayer) (Object) this);
    }
}
