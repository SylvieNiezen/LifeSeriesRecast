package net.mat0u5.lifeseries.mixin;

import dev.kikugie.fletching_table.annotation.MixinEnvironment;
import net.minecraft.world.entity.animal.feline.Ocelot;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(Ocelot.class)
@MixinEnvironment(type = MixinEnvironment.Env.MAIN)
public interface PassiveAggressiveOcelotAccessor {
    @Invoker("isTrusting")
    boolean lifeseries$isTrusting();
}
