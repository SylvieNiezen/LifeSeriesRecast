package net.mat0u5.lifeseries.seasons.season.wildlife.wildcards.wildcard.passiveaggressive;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.WeakHashMap;

public final class PiglinMoods {
    private static final int CROWD_TICKS = 600;
    private static final Map<UUID, Long> CROWDED = new HashMap<>();
    private static final Map<Mob, LivingEntity> NOTICED = new WeakHashMap<>();

    private PiglinMoods() {
    }

    static void reset() {
        CROWDED.clear();
        NOTICED.clear();
    }

    static void tick(Mob mob) {
        if (mob.getType() == EntityTypes.PIGLIN) warn(mob);
        if (mob.getType() == EntityTypes.ZOMBIFIED_PIGLIN) crowd(mob);
    }

    private static void warn(Mob mob) {
        LivingEntity target = mob.getBrain().getMemory(MemoryModuleType.ATTACK_TARGET).orElse(null);
        if (target == null) {
            NOTICED.remove(mob);
            return;
        }
        if (NOTICED.put(mob, target) == target) return;
        mob.playSound(SoundEvents.PIGLIN_ANGRY, 1.0F, 1.0F);
        ((ServerLevel) mob.level()).sendParticles(ParticleTypes.ANGRY_VILLAGER, mob.getX(),
                mob.getY() + mob.getBbHeight() + 0.2, mob.getZ(), 3, 0.3, 0.1, 0.3, 0.0);
    }

    private static void crowd(Mob mob) {
        long now = mob.level().getGameTime();
        if (mob.hurtTime > 0 && mob.getLastHurtByMob() instanceof ServerPlayer attacker) {
            CROWDED.put(attacker.getUUID(), now + CROWD_TICKS);
        }
        ServerPlayer closest = null;
        double best = 24.0 * 24.0;
        for (ServerPlayer player : ((ServerLevel) mob.level()).players()) {
            double distance = mob.distanceToSqr(player);
            if (distance < best && AggressionController.canHunt(player)
                    && CROWDED.getOrDefault(player.getUUID(), 0L) > now) {
                best = distance;
                closest = player;
            }
        }
        if (closest == null) return;
        mob.getLookControl().setLookAt(closest, 30.0F, 30.0F);
        if (best < 1.4 * 1.4) {
            mob.getNavigation().stop();
        } else if (mob.tickCount % 5 == 0) {
            mob.getNavigation().moveTo(closest, 1.2);
        }
        if (mob.getRandom().nextInt(100) == 0) mob.playSound(SoundEvents.ZOMBIFIED_PIGLIN_ANGRY, 0.7F, 1.0F);
    }
}
