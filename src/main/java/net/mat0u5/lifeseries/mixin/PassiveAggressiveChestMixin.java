package net.mat0u5.lifeseries.mixin;

import dev.kikugie.fletching_table.annotation.MixinEnvironment;
import net.mat0u5.lifeseries.seasons.season.wildlife.wildcards.wildcard.passiveaggressive.EndermanTreasure;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ChestBlock.class)
@MixinEnvironment(type = MixinEnvironment.Env.MAIN)
public abstract class PassiveAggressiveChestMixin {
    @Inject(method = "useWithoutItem", at = @At("HEAD"), cancellable = true)
    private void passiveAggressive$springTrap(BlockState state, Level level, BlockPos pos, Player player,
                                              BlockHitResult hitResult, CallbackInfoReturnable<InteractionResult> cir) {
        if (level instanceof ServerLevel serverLevel && EndermanTreasure.spring(serverLevel, pos)) {
            cir.setReturnValue(InteractionResult.SUCCESS_SERVER);
        }
    }
}
