package net.mat0u5.lifeseries.client.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.kikugie.fletching_table.annotation.MixinEnvironment;
import net.mat0u5.lifeseries.client.MobAnimationClient;
import net.mat0u5.matlib.client.utils.interfaces.IEntityRenderState;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.ThrownItemRenderer;
import net.minecraft.client.renderer.entity.state.ThrownItemRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ThrownItemRenderer.class)
@MixinEnvironment(value = "client", type = MixinEnvironment.Env.CLIENT)
public class ThrownItemRendererMixin {
    @Inject(method = "submit(Lnet/minecraft/client/renderer/entity/state/ThrownItemRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;Lnet/minecraft/client/renderer/state/level/CameraRenderState;)V",
            at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/vertex/PoseStack;scale(FFF)V",
                    shift = At.Shift.AFTER))
    private void lifeseries$hugeSnowball(ThrownItemRenderState state, PoseStack poseStack,
                                         SubmitNodeCollector collector, CameraRenderState camera, CallbackInfo ci) {
        if (state instanceof IEntityRenderState accessor) {
            Entity entity = accessor.ml$getEntity();
            if (entity != null && MobAnimationClient.isHuge(entity.getId())) poseStack.scale(4.0F, 4.0F, 4.0F);
        }
    }
}
