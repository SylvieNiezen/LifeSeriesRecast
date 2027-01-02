package net.mat0u5.lifeseries.mixin;

import dev.kikugie.fletching_table.annotation.MixinEnvironment;
import net.mat0u5.lifeseries.entity.mothercow.MotherCow;
import net.mat0u5.lifeseries.seasons.season.wildlife.wildcards.wildcard.PassiveAggressiveSwap;
import net.mat0u5.lifeseries.seasons.season.wildlife.wildcards.wildcard.passiveaggressive.CalmedMobs;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.monster.warden.Warden;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Warden.class)
@MixinEnvironment(type = MixinEnvironment.Env.MAIN)
public abstract class PassiveAggressiveWardenMixin {
    @Inject(method = "canTargetEntity", at = @At("HEAD"), cancellable = true)
    private void passiveAggressive$calm(Entity entity, CallbackInfoReturnable<Boolean> cir) {
        if (PassiveAggressiveSwap.isEnabled() && CalmedMobs.contains((Warden) (Object) this)) {
            cir.setReturnValue(false);
        }
    }

    @Inject(method = "applyDarknessAround", at = @At("HEAD"), cancellable = true)
    private static void passiveAggressive$noDarkness(ServerLevel level, Vec3 position, Entity source,
                                                     int radius, CallbackInfo ci) {
        if (source instanceof MotherCow || source instanceof Warden && PassiveAggressiveSwap.isEnabled()) {
            ci.cancel();
        }
    }
}
