package net.mat0u5.lifeseries.seasons.season.wildlife.wildcards.wildcard.passiveaggressive;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.Mob;

public class StompPower extends MobPower {
    private static final double RADIUS = 4.5;

    public StompPower() {
        super(1.3, 3.0F, 0.6, 80, 26);
    }

    @Override
    protected boolean canStart(Mob mob, ServerPlayer target, PowerState state) {
        return isWithin(mob, target, RADIUS);
    }

    @Override
    protected void signal(Mob mob, ServerPlayer target, PowerState state) {
        sound(mob, SoundEvents.SNIFFER_SNIFFING, 0.7F);
        MobAnimations.play(mob, MobAnimation.PUFF_NOSE, windupTicks + 6);
    }

    @Override
    protected void winding(Mob mob, ServerPlayer target, PowerState state) {
        if (state.windup % 5 == 0) particles(mob, ParticleTypes.SNEEZE, nose(mob), 6, 0.3);
    }

    @Override
    protected void strike(Mob mob, ServerPlayer target, PowerState state) {
        state.cooldown = cooldownTicks;
        ServerLevel level = (ServerLevel) mob.level();
        level.sendParticles(ParticleTypes.EXPLOSION, mob.getX(), mob.getY() + 0.2, mob.getZ(), 6, 1.5, 0.1, 1.5, 0.0);
        sound(mob, SoundEvents.SNIFFER_STEP);
        for (ServerPlayer player : level.players()) {
            if (!AggressionController.canHunt(player) || !isWithin(mob, player, RADIUS)) continue;
            if (hit(mob, player)) launch(player, 0.0, 0.5, 0.0);
        }
    }
}
