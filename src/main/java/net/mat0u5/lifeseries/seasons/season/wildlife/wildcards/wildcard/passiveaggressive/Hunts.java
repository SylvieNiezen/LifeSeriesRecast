package net.mat0u5.lifeseries.seasons.season.wildlife.wildcards.wildcard.passiveaggressive;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.NeutralMob;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.animal.bee.Bee;
import net.minecraft.world.entity.animal.equine.AbstractHorse;
import net.minecraft.world.entity.animal.polarbear.PolarBear;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.item.Items;

import java.util.HashMap;
import java.util.Map;
import java.util.WeakHashMap;

public final class Hunts {
    private record Hunter(double range, boolean everything, SoundEvent warning, float pitch, boolean particles,
                          int warningTicks) {
    }

    private static final class Hunt {
        LivingEntity prey;
        int warning;
    }

    private static final int WARNING_TICKS = 20;
    private static final Map<EntityType<?>, Hunter> HUNTERS = new HashMap<>();
    private static final Map<Mob, Hunt> HUNTS = new WeakHashMap<>();

    static {
        add(EntityTypes.BEE, 16.0, false, SoundEvents.BEE_LOOP_AGGRESSIVE, 1.0F, false, WARNING_TICKS);
        add(EntityTypes.SPIDER, 16.0, false, SoundEvents.SPIDER_AMBIENT, 0.6F, false, WARNING_TICKS);
        add(EntityTypes.CAVE_SPIDER, 16.0, false, SoundEvents.SPIDER_AMBIENT, 0.9F, false, WARNING_TICKS);
        add(EntityTypes.DOLPHIN, 16.0, false, SoundEvents.DOLPHIN_ATTACK, 0.6F, true, WARNING_TICKS);
        add(EntityTypes.POLAR_BEAR, 16.0, false, null, 1.0F, false, 0);
        add(EntityTypes.IRON_GOLEM, 16.0, true, SoundEvents.IRON_GOLEM_DAMAGE, 0.6F, true, WARNING_TICKS);
        add(EntityTypes.WOLF, 16.0, true, null, 1.0F, false, WARNING_TICKS);
        add(EntityTypes.LLAMA, 14.0, true, SoundEvents.LLAMA_ANGRY, 1.0F, true, WARNING_TICKS);
        add(EntityTypes.TRADER_LLAMA, 14.0, true, SoundEvents.LLAMA_ANGRY, 1.2F, true, WARNING_TICKS);
    }

    private Hunts() {
    }

    private static void add(EntityType<?> type, double range, boolean everything, SoundEvent warning, float pitch,
                            boolean particles, int warningTicks) {
        HUNTERS.put(type, new Hunter(range, everything, warning, pitch, particles, warningTicks));
    }

    static boolean handles(Mob mob) {
        return HUNTERS.containsKey(mob.getType());
    }

    static void tick(Mob mob) {
        Hunter hunter = HUNTERS.get(mob.getType());
        Hunt hunt = HUNTS.computeIfAbsent(mob, key -> new Hunt());

        if (hunt.prey != null && (!isPrey(mob, hunter, hunt.prey)
                || mob.distanceToSqr(hunt.prey) > hunter.range * hunter.range * 2.25 || !canHuntNow(mob))) {
            calm(mob, hunt);
        }
        if (hunt.prey == null) {
            if (mob.tickCount % 10 != 0 || !canHuntNow(mob)) return;
            hunt.prey = find(mob, hunter);
            if (hunt.prey == null) return;
            hunt.warning = hunter.warningTicks;
            warn(mob, hunter);
        }

        if (hunt.warning > 0) {
            hunt.warning--;
            mob.getNavigation().stop();
            mob.getLookControl().setLookAt(hunt.prey, 60.0F, 60.0F);
            mob.setTarget(null);
            return;
        }
        mob.setTarget(hunt.prey);
    }

    static void reset() {
        HUNTS.forEach((mob, hunt) -> {
            if (hunt.prey != null) calm(mob, hunt);
        });
        HUNTS.clear();
    }

    private static void calm(Mob mob, Hunt hunt) {
        hunt.prey = null;
        hunt.warning = 0;
        mob.setTarget(null);
        if (mob instanceof NeutralMob neutral) neutral.stopBeingAngry();
        mob.getNavigation().stop();
    }

    private static boolean canHuntNow(Mob mob) {
        if (mob instanceof TamableAnimal tamable && tamable.isTame()) return false;
        if (mob instanceof AbstractHorse horse && horse.isTamed()) return false;
        if (mob instanceof Bee bee && bee.hasStung()) return false;
        if (mob.getType() == EntityTypes.SPIDER || mob.getType() == EntityTypes.CAVE_SPIDER) {
            return NeutralRules.isLit(mob);
        }
        if (mob instanceof PolarBear bear) return !bear.isBaby() && !NeutralRules.hasCubNearby(bear);
        return !mob.isBaby();
    }

    private static boolean isPrey(Mob mob, Hunter hunter, LivingEntity other) {
        if (other == mob || !other.isAlive() || other.level() != mob.level()) return false;
        if (mob.getType() == EntityTypes.WOLF && other.getMainHandItem().is(Items.BONE)) return false;
        if (other instanceof ServerPlayer player) return AggressionController.canHunt(player);
        if (!hunter.everything || other instanceof ArmorStand || other.isInvulnerable()) return false;
        if (!BuiltInRegistries.ENTITY_TYPE.getKey(other.getType()).getNamespace().equals("minecraft")) return false;
        if (other.getType() == mob.getType()) return false;
        if (mob.getType() == EntityTypes.LLAMA || mob.getType() == EntityTypes.TRADER_LLAMA) {
            if (other.getType() == EntityTypes.LLAMA || other.getType() == EntityTypes.TRADER_LLAMA) return false;
            if (mob.getType() == EntityTypes.TRADER_LLAMA && other.getType() == EntityTypes.WANDERING_TRADER) {
                return false;
            }
        }
        return mob.canAttack(other);
    }

    private static LivingEntity find(Mob mob, Hunter hunter) {
        LivingEntity closest = null;
        double best = hunter.range * hunter.range;
        ServerLevel level = (ServerLevel) mob.level();
        Iterable<? extends LivingEntity> nearby = hunter.everything
                ? level.getEntitiesOfClass(LivingEntity.class, mob.getBoundingBox().inflate(hunter.range))
                : level.players();
        for (LivingEntity other : nearby) {
            double distance = mob.distanceToSqr(other);
            if (distance < best && isPrey(mob, hunter, other) && mob.hasLineOfSight(other)) {
                best = distance;
                closest = other;
            }
        }
        return closest;
    }

    private static void warn(Mob mob, Hunter hunter) {
        if (hunter.warning != null) mob.playSound(hunter.warning, 1.0F, hunter.pitch);
        if (hunter.particles) {
            ((ServerLevel) mob.level()).sendParticles(ParticleTypes.ANGRY_VILLAGER, mob.getX(),
                    mob.getY() + mob.getBbHeight() + 0.2, mob.getZ(), 3, 0.3, 0.1, 0.3, 0.0);
        }
        if (mob.getType() == EntityTypes.IRON_GOLEM) MobAnimations.play(mob, MobAnimation.ARMS_UP, WARNING_TICKS);
        if (mob.getType() == EntityTypes.WOLF || mob.getType() == EntityTypes.LLAMA
                || mob.getType() == EntityTypes.TRADER_LLAMA) {
            MobAnimations.play(mob, MobAnimation.HEAD_DOWN, WARNING_TICKS);
        }
    }
}
