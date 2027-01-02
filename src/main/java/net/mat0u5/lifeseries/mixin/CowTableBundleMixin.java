package net.mat0u5.lifeseries.mixin;

import dev.kikugie.fletching_table.annotation.MixinEnvironment;
import net.mat0u5.lifeseries.entity.mothercow.CowTable;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.BundleContents;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(BundleContents.class)
@MixinEnvironment(type = MixinEnvironment.Env.MAIN)
public abstract class CowTableBundleMixin {
    @Inject(method = "canItemBeInBundle", at = @At("HEAD"), cancellable = true)
    private static void cowTable$noBundles(ItemStack stack, CallbackInfoReturnable<Boolean> cir) {
        if (CowTable.is(stack)) cir.setReturnValue(false);
    }
}
