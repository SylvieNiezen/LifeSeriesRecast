package net.mat0u5.lifeseries.mixin;

import dev.kikugie.fletching_table.annotation.MixinEnvironment;
import net.mat0u5.lifeseries.entity.mothercow.CowTable;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.EnchantmentMenu;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(EnchantmentMenu.class)
@MixinEnvironment(type = MixinEnvironment.Env.MAIN)
public abstract class CowTableEnchantMixin {
    @Shadow
    @Final
    private ContainerLevelAccess access;

    @Inject(method = "clickMenuButton", at = @At("HEAD"), cancellable = true)
    private void cowTable$sessionOnly(Player player, int buttonId, CallbackInfoReturnable<Boolean> cir) {
        if (!(player instanceof ServerPlayer user) || CowTable.inSession()) return;
        boolean cowTable = access.evaluate(
                (level, pos) -> level instanceof ServerLevel server && CowTable.isPlaced(server, pos), false);
        if (!cowTable) return;
        CowTable.locked(user);
        cir.setReturnValue(false);
    }
}
