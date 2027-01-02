package net.mat0u5.lifeseries.mixin;

import dev.kikugie.fletching_table.annotation.MixinEnvironment;
import net.mat0u5.lifeseries.entity.mothercow.MotherCow;
import net.mat0u5.lifeseries.entity.mothercow.MotherCowAttacks;
import net.mat0u5.lifeseries.seasons.season.wildlife.wildcards.wildcard.PassiveAggressiveSwap;
import net.mat0u5.lifeseries.seasons.season.wildlife.wildcards.wildcard.passiveaggressive.AggressionController;
import net.mat0u5.lifeseries.seasons.season.wildlife.wildcards.wildcard.passiveaggressive.NeutralRules;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Mob.class)
@MixinEnvironment(type = MixinEnvironment.Env.MAIN)
public abstract class PassiveAggressiveMobMixin {
    @Inject(method = "canAttack", at = @At("HEAD"), cancellable = true)
    private void passiveAggressive$calm(LivingEntity target, CallbackInfoReturnable<Boolean> cir) {
        Mob mob = (Mob) (Object) this;
        if (mob.level().isClientSide() || !PassiveAggressiveSwap.isEnabled()) return;
        Boolean allowed = NeutralRules.canAttack(mob, target);
        if (allowed != null) cir.setReturnValue(allowed);
    }

    @Inject(method = "serverAiStep", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/ai/navigation/PathNavigation;tick()V"))
    private void passiveAggressive$beforeNavigation(CallbackInfo ci) {
        Mob mob = (Mob) (Object) this;
        if (PassiveAggressiveSwap.isEnabled() && !lifeseries$isBossMob(mob)) AggressionController.beforeNavigation(mob);
    }

    @Inject(method = "serverAiStep", at = @At("TAIL"))
    private void passiveAggressive$afterAi(CallbackInfo ci) {
        Mob mob = (Mob) (Object) this;
        if (PassiveAggressiveSwap.isEnabled() && !lifeseries$isBossMob(mob)) AggressionController.afterAi(mob);
    }

    @Unique
    private static boolean lifeseries$isBossMob(Mob mob) {
        return mob instanceof MotherCow || mob.entityTags().contains(MotherCowAttacks.HERD_TAG);
    }
}
