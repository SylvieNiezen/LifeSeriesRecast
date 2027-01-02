package net.mat0u5.lifeseries.entity.mothercow;

import net.mat0u5.lifeseries.seasons.season.wildlife.WildLifeConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

public final class CowFinale {
    public static final int FUSE_TICKS = 60;
    private static final int FLIGHT_TICKS = 40;
    private static final int COW_TICKS = 50;
    private static final int COW_COUNT = 14;

    private static final class Flight {
        private final ItemEntity item;
        private final Vec3 from;
        private final Vec3 to;
        private int ticks;

        private Flight(ItemEntity item, Vec3 from, Vec3 to) {
            this.item = item;
            this.from = from;
            this.to = to;
        }
    }

    private static final class FlyingCow {
        private final Mob cow;
        private int ticks = COW_TICKS;

        private FlyingCow(Mob cow) {
            this.cow = cow;
        }
    }

    private static final List<Flight> FLIGHTS = new ArrayList<>();
    private static final List<FlyingCow> COWS = new ArrayList<>();

    private CowFinale() {
    }

    static boolean isFlying(ItemEntity item) {
        return FLIGHTS.stream().anyMatch(flight -> flight.item == item);
    }

    static void reset() {
        FLIGHTS.clear();
        COWS.clear();
    }

    static void charge(MotherCow boss, ServerLevel level, int ticks) {
        boss.setDeltaMovement(0.0, boss.getDeltaMovement().y, 0.0);
        level.sendParticles(ParticleTypes.ELECTRIC_SPARK, boss.getX(), boss.getY() + boss.getBbHeight() * 0.5,
                boss.getZ(), 4 + ticks / 4, 0.7, 1.1, 0.7, 0.2);
        if (ticks % Math.max(3, 14 - ticks / 5) == 0) {
            boss.playSound(MotherCow.cowSound("ambient"), 5.0F, 0.5F + ticks / 50.0F);
        }
        if (ticks == 1) boss.playSound(SoundEvents.CREEPER_PRIMED, 5.0F, 0.5F);
    }

    static void explode(MotherCow boss, ServerLevel level) {
        Vec3 center = boss.position().add(0.0, boss.getBbHeight() * 0.5, 0.0);
        level.sendParticles(ParticleTypes.EXPLOSION_EMITTER, center.x, center.y, center.z, 3, 1.0, 0.5, 1.0, 0.0);
        level.playSound(null, center.x, center.y, center.z, SoundEvents.GENERIC_EXPLODE.value(),
                SoundSource.HOSTILE, 6.0F, 0.7F);
        knock(boss, level);
        launchCows(boss, level);
        for (String entry : WildLifeConfig.get().COWBOSS_LOOT.get()) {
            loot(boss, level, entry);
        }
    }

    private static void knock(MotherCow boss, ServerLevel level) {
        for (ServerPlayer player : level.players()) {
            if (player.isSpectator() || player.distanceToSqr(boss) > 14.0 * 14.0) continue;
            Vec3 away = player.position().subtract(boss.position());
            Vec3 flat = new Vec3(away.x, 0.0, away.z);
            flat = flat.lengthSqr() < 0.01 ? new Vec3(1.0, 0.0, 0.0) : flat.normalize();
            player.push(flat.x * 1.4, 0.55, flat.z * 1.4);
            player.syncVelocity = true;
        }
    }

    private static void launchCows(MotherCow boss, ServerLevel level) {
        for (int i = 0; i < COW_COUNT; i++) {
            Mob cow = EntityTypes.COW.spawn(level, boss.blockPosition().above(), EntitySpawnReason.TRIGGERED);
            if (cow == null) continue;
            cow.addTag(MotherCowAttacks.HERD_TAG);
            cow.setPermanentlyInvulnerable(true);
            double angle = i * Math.PI * 2.0 / COW_COUNT;
            double speed = 0.6 + boss.getRandom().nextDouble() * 0.5;
            cow.setDeltaMovement(Math.cos(angle) * speed, 0.5 + boss.getRandom().nextDouble() * 0.5,
                    Math.sin(angle) * speed);
            cow.needsSync = true;
            COWS.add(new FlyingCow(cow));
        }
    }

    private static void loot(MotherCow boss, ServerLevel level, String entry) {
        String[] parts = entry.trim().split("\\s+");
        Identifier id = Identifier.tryParse(parts[0]);
        if (id == null || !BuiltInRegistries.ITEM.containsKey(id)) return;
        Item item = BuiltInRegistries.ITEM.getValue(id);
        int count = 1;
        if (parts.length > 1) {
            try {
                String[] range = parts[1].split("-");
                int low = Integer.parseInt(range[0]);
                int high = range.length > 1 ? Integer.parseInt(range[1]) : low;
                count = low + boss.getRandom().nextInt(Math.max(1, high - low + 1));
            } catch (NumberFormatException ignored) {
            }
        }
        count = Math.min(count, 2304);
        if (item == Items.ENCHANTING_TABLE) {
            for (int i = 0; i < Math.min(count, 16); i++) {
                launchTable(boss, level);
            }
            return;
        }
        while (count > 0) {
            ItemStack stack = new ItemStack(item);
            stack.setCount(Math.min(count, stack.getMaxStackSize()));
            count -= stack.getCount();
            boss.spawnAtLocation(level, stack);
        }
    }

