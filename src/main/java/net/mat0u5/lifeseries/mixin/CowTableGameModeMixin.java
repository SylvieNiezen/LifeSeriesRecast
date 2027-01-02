package net.mat0u5.lifeseries.mixin;

import dev.kikugie.fletching_table.annotation.MixinEnvironment;
import net.mat0u5.lifeseries.entity.mothercow.CowTable;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.ServerPlayerGameMode;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.DecoratedPotBlock;
import net.minecraft.world.level.block.ShelfBlock;
import net.minecraft.world.phys.BlockHitResult;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ServerPlayerGameMode.class)
@MixinEnvironment(type = MixinEnvironment.Env.MAIN)
public abstract class CowTableGameModeMixin {
    @Shadow
    @Final
    protected ServerPlayer player;

    @Inject(method = "useItemOn", at = @At("HEAD"), cancellable = true)
    private void cowTable$noDisplays(ServerPlayer user, Level level, ItemStack stack, InteractionHand hand,
                                     BlockHitResult hit, CallbackInfoReturnable<InteractionResult> cir) {
        boolean placing = user.isSecondaryUseActive()
                && (!user.getMainHandItem().isEmpty() || !user.getOffhandItem().isEmpty());
        if (!placing && !CowTable.inSession() && level instanceof ServerLevel server
                && CowTable.isPlaced(server, hit.getBlockPos())) {
            CowTable.locked(user);
            cir.setReturnValue(InteractionResult.FAIL);
            return;
        }
        Block block = level.getBlockState(hit.getBlockPos()).getBlock();
        boolean pot = block instanceof DecoratedPotBlock && CowTable.is(stack);
        boolean shelf = block instanceof ShelfBlock && user.getInventory().hasAnyMatching(CowTable::is);
        if (pot || shelf) cir.setReturnValue(InteractionResult.FAIL);
    }

    @Inject(method = "destroyBlock", at = @At("HEAD"), cancellable = true)
    private void cowTable$dropTable(BlockPos pos, CallbackInfoReturnable<Boolean> cir) {
        ServerLevel level = (ServerLevel) player.level();
        if (!CowTable.inSession() && !player.isCreative() && CowTable.isPlaced(level, pos)) {
            CowTable.locked(player);
            cir.setReturnValue(false);
        } else if (CowTable.mine(level, pos)) {
            cir.setReturnValue(true);
        }
    }
}
