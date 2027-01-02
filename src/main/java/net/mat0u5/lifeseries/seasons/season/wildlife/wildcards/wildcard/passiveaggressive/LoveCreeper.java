package net.mat0u5.lifeseries.seasons.season.wildlife.wildcards.wildcard.passiveaggressive;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.monster.Creeper;

public final class LoveCreeper {
    private LoveCreeper() {
    }

    static void tick(Creeper creeper) {
        ServerPlayer closest = null;
        double best = 10.0 * 10.0;
        for (ServerPlayer player : ((ServerLevel) creeper.level()).players()) {
            double distance = creeper.distanceToSqr(player);
            if (distance < best && AggressionController.canHunt(player) && creeper.hasLineOfSight(player)) {
                best = distance;
                closest = player;
            }
        }
        boolean close = closest != null && best < 3.0 * 3.0;
        creeper.setSwellDir(close ? 1 : -1);
        if (closest == null) return;
        creeper.getLookControl().setLookAt(closest, 30.0F, 30.0F);
        if (close) {
            creeper.getNavigation().stop();
        } else if (creeper.tickCount % 10 == 0) {
            creeper.getNavigation().moveTo(closest, 1.0);
        }
    }

    public static void burst(Creeper creeper) {
        ServerLevel level = (ServerLevel) creeper.level();
        level.sendParticles(ParticleTypes.HEART, creeper.getX(), creeper.getY() + 1.0, creeper.getZ(),
                50, 1.5, 1.0, 1.5, 0.1);
        creeper.playSound(SoundEvents.PLAYER_LEVELUP, 1.0F, 1.6F);
        creeper.discard();
    }
}
