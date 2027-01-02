package net.mat0u5.lifeseries.mixin;

import dev.kikugie.fletching_table.annotation.MixinEnvironment;
import net.mat0u5.lifeseries.seasons.season.wildlife.wildcards.wildcard.PassiveAggressiveSwap;
import net.minecraft.world.entity.boss.enderdragon.phases.EnderDragonPhase;
import net.minecraft.world.entity.boss.enderdragon.phases.EnderDragonPhaseManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(EnderDragonPhaseManager.class)
@MixinEnvironment(type = MixinEnvironment.Env.MAIN)
public abstract class PassiveAggressiveDragonPhaseMixin {
    @ModifyVariable(method = "setPhase", at = @At("HEAD"), argsOnly = true)
    private EnderDragonPhase<?> passiveAggressive$noAttackPhases(EnderDragonPhase<?> phase) {
        if (!PassiveAggressiveSwap.isEnabled()) return phase;
        if (phase == EnderDragonPhase.STRAFE_PLAYER || phase == EnderDragonPhase.CHARGING_PLAYER) {
            return EnderDragonPhase.HOLDING_PATTERN;
        }
        if (phase == EnderDragonPhase.SITTING_ATTACKING || phase == EnderDragonPhase.SITTING_FLAMING) {
            return EnderDragonPhase.TAKEOFF;
        }
        return phase;
    }
}
