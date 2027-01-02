package net.mat0u5.lifeseries.seasons.season.wildlife.wildcards.wildcard.passiveaggressive;

import net.mat0u5.lifeseries.mixin.PassiveAggressiveOcelotAccessor;
import net.mat0u5.lifeseries.network.packets.simple.SimplePackets;
import net.mat0u5.lifeseries.seasons.season.wildlife.wildcards.wildcard.superpowers.Superpowers;
import net.mat0u5.lifeseries.seasons.season.wildlife.wildcards.wildcard.superpowers.SuperpowersWildcard;
import net.mat0u5.lifeseries.utils.player.PlayerUtils;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.animal.allay.Allay;
import net.minecraft.world.entity.animal.camel.Camel;
import net.minecraft.world.entity.animal.chicken.Chicken;
import net.minecraft.world.entity.animal.equine.AbstractHorse;
import net.minecraft.world.entity.animal.equine.SkeletonHorse;
import net.minecraft.world.entity.animal.equine.ZombieHorse;
import net.minecraft.world.entity.animal.happyghast.HappyGhast;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.monster.Enderman;
import net.minecraft.world.entity.monster.Strider;
import net.minecraft.world.entity.player.Player;

import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

public final class AggressionController {
    private static final Map<Mob, PowerState> STATES = new WeakHashMap<>();

    private AggressionController() {
    }

    public static void reset() {
        Captives.reset();
        BloodTrails.reset();
        EndermanTreasure.reset();
        STATES.forEach((mob, state) -> {
            PassivePowers.get(mob).stop(mob, state);
            PassivePowers.get(mob).shutdown(mob, state);
            mob.getNavigation().stop();
        });
        STATES.clear();
        Hunts.reset();
        PiglinMoods.reset();
        SleepPower.reset();
        CryingZombies.reset();
        SimplePackets.MOB_ANIMATION.sendToClient(List.of("clear"), PlayerUtils.getAllPlayers());
    }

    public static void tick() {
        Captives.tick();
        BloodTrails.tick();
        EndermanTreasure.tickTraps();
    }

    static void rest(Mob mob) {
        PowerState state = STATES.get(mob);
        if (state != null) {
            state.cooldown = 600;
            state.timer = 0;
            state.windup = 0;
            state.dashTicks = 0;
            state.phase = 0;
            state.path = null;
            state.route = null;
        }
        mob.getNavigation().stop();
    }

    public static void beforeNavigation(Mob mob) {
        if (CalmedMobs.contains(mob)) {
            if (mob.getBrain().hasMemoryValue(MemoryModuleType.ATTACK_TARGET)) {
                mob.getBrain().eraseMemory(MemoryModuleType.ATTACK_TARGET);
            }
            CryingZombies.tick(mob);
            return;
        }
        if (Hunts.handles(mob)) {
            Hunts.tick(mob);
            return;
        }
        if (mob instanceof Enderman enderman) {
            EndermanTreasure.tick(enderman);
            return;
        }
        PiglinMoods.tick(mob);
        MobPower power = PassivePowers.get(mob);
        if (power == null || isFriendly(mob)) {
            PowerState old = STATES.remove(mob);
            if (old != null && power != null) power.stop(mob, old);
            return;
        }
        PowerState state = STATES.computeIfAbsent(mob, key -> new PowerState());
        ServerPlayer captive = Captives.captiveOf(mob);
        if (captive != null) {
            power.carry(mob, captive, state);
            return;
        }
        updateTarget(mob, power, state);
        if (state.target != null) power.move(mob, state.target, state);
    }

    public static void afterAi(Mob mob) {
        if (mob instanceof Creeper creeper) {
            LoveCreeper.tick(creeper);
            return;
        }
        PowerState state = STATES.get(mob);
        if (state == null) return;
        if (state.cooldown > 0) state.cooldown--;
        MobPower power = PassivePowers.get(mob);
        power.tick(mob, state);
        if (state.target != null && !Captives.isCaptor(mob)) power.act(mob, state.target, state);
    }

    static boolean canHunt(ServerPlayer player) {
        return player.isAlive() && !player.isCreative() && !player.isSpectator();
    }

    static boolean isFriendly(Mob mob) {
        if (mob.getControllingPassenger() instanceof Player) return true;
        if (mob instanceof Strider && !mob.getItemBySlot(EquipmentSlot.SADDLE).isEmpty()) return true;
        if (mob instanceof HappyGhast && !mob.getItemBySlot(EquipmentSlot.BODY).isEmpty()) return true;
        if (mob instanceof Allay && mob.getBrain().hasMemoryValue(MemoryModuleType.LIKED_PLAYER)) return true;
        if (mob instanceof Chicken && isNearChickenArmy(mob)) return true;
        if (mob instanceof TamableAnimal tamable) return tamable.isTame();
        if (mob instanceof PassiveAggressiveOcelotAccessor ocelot) return ocelot.lifeseries$isTrusting();
        if (mob instanceof Camel) return mob.isSaddled();
        if (mob instanceof SkeletonHorse || mob instanceof ZombieHorse) {
            return mob.isSaddled() || ((AbstractHorse) mob).getOwnerReference() != null;
        }
        return mob instanceof AbstractHorse horse && horse.isTamed();
    }

    private static boolean isNearChickenArmy(Mob mob) {
        for (ServerPlayer player : ((ServerLevel) mob.level()).players()) {
            if (mob.distanceToSqr(player) < 64.0 * 64.0
                    && SuperpowersWildcard.hasActivePower(player, Superpowers.CHICKEN_ARMY)) return true;
        }
        return false;
    }

    private static void updateTarget(Mob mob, MobPower power, PowerState state) {
        double range = power.range();
        ServerPlayer current = state.target;
        if (current != null && (!canHunt(current) || current.level() != mob.level()
                || mob.distanceToSqr(current) > range * range * 2.25)) {
            power.stop(mob, state);
            state.target = null;
            state.path = null;
            mob.getNavigation().stop();
        }
        if (state.target != null || mob.tickCount % 10 != 0) return;

        double closest = power.noticeRange();
        closest *= closest;
        for (ServerPlayer player : ((ServerLevel) mob.level()).players()) {
            double distance = mob.distanceToSqr(player);
            if (distance < closest && canHunt(player) && power.canTarget(mob, player)
                    && mob.hasLineOfSight(player)) {
                closest = distance;
                state.target = player;
            }
        }
    }
}
