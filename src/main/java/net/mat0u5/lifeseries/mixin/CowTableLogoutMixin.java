package net.mat0u5.lifeseries.mixin;

import dev.kikugie.fletching_table.annotation.MixinEnvironment;
import net.mat0u5.lifeseries.entity.mothercow.CowTable;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.players.PlayerList;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(PlayerList.class)
@MixinEnvironment(type = MixinEnvironment.Env.MAIN)
public abstract class CowTableLogoutMixin {
    @Inject(method = "remove", at = @At("HEAD"))
    private void cowTable$drop(ServerPlayer player, CallbackInfo ci) {
        if (player.level().getServer().isRunning()) CowTable.dropFrom(player);
    }
}
