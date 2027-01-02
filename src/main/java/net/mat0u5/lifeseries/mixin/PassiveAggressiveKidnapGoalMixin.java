package net.mat0u5.lifeseries.mixin;

import dev.kikugie.fletching_table.annotation.MixinEnvironment;
import net.mat0u5.lifeseries.seasons.season.wildlife.wildcards.wildcard.passiveaggressive.Captives;
import net.minecraft.world.entity.ai.goal.RunAroundLikeCrazyGoal;
import net.minecraft.world.entity.animal.equine.AbstractHorse;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(RunAroundLikeCrazyGoal.class)
@MixinEnvironment(type = MixinEnvironment.Env.MAIN)
public abstract class PassiveAggressiveKidnapGoalMixin {
    @Shadow
    @Final
    private AbstractHorse horse;

    @Inject(method = "canUse", at = @At("HEAD"), cancellable = true)
    private void passiveAggressive$keepCaptive(CallbackInfoReturnable<Boolean> cir) {
        if (Captives.isCaptor(horse)) cir.setReturnValue(false);
    }
}
