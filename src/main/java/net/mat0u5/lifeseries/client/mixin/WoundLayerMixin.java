package net.mat0u5.lifeseries.client.mixin;

import dev.kikugie.fletching_table.annotation.MixinEnvironment;
import net.mat0u5.lifeseries.client.render.WoundLayer;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(AvatarRenderer.class)
@MixinEnvironment(value = "client", type = MixinEnvironment.Env.CLIENT)
public class WoundLayerMixin {
    @SuppressWarnings("unchecked")
    @Inject(method = "<init>", at = @At("TAIL"))
    private void lifeseries$addWound(EntityRendererProvider.Context context, boolean slim, CallbackInfo ci) {
        LivingEntityRendererAccessor<AvatarRenderState, PlayerModel> renderer =
                (LivingEntityRendererAccessor<AvatarRenderState, PlayerModel>) this;
        renderer.lifeseries$addLayer(new WoundLayer((AvatarRenderer<?>) (Object) this, context.getModelSet(), slim));
    }
}
