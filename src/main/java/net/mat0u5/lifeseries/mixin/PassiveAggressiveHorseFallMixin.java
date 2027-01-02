package net.mat0u5.lifeseries.mixin;

import dev.kikugie.fletching_table.annotation.MixinEnvironment;
import net.mat0u5.lifeseries.seasons.season.wildlife.wildcards.wildcard.passiveaggressive.SummitPower;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.animal.equine.AbstractHorse;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(AbstractHorse.class)
@MixinEnvironment(type = MixinEnvironment.Env.MAIN)
public class PassiveAggressiveHorseFallMixin {
    @Inject(method = "causeFallDamage", at = @At("HEAD"), cancellable = true)
    private void lifeseries$crash(double fallDistance, float damageModifier, DamageSource source,
                                  CallbackInfoReturnable<Boolean> cir) {
        if (SummitPower.crash((Mob) (Object) this, fallDistance, damageModifier)) cir.setReturnValue(true);
    }
}
