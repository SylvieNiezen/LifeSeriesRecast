package net.mat0u5.lifeseries.mixin;

import dev.kikugie.fletching_table.annotation.MixinEnvironment;
import net.mat0u5.lifeseries.entity.mothercow.CowTable;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerInput;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(AbstractContainerMenu.class)
@MixinEnvironment(type = MixinEnvironment.Env.MAIN)
public abstract class CowTableMenuMixin {
    @Inject(method = "clicked", at = @At("HEAD"), cancellable = true)
    private void cowTable$noStorage(int slotIndex, int buttonNum, ContainerInput input, Player player,
                                    CallbackInfo ci) {
        AbstractContainerMenu menu = (AbstractContainerMenu) (Object) this;
        if (!(player instanceof ServerPlayer) || !CowTable.blocksClick(menu, slotIndex, buttonNum, input, player)) {
            return;
        }
        menu.sendAllDataToRemote();
        ci.cancel();
    }
}
