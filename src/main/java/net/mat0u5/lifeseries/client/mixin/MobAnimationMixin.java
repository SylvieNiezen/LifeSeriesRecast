package net.mat0u5.lifeseries.client.mixin;

import dev.kikugie.fletching_table.annotation.MixinEnvironment;
import net.mat0u5.lifeseries.client.MobAnimationClient;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ModelFeatureRenderer.class)
@MixinEnvironment(value = "client", type = MixinEnvironment.Env.CLIENT)
public class MobAnimationMixin {
    @Inject(method = "prepareModel", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/model/Model;setupAnim(Ljava/lang/Object;)V",
            shift = At.Shift.AFTER))
    private void lifeseries$poseMob(ModelFeatureRenderer.Submit<?> submit, CallbackInfo ci) {
        MobAnimationClient.apply(submit.model(), submit.state());
    }
}