    private static void launchTable(MotherCow boss, ServerLevel level) {
        Vec3 from = boss.position().add(0.0, 2.0, 0.0);
        Vec3 to = Vec3.atBottomCenterOf(landing(boss, level));
        ItemEntity item = new ItemEntity(level, from.x, from.y, from.z, CowTable.create());
        item.setDeltaMovement(Vec3.ZERO);
        item.setNeverPickUp();
        item.setNoGravity(true);
        FLIGHTS.add(new Flight(item, from, to));
        CowTable.protect(item);
        level.addFreshEntity(item);
    }

    private static BlockPos landing(MotherCow boss, ServerLevel level) {
        BlockPos origin = boss.blockPosition();
        for (int attempt = 0; attempt < 240; attempt++) {
            double angle = boss.getRandom().nextDouble() * Math.PI * 2.0;
            double distance = attempt < 160 ? 27.0 + boss.getRandom().nextDouble() * 6.0
                    : 8.0 + boss.getRandom().nextDouble() * 22.0;
            int x = (int) Math.floor(boss.getX() + Math.cos(angle) * distance);
            int z = (int) Math.floor(boss.getZ() + Math.sin(angle) * distance);
            for (int y = origin.getY() + 12; y >= origin.getY() - 24; y--) {
                BlockPos pos = new BlockPos(x, y, z);
                if (!isSafe(level, pos)) continue;
                if (attempt < 80 && !canSee(boss, level, pos)) break;
                return pos;
            }
        }
        return origin;
    }

    private static boolean isSafe(ServerLevel level, BlockPos pos) {
        if (!level.getWorldBorder().isWithinBounds(pos)) return false;
        BlockPos below = pos.below();
        if (!level.getBlockState(below).isFaceSturdy(level, below, Direction.UP)) return false;
        for (BlockPos open : new BlockPos[]{pos, pos.above()}) {
            BlockState state = level.getBlockState(open);
            if (!state.getCollisionShape(level, open).isEmpty() || !state.getFluidState().isEmpty()) return false;
        }
        for (Direction direction : Direction.values()) {
            if (level.getFluidState(pos.relative(direction)).is(FluidTags.LAVA)) return false;
        }
        return true;
    }

    private static boolean canSee(MotherCow boss, ServerLevel level, BlockPos pos) {
        Vec3 from = boss.position().add(0.0, 3.0, 0.0);
        Vec3 to = Vec3.atCenterOf(pos.above());
        return level.clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, boss))
                .getType() == HitResult.Type.MISS;
    }

    static void tick(MinecraftServer server) {
        Iterator<FlyingCow> cows = COWS.iterator();
        while (cows.hasNext()) {
            FlyingCow flying = cows.next();
            if (!flying.cow.isRemoved() && --flying.ticks > 0) continue;
            if (!flying.cow.isRemoved() && flying.cow.level() instanceof ServerLevel level) {
                level.sendParticles(ParticleTypes.POOF, flying.cow.getX(), flying.cow.getY() + 0.7,
                        flying.cow.getZ(), 15, 0.4, 0.4, 0.4, 0.02);
                flying.cow.discard();
            }
            cows.remove();
        }
        Iterator<Flight> flights = FLIGHTS.iterator();
        while (flights.hasNext()) {
            Flight flight = flights.next();
            ItemEntity item = flight.item;
            if (item.isRemoved() || !(item.level() instanceof ServerLevel level)) {
                flights.remove();
                continue;
            }
            flight.ticks++;
            Vec3 here = point(flight, flight.ticks);
            item.setPos(here.x, here.y, here.z);
            item.needsSync = true;
            level.sendParticles(ParticleTypes.END_ROD, here.x, here.y + 0.2, here.z, 2, 0.05, 0.05, 0.05, 0.01);
            if (flight.ticks < FLIGHT_TICKS) {
                item.setDeltaMovement(point(flight, flight.ticks + 1).subtract(here));
                continue;
            }
            item.setDeltaMovement(Vec3.ZERO);
            item.setNoGravity(false);
            item.setPickUpDelay(10);
            flights.remove();
            CowTable.broadcast(server, WildLifeConfig.get().COWBOSS_DROP_MESSAGE.get());
        }
    }

    private static Vec3 point(Flight flight, int ticks) {
        double progress = (double) ticks / FLIGHT_TICKS;
        return flight.from.lerp(flight.to, progress).add(0.0, 40.0 * progress * (1.0 - progress), 0.0);
    }
}
