package net.mat0u5.lifeseries.mixin;

import dev.kikugie.fletching_table.annotation.MixinEnvironment;
import net.mat0u5.lifeseries.seasons.season.wildlife.wildcards.wildcard.PassiveAggressiveSwap;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.List;

@Mixin(EnderDragon.class)
@MixinEnvironment(type = MixinEnvironment.Env.MAIN)
public abstract class PassiveAggressiveDragonMixin {
    @Inject(method = {"hurt(Lnet/minecraft/server/level/ServerLevel;Ljava/util/List;)V",
            "knockBack(Lnet/minecraft/server/level/ServerLevel;Ljava/util/List;)V"},
            at = @At("HEAD"), cancellable = true)
    private void passiveAggressive$noContactDamage(ServerLevel level, List<Entity> entities, CallbackInfo ci) {
        if (PassiveAggressiveSwap.isEnabled()) ci.cancel();
    }
}
