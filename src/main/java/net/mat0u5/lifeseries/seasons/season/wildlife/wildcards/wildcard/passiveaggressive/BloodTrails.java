package net.mat0u5.lifeseries.seasons.season.wildlife.wildcards.wildcard.passiveaggressive;

import com.mojang.math.Transformation;
import net.mat0u5.lifeseries.mixin.PassiveAggressiveDisplayAccessor;
import net.mat0u5.lifeseries.mixin.PassiveAggressiveItemDisplayAccessor;
import net.mat0u5.lifeseries.registries.ParticleRegistry;
import net.mat0u5.lifeseries.seasons.season.wildlife.WildLifeConfig;
import net.mat0u5.lifeseries.utils.other.IdentifierHelper;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.ArrayDeque;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.UUID;

public final class BloodTrails {
    public static final String TAG = "lifeseries_blood";
    private static final int MAX_SPOTS = 1500;

    private static final class Wound {
        private final MinecraftServer server;
        private final boolean right;
        private int ticks = ticks(WildLifeConfig.get().PASSIVE_WOUND_TIME.get());
        private int standing;
        private Vec3 lastSpot;

        private Wound(MinecraftServer server, boolean right) {
            this.server = server;
            this.right = right;
        }
    }

    private record Spot(Display.ItemDisplay display, int expires) {
    }

    private static final Map<UUID, Wound> WOUNDS = new HashMap<>();
    private static final ArrayDeque<Spot> SPOTS = new ArrayDeque<>();
    private static int clock;

    private BloodTrails() {
    }

    static void bleed(ServerPlayer player, Mob biter) {
        ServerLevel level = (ServerLevel) player.level();
        boolean right = biter.position().subtract(player.position()).dot(side(player)) >= 0.0;
        Wound wound = new Wound(level.getServer(), right);
        WOUNDS.put(player.getUUID(), wound);
        gush(level, player, wound, 40, 0.16);
        level.playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvent.createVariableRangeEvent(Identifier.parse("minecraft:block.honey_block.break")),
                SoundSource.PLAYERS, 1.5F, 0.6F);
        show(player, wound);
    }

    private static void show(ServerPlayer player, Wound wound) {
        MobAnimations.play(player, MobAnimation.WOUND, 40, wound.right ? 1.0 : 0.0);
    }

    static void tick() {
        clock++;
        Iterator<Map.Entry<UUID, Wound>> wounds = WOUNDS.entrySet().iterator();
        while (wounds.hasNext()) {
            Map.Entry<UUID, Wound> entry = wounds.next();
            Wound wound = entry.getValue();
            ServerPlayer player = wound.server.getPlayerList().getPlayer(entry.getKey());
            boolean expired = --wound.ticks <= 0;
            if (player == null) {
                if (expired) wounds.remove();
                continue;
            }
            if (expired || !player.isAlive()) {
                MobAnimations.play(player, MobAnimation.WOUND, 0);
                wounds.remove();
                continue;
            }
            drip(wound, player);
        }
        SPOTS.removeIf(spot -> {
            if (spot.expires > clock) return false;
            spot.display.discard();
            return true;
        });
    }

    private static void drip(Wound wound, ServerPlayer player) {
        ServerLevel level = (ServerLevel) player.level();
        if (clock % 20 == 0) show(player, wound);
        if (clock % 12 == 0) gush(level, player, wound, 7, 0.11);
        else if (clock % 12 < 5) gush(level, player, wound, 2, 0.06);
        if (!player.onGround() || player.isInWater() || player.isSpectator()) return;
        wound.standing++;
        boolean moved = wound.lastSpot == null || wound.lastSpot.distanceToSqr(player.position()) > 1.2;
        if (moved || wound.standing >= 30) {
            wound.standing = 0;
            wound.lastSpot = player.position();
            spot(level, player);
        }
    }

    private static Vec3 side(ServerPlayer player) {
        double yaw = Math.toRadians(player.yBodyRot);
        return new Vec3(-Math.cos(yaw), 0.0, -Math.sin(yaw));
    }

    private static Vec3 back(ServerPlayer player) {
        double yaw = Math.toRadians(player.yBodyRot);
        return new Vec3(Math.sin(yaw), 0.0, -Math.cos(yaw));
    }

    private static Vec3 source(ServerPlayer player, boolean right) {
        double height = player.isCrouching() ? 0.3 : 0.42;
        return player.position().add(side(player).scale(right ? 0.12 : -0.12)).add(back(player).scale(0.16))
                .add(0.0, height, 0.0);
    }

    private static void gush(ServerLevel level, ServerPlayer player, Wound wound, int drops, double force) {
        RandomSource random = player.getRandom();
        Vec3 from = source(player, wound.right);
        Vec3 out = back(player).scale(force);
        for (int i = 0; i < drops; i++) {
            level.sendParticles(ParticleRegistry.BLOOD, from.x, from.y, from.z, 0,
                    out.x + (random.nextDouble() - 0.5) * 0.07,
                    random.nextDouble() * force,
                    out.z + (random.nextDouble() - 0.5) * 0.07, 1.0);
        }
    }

    private static void spot(ServerLevel level, ServerPlayer player) {
        RandomSource random = player.getRandom();
        float size = 0.35F + random.nextFloat() * 0.3F;
        float turn = random.nextFloat() * (float) (Math.PI * 2.0);
        Display.ItemDisplay display = new Display.ItemDisplay(EntityTypes.ITEM_DISPLAY, level);
        display.setPos(player.getX() + (random.nextDouble() - 0.5) * 0.4,
                player.getY() + size / 32.0F + random.nextFloat() * 0.006F + 0.002F,
                player.getZ() + (random.nextDouble() - 0.5) * 0.4);
        ((PassiveAggressiveItemDisplayAccessor) display).lifeseries$setItemStack(splat(random));
        ((PassiveAggressiveItemDisplayAccessor) display).lifeseries$setItemTransform(ItemDisplayContext.FIXED);
        ((PassiveAggressiveDisplayAccessor) display).lifeseries$setTransformation(new Transformation(null,
                new Quaternionf().rotationY(turn).rotateX((float) (-Math.PI / 2.0)),
                new Vector3f(size, size, size), null));
        display.addTag(TAG);
        level.addFreshEntity(display);
        SPOTS.add(new Spot(display, clock + ticks(WildLifeConfig.get().PASSIVE_BLOOD_TIME.get())));
        if (SPOTS.size() > MAX_SPOTS) SPOTS.poll().display.discard();
    }

    private static ItemStack splat(RandomSource random) {
        ItemStack stack = new ItemStack(Items.DYE.red());
        stack.set(DataComponents.ITEM_MODEL, IdentifierHelper.lifeseries("blood_splat_" + (1 + random.nextInt(3))));
        return stack;
    }

    private static int ticks(int seconds) {
        return Math.clamp(seconds, 1, 86400) * 20;
    }

    static void reset() {
        WOUNDS.clear();
        SPOTS.forEach(spot -> spot.display.discard());
        SPOTS.clear();
    }
}
