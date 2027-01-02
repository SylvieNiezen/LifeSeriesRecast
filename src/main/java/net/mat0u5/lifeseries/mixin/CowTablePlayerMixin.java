package net.mat0u5.lifeseries.mixin;

import dev.kikugie.fletching_table.annotation.MixinEnvironment;
import net.mat0u5.lifeseries.entity.mothercow.CowTable;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Player.class)
@MixinEnvironment(type = MixinEnvironment.Env.MAIN)
public abstract class CowTablePlayerMixin {
    @Inject(method = "interactOn", at = @At("HEAD"), cancellable = true)
    private void cowTable$noEntities(Entity entity, InteractionHand hand, Vec3 location,
                                     CallbackInfoReturnable<InteractionResult> cir) {
        Player player = (Player) (Object) this;
        if (CowTable.is(player.getItemInHand(hand))) cir.setReturnValue(InteractionResult.FAIL);
    }
}
