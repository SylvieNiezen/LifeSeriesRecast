package net.mat0u5.lifeseries.mixin;

import dev.kikugie.fletching_table.annotation.MixinEnvironment;
import net.mat0u5.lifeseries.seasons.season.wildlife.wildcards.wildcard.PassiveAggressiveSwap;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffectUtil;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.monster.ElderGuardian;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

import java.util.List;

@Mixin(ElderGuardian.class)
@MixinEnvironment(type = MixinEnvironment.Env.MAIN)
public abstract class PassiveAggressiveElderGuardianMixin {
    @Redirect(method = "customServerAiStep", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/effect/MobEffectUtil;addEffectToPlayersAround(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/phys/Vec3;DLnet/minecraft/world/effect/MobEffectInstance;I)Ljava/util/List;"))
    private List<ServerPlayer> passiveAggressive$noMiningFatigue(ServerLevel level, Entity source, Vec3 position,
                                                               double radius, MobEffectInstance effect, int limit) {
        if (PassiveAggressiveSwap.isEnabled()) return List.of();
        return MobEffectUtil.addEffectToPlayersAround(level, source, position, radius, effect, limit);
    }
}
