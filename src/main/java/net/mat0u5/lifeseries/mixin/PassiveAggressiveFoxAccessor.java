package net.mat0u5.lifeseries.mixin;

import dev.kikugie.fletching_table.annotation.MixinEnvironment;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.fox.Fox;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(Fox.class)
@MixinEnvironment(type = MixinEnvironment.Env.MAIN)
public interface PassiveAggressiveFoxAccessor {
    @Invoker("trusts")
    boolean lifeseries$trusts(LivingEntity entity);
}
