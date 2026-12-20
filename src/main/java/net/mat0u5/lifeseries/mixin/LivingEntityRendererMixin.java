package net.mat0u5.lifeseries.client.mixin;
 
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import dev.kikugie.fletching_table.annotation.MixinEnvironment;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
 
@Mixin(value = LivingEntityRenderer.class, priority = 2)
@MixinEnvironment(value = "client", type = MixinEnvironment.Env.CLIENT)
public abstract class LivingEntityRendererMixin {
 
    //? if >= 26.1 {
    @ModifyReturnValue(method = "isEntityUpsideDown", at = @At("RETURN"))
    private static boolean upsideDownWhenGravityFlips(boolean original, LivingEntity entity) {
        if (original) return true;
        if (entity.getAttributes() == null) return false;
 
        // Same flip that "Dinnerbone" gets, including the head.
        return entity.getAttributeValue(Attributes.GRAVITY) < 0;
    }
    //?}
}
 