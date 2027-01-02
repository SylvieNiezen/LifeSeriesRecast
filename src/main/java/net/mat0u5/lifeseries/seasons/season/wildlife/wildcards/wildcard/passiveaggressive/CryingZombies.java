package net.mat0u5.lifeseries.seasons.season.wildlife.wildcards.wildcard.passiveaggressive;

import net.mat0u5.lifeseries.utils.other.IdentifierHelper;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.Vec3;

import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;

public final class CryingZombies {
    private static final int CRY_TICKS = 80;
    private static final Set<EntityType<?>> TYPES = Set.of(
            EntityTypes.ZOMBIE, EntityTypes.HUSK, EntityTypes.DROWNED,
            EntityTypes.ZOMBIE_VILLAGER, EntityTypes.FROSTBITE);
    private static final String FOGGY = "FoggyMeinded";
    private static final SoundEvent CRY_SOUND = sound("passiveaggressive_zombie_cry");
    private static final SoundEvent FOGGY_CRY_SOUND = sound("passiveaggressive_zombie_cry_foggy");
    private static final Map<Mob, Cry> CRYING = new WeakHashMap<>();

    private static final class Cry {
        int ticks;
        int lastHit;
        long quietAt;
    }

    private CryingZombies() {
    }

    private static SoundEvent sound(String name) {
        return SoundEvent.createVariableRangeEvent(IdentifierHelper.lifeseries(name));
    }

    static void reset() {
        CRYING.clear();
    }

    static void tick(Mob mob) {
        if (!TYPES.contains(mob.getType())) return;
        Cry cry = CRYING.get(mob);
        if (mob.hurtTime > 0 && mob.getLastHurtByMob() instanceof ServerPlayer player
                && (cry == null || cry.lastHit != mob.getLastHurtByMobTimestamp())) {
            if (cry == null) cry = new Cry();
            cry.lastHit = mob.getLastHurtByMobTimestamp();
            cry.ticks = CRY_TICKS;
            CRYING.put(mob, cry);
            MobAnimations.play(mob, MobAnimation.CRY, CRY_TICKS);
            long now = mob.level().getGameTime();
            if (now >= cry.quietAt) {
                boolean foggy = player.getScoreboardName().equalsIgnoreCase(FOGGY);
                mob.playSound(foggy ? FOGGY_CRY_SOUND : CRY_SOUND, 1.0F, 1.0F);
                cry.quietAt = now + CRY_TICKS;
            }
        }
        if (cry == null || cry.ticks <= 0) return;
        cry.ticks--;
        mob.getNavigation().stop();
        if (mob.hurtTime == 0) mob.setDeltaMovement(0.0, Math.min(0.0, mob.getDeltaMovement().y), 0.0);
        ServerLevel level = (ServerLevel) mob.level();
        if (cry.ticks % 2 == 0) {
            Vec3 forward = Vec3.directionFromRotation(0.0F, mob.yBodyRot);
            Vec3 eyes = mob.getEyePosition().add(forward.scale(0.3)).add(0.0, -0.6, 0.0);
            level.sendParticles(ParticleTypes.SPLASH, eyes.x, eyes.y, eyes.z, 6, 0.15, 0.02, 0.15, 0.0);
        }
    }
}
