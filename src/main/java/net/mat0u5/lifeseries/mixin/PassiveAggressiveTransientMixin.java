package net.mat0u5.lifeseries.mixin;

import dev.kikugie.fletching_table.annotation.MixinEnvironment;
import net.mat0u5.lifeseries.entity.mothercow.MotherCowAttacks;
import net.mat0u5.lifeseries.seasons.season.wildlife.wildcards.wildcard.passiveaggressive.BloodTrails;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.animal.cow.Cow;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Entity.class)
@MixinEnvironment(type = MixinEnvironment.Env.MAIN)
public class PassiveAggressiveTransientMixin {
    @Inject(method = "shouldBeSaved", at = @At("HEAD"), cancellable = true)
    private void lifeseries$forget(CallbackInfoReturnable<Boolean> cir) {
        Object self = this;
        if (self instanceof Display.ItemDisplay display && display.entityTags().contains(BloodTrails.TAG)
                || self instanceof Cow cow && cow.entityTags().contains(MotherCowAttacks.HERD_TAG)) {
            cir.setReturnValue(false);
        }
    }
}
