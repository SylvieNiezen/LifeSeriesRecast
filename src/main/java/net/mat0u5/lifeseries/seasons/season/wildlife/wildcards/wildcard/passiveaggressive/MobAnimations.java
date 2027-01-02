package net.mat0u5.lifeseries.seasons.season.wildlife.wildcards.wildcard.passiveaggressive;

import net.mat0u5.lifeseries.network.packets.simple.SimplePackets;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;

import java.util.List;

public final class MobAnimations {
    private MobAnimations() {
    }

    public static void play(Entity mob, MobAnimation animation, int ticks) {
        play(mob, animation, ticks, 0.0);
    }

    public static void play(Entity mob, MobAnimation animation, int ticks, double amount) {
        List<String> packet = List.of(String.valueOf(mob.getId()), animation.name(),
                String.valueOf(ticks), String.valueOf(amount));
        for (ServerPlayer player : ((ServerLevel) mob.level()).players()) {
            if (player.distanceToSqr(mob) < 64.0 * 64.0) {
                SimplePackets.MOB_ANIMATION.sendToClient(packet, player);
            }
        }
    }
}
