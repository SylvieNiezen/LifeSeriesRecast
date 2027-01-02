package net.mat0u5.lifeseries.mixin;

import dev.kikugie.fletching_table.annotation.MixinEnvironment;
import net.minecraft.world.entity.item.ItemEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(ItemEntity.class)
@MixinEnvironment(type = MixinEnvironment.Env.MAIN)
public interface PassiveAggressiveItemAccessor {
    @Accessor("age")
    void lifeseries$setAge(int age);
}
