package net.mat0u5.lifeseries.mixin;

import com.mojang.math.Transformation;
import dev.kikugie.fletching_table.annotation.MixinEnvironment;
import net.minecraft.world.entity.Display;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(Display.class)
@MixinEnvironment(type = MixinEnvironment.Env.MAIN)
public interface PassiveAggressiveDisplayAccessor {
    @Invoker("setTransformation")
    void lifeseries$setTransformation(Transformation transformation);
}
