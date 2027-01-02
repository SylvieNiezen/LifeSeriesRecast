package net.mat0u5.lifeseries.mixin;

import dev.kikugie.fletching_table.annotation.MixinEnvironment;
import net.mat0u5.lifeseries.entity.mothercow.CowTable;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ServerPlayer.class)
@MixinEnvironment(type = MixinEnvironment.Env.MAIN)
public abstract class CowTableDeathMixin {
    @Inject(method = "die", at = @At("HEAD"))
    private void cowTable$drop(DamageSource source, CallbackInfo ci) {
        CowTable.dropFrom((ServerPlayer) (Object) this);
    }
}
