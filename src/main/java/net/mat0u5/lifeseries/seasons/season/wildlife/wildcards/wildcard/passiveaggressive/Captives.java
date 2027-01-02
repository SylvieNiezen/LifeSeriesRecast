package net.mat0u5.lifeseries.seasons.season.wildlife.wildcards.wildcard.passiveaggressive;

import net.mat0u5.lifeseries.utils.other.IdentifierHelper;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public final class Captives {
    enum Hold {
        MOUNT, SWALLOW, HEAD
    }

    private static final class Captive {
        private final Mob captor;
        private final ServerPlayer player;
        private final Hold hold;
        private int age;

        private Captive(Mob captor, ServerPlayer player, Hold hold) {
            this.captor = captor;
            this.player = player;
            this.hold = hold;
        }
    }

    private static final int HIDE_TICKS = 60;
    private static final Map<UUID, Captive> CAPTIVES = new HashMap<>();

    private Captives() {
    }

    static boolean isCaptive(ServerPlayer player) {
        return CAPTIVES.containsKey(player.getUUID());
    }

    static ServerPlayer captiveOf(Mob mob) {
        for (Captive captive : CAPTIVES.values()) {
            if (captive.captor == mob) return captive.player;
        }
        return null;
    }

    public static boolean isCaptor(Entity entity) {
        for (Captive captive : CAPTIVES.values()) {
            if (captive.captor == entity) return true;
        }
        return false;
    }

    public static boolean holds(Entity player) {
        Captive captive = CAPTIVES.get(player.getUUID());
        return captive != null && captive.player == player && captive.hold != Hold.HEAD;
    }

    static boolean grab(Mob mob, ServerPlayer player, Hold hold) {
        if (isCaptive(player) || isCaptor(mob)) return false;
        if (player.isSleeping()) player.stopSleeping();
        if (hold == Hold.HEAD) {
            mob.noPhysics = true;
            mob.setNoGravity(true);
        } else {
            player.stopRiding();
            if (!player.startRiding(mob, true, true)) return false;
        }
        Captive captive = new Captive(mob, player, hold);
        CAPTIVES.put(player.getUUID(), captive);
        mob.getNavigation().stop();
        if (hold == Hold.HEAD) perch(captive);
        if (hold == Hold.SWALLOW) {
            shrink(player);
            hide(player);
        }
        return true;
    }

    static void tick() {
        for (Captive captive : new ArrayList<>(CAPTIVES.values())) {
            if (!stillHeld(captive)) {
                release(captive.player);
                continue;
            }
            captive.age++;
            if (captive.hold == Hold.HEAD) {
                perch(captive);
            } else if (captive.player.getVehicle() != captive.captor) {
                captive.player.startRiding(captive.captor, true, true);
            }
            if (captive.hold == Hold.SWALLOW && captive.age % 20 == 0) hide(captive.player);
        }
    }

    public static void punch(ServerPlayer player) {
        Captive captive = CAPTIVES.get(player.getUUID());
        if (captive == null || captive.player != player || !captive.captor.isAlive()) return;
        if (captive.hold == Hold.HEAD && player.getXRot() > -35.0F) return;
        player.attack(captive.captor);
    }

    public static void release(ServerPlayer player) {
        Captive captive = CAPTIVES.get(player.getUUID());
        if (captive == null || captive.player != player) return;
        CAPTIVES.remove(player.getUUID());
        if (captive.hold == Hold.HEAD) {
            captive.captor.noPhysics = false;
            captive.captor.setNoGravity(false);
            MobAnimations.play(captive.captor, MobAnimation.ON_HEAD, 0);
        } else if (player.getVehicle() == captive.captor) {
            player.stopRiding();
        }
        if (captive.hold == Hold.SWALLOW) reveal(player);
        AggressionController.rest(captive.captor);
    }

    static void reset() {
        for (Captive captive : new ArrayList<>(CAPTIVES.values())) {
            release(captive.player);
        }
        CAPTIVES.clear();
    }

    private static boolean stillHeld(Captive captive) {
        Mob captor = captive.captor;
        ServerPlayer player = captive.player;
        if (!captor.isAlive() || captor.isRemoved() || player.isRemoved()) return false;
        if (!AggressionController.canHunt(player) || player.level() != captor.level()) return false;
        if (AggressionController.isFriendly(captor)) return false;
        return captive.hold == Hold.HEAD || player.distanceToSqr(captor) < 64.0;
    }

    private static void perch(Captive captive) {
        Mob mob = captive.captor;
        ServerPlayer player = captive.player;
        mob.setDeltaMovement(Vec3.ZERO);
        mob.setPos(player.getX(), player.getY() + player.getBbHeight(), player.getZ());
        mob.setYRot(player.getYRot());
        mob.setYBodyRot(player.getYRot());
        mob.fallDistance = 0.0;
        if (captive.age % 20 == 0) MobAnimations.play(mob, MobAnimation.ON_HEAD, 40, player.getId());
    }

    private static Identifier shrinkId() {
        return IdentifierHelper.lifeseries("passiveaggressive_swallowed");
    }

    private static void shrink(ServerPlayer player) {
        AttributeInstance scale = player.getAttribute(Attributes.SCALE);
        if (scale != null) {
            scale.addOrUpdateTransientModifier(new AttributeModifier(shrinkId(), -0.9,
                    AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
        }
    }

    private static void hide(ServerPlayer player) {
        player.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, HIDE_TICKS, 0, false, false, false));
        player.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, HIDE_TICKS, 0, false, false, false));
    }

    private static void reveal(ServerPlayer player) {
        AttributeInstance scale = player.getAttribute(Attributes.SCALE);
        if (scale != null) scale.removeModifier(shrinkId());
        MobEffectInstance blindness = player.getEffect(MobEffects.BLINDNESS);
        if (blindness != null && blindness.getDuration() <= HIDE_TICKS) player.removeEffect(MobEffects.BLINDNESS);
        MobEffectInstance invisibility = player.getEffect(MobEffects.INVISIBILITY);
        if (invisibility != null && invisibility.getDuration() <= HIDE_TICKS) {
            player.removeEffect(MobEffects.INVISIBILITY);
        }
    }
}
