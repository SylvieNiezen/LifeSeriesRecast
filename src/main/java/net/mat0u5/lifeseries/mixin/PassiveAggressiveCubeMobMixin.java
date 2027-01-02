package net.mat0u5.lifeseries.mixin;

import dev.kikugie.fletching_table.annotation.MixinEnvironment;
import net.mat0u5.lifeseries.seasons.season.wildlife.wildcards.wildcard.PassiveAggressiveSwap;
import net.mat0u5.lifeseries.seasons.season.wildlife.wildcards.wildcard.passiveaggressive.CalmedMobs;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.cubemob.AbstractCubeMob;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(AbstractCubeMob.class)
@MixinEnvironment(type = MixinEnvironment.Env.MAIN)
public abstract class PassiveAggressiveCubeMobMixin {
    @Inject(method = "dealDamage", at = @At("HEAD"), cancellable = true)
    private void passiveAggressive$harmless(LivingEntity target, CallbackInfo ci) {
        if (PassiveAggressiveSwap.isEnabled() && CalmedMobs.contains((AbstractCubeMob) (Object) this)) {
            ci.cancel();
        }
    }
}
