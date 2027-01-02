package net.mat0u5.lifeseries.mixin;

import dev.kikugie.fletching_table.annotation.MixinEnvironment;
import net.mat0u5.lifeseries.entity.mothercow.CowTable;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.item.ItemEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(Mob.class)
@MixinEnvironment(type = MixinEnvironment.Env.MAIN)
public abstract class CowTableMobMixin {
    @Redirect(method = "aiStep", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/item/ItemEntity;hasPickUpDelay()Z"))
    private boolean cowTable$noMobPickup(ItemEntity item) {
        return item.hasPickUpDelay() || CowTable.is(item.getItem());
    }
}
