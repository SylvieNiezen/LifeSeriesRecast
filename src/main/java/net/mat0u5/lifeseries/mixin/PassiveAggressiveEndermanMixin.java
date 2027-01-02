package net.mat0u5.lifeseries.mixin;

import dev.kikugie.fletching_table.annotation.MixinEnvironment;
import net.mat0u5.lifeseries.seasons.season.wildlife.wildcards.wildcard.passiveaggressive.EndermanTreasure;
import net.minecraft.world.entity.monster.Enderman;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Enderman.class)
@MixinEnvironment(type = MixinEnvironment.Env.MAIN)
public class PassiveAggressiveEndermanMixin {
    @Inject(method = "dropCustomDeathLoot", at = @At("HEAD"))
    private void lifeseries$noChestDrop(CallbackInfo ci) {
        EndermanTreasure.drop((Enderman) (Object) this);
    }

    @Inject(method = "requiresCustomPersistence", at = @At("HEAD"), cancellable = true)
    private void lifeseries$despawn(CallbackInfoReturnable<Boolean> cir) {
        Enderman enderman = (Enderman) (Object) this;
        if (EndermanTreasure.holdsChest(enderman)) cir.setReturnValue(enderman.isPassenger());
    }
}
