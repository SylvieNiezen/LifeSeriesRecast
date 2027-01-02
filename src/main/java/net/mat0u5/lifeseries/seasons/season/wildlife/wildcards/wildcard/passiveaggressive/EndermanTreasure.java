package net.mat0u5.lifeseries.seasons.season.wildlife.wildcards.wildcard.passiveaggressive;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.PrimedTnt;
import net.minecraft.world.entity.monster.Enderman;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;

public final class EndermanTreasure {
    private static final String USED = "lifeseries_chest_used";
    public static final String CARRIER = "lifeseries_chest_carrier";
    private static final int PLACE_TICKS = 20;
    private static final int DEATH_TICKS = 70;
    private static final float BAD_CHANCE = 0.3F;

    private static final class Act {
        private final ServerPlayer player;
        private int ticks;

        private Act(ServerPlayer player) {
            this.player = player;
        }
    }

    private record Spot(ServerLevel level, BlockPos pos) {
    }

    private static final Map<Enderman, Act> ACTS = new WeakHashMap<>();
    private static final Map<Spot, Boolean> TRAPS = new HashMap<>();
    private static final Set<Enderman> CARRIERS = Collections.newSetFromMap(new WeakHashMap<>());

    private EndermanTreasure() {
    }

    static void tick(Enderman enderman) {
        ServerLevel level = (ServerLevel) enderman.level();
        Act act = ACTS.get(enderman);
        if (act == null) {
            if (enderman.entityTags().contains(USED)) {
                enderman.kill(level);
            } else if (enderman.tickCount % 5 == 0) {
                carry(enderman);
                watchForStare(level, enderman);
            }
            return;
        }
        act.ticks++;
        enderman.getNavigation().stop();
        if (act.ticks < PLACE_TICKS) {
            enderman.getLookControl().setLookAt(act.player, 60.0F, 60.0F);
            level.sendParticles(ParticleTypes.PORTAL, enderman.getX(), enderman.getY() + 1.5, enderman.getZ(),
                    6, 0.4, 0.8, 0.4, 0.1);
        } else if (act.ticks == PLACE_TICKS) {
            placeChest(level, enderman, act.player);
        } else if (act.ticks == PLACE_TICKS + 10) {
            flee(enderman, act.player);
        } else if (act.ticks >= DEATH_TICKS) {
            ACTS.remove(enderman);
            enderman.kill(level);
        }
    }

    private static void carry(Enderman enderman) {
        CARRIERS.add(enderman);
        if (enderman.getCarriedBlock() != null) return;
        enderman.addTag(CARRIER);
        enderman.setCarriedBlock(Blocks.CHEST.defaultBlockState());
    }

    public static boolean holdsChest(Enderman enderman) {
        BlockState held = enderman.getCarriedBlock();
        return held != null && held.is(Blocks.CHEST) && enderman.entityTags().contains(CARRIER);
    }

    public static void drop(Enderman enderman) {
        if (holdsChest(enderman)) enderman.setCarriedBlock(null);
        enderman.removeTag(CARRIER);
    }

    private static void watchForStare(ServerLevel level, Enderman enderman) {
        for (ServerPlayer player : level.players()) {
            if (enderman.distanceToSqr(player) < 32.0 * 32.0 && AggressionController.canHunt(player)
                    && LivingEntity.PLAYER_NOT_WEARING_DISGUISE_ITEM.test(player)
                    && enderman.isLookingAtMe(player, 0.025, true, false, enderman.getEyeY())) {
                enderman.addTag(USED);
                ACTS.put(enderman, new Act(player));
                enderman.playSound(SoundEvents.ENDERMAN_STARE, 1.0F, 1.0F);
                return;
            }
        }
    }

    private static void flee(Enderman enderman, ServerPlayer player) {
        Vec3 away = enderman.position().subtract(player.position());
        Vec3 flat = new Vec3(away.x, 0.0, away.z).normalize();
        for (int attempt = 0; attempt < 16; attempt++) {
            Vec3 direction = flat.yRot((enderman.getRandom().nextFloat() - 0.5F) * attempt * 0.3F);
            Vec3 goal = enderman.position().add(direction.scale(12.0 + enderman.getRandom().nextInt(12)));
            if (enderman.teleport(goal.x, goal.y + 2.0, goal.z)) return;
        }
    }

    private static void placeChest(ServerLevel level, Enderman enderman, ServerPlayer player) {
        BlockPos pos = findSpot(level, enderman.blockPosition(), player);
        drop(enderman);
        if (pos == null) return;
        double x = player.getX() - (pos.getX() + 0.5);
        double z = player.getZ() - (pos.getZ() + 0.5);
        Direction facing = Math.abs(x) > Math.abs(z)
                ? (x > 0 ? Direction.EAST : Direction.WEST)
                : (z > 0 ? Direction.SOUTH : Direction.NORTH);
        level.setBlock(pos, Blocks.CHEST.defaultBlockState().setValue(ChestBlock.FACING, facing), 3);
        level.sendParticles(ParticleTypes.PORTAL, pos.getX() + 0.5, pos.getY() + 0.8, pos.getZ() + 0.5,
                40, 0.3, 0.3, 0.3, 0.3);
        level.playSound(null, pos, SoundEvents.ENDERMAN_TELEPORT, SoundSource.BLOCKS, 1.0F, 0.8F);
        if (enderman.getRandom().nextFloat() < BAD_CHANCE) {
            TRAPS.put(new Spot(level, pos), enderman.getRandom().nextBoolean());
        } else if (level.getBlockEntity(pos) instanceof ChestBlockEntity chest) {
            fill(chest, enderman);
        }
    }

    private static BlockPos findSpot(ServerLevel level, BlockPos origin, ServerPlayer player) {
        for (int radius = 1; radius <= 3; radius++) {
            for (int height : new int[]{0, -1, 1, -2}) {
                for (int x = -radius; x <= radius; x++) {
                    for (int z = -radius; z <= radius; z++) {
                        BlockPos pos = origin.offset(x, height, z);
                        if (fitsChest(level, pos) && !new AABB(pos).intersects(player.getBoundingBox())) return pos;
                    }
                }
            }
        }
        return null;
    }

    private static boolean fitsChest(ServerLevel level, BlockPos pos) {
        BlockState block = level.getBlockState(pos);
        if (!block.canBeReplaced() || !block.getFluidState().isEmpty()) return false;
        if (!level.getBlockState(pos.below()).isFaceSturdy(level, pos.below(), Direction.UP)) return false;
        if (level.getBlockState(pos.above()).isRedstoneConductor(level, pos.above())) return false;
        for (Direction direction : Direction.Plane.HORIZONTAL) {
            if (level.getBlockState(pos.relative(direction)).is(Blocks.CHEST)) return false;
        }
        return true;
    }

    private static void fill(ChestBlockEntity chest, Enderman enderman) {
        List<Integer> slots = new ArrayList<>();
        for (int slot = 0; slot < chest.getContainerSize(); slot++) {
            slots.add(slot);
        }
        Collections.shuffle(slots);
        Item[] items = {Items.GOLDEN_APPLE, Items.IRON_INGOT, Items.DIAMOND, Items.GOLD_INGOT, Items.ENDER_PEARL};
        int[][] amounts = {{3, 5}, {15, 20}, {2, 4}, {25, 35}, {3, 5}};
        List<Integer> prizes = new ArrayList<>(List.of(0, 1, 2, 3, 4));
        Collections.shuffle(prizes);
        int picked = 2 + enderman.getRandom().nextInt(2);
        int share = (14 + enderman.getRandom().nextInt(7)) / picked;
        int slot = 0;
        for (int prize : prizes.subList(0, picked)) {
            int[] range = amounts[prize];
            int count = range[0] + enderman.getRandom().nextInt(range[1] - range[0] + 1);
            int[] stacks = new int[Math.min(share, count)];
            Arrays.fill(stacks, 1);
            for (int extra = stacks.length; extra < count; extra++) {
                stacks[enderman.getRandom().nextInt(stacks.length)]++;
            }
            for (int stack : stacks) {
                chest.setItem(slots.get(slot++), new ItemStack(items[prize], stack));
            }
        }
    }

    public static boolean spring(ServerLevel level, BlockPos pos) {
        Boolean explosive = TRAPS.remove(new Spot(level, pos.immutable()));
        if (explosive == null) return false;
        if (level.getBlockState(pos).is(Blocks.CHEST)) level.removeBlock(pos, false);
        if (explosive) {
            PrimedTnt tnt = new PrimedTnt(level, pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, null);
            tnt.setFuse(50);
            level.addFreshEntity(tnt);
            level.playSound(null, pos, SoundEvents.TNT_PRIMED, SoundSource.BLOCKS, 1.0F, 1.0F);
        } else {
            EntityType<?>[] types = {EntityTypes.WOLF, EntityTypes.BEE, EntityTypes.CHICKEN, EntityTypes.OCELOT};
            EntityType<?> type = types[level.getRandom().nextInt(types.length)];
            for (int i = 0; i < 4; i++) {
                type.spawn(level, pos, EntitySpawnReason.TRIGGERED);
            }
            level.sendParticles(ParticleTypes.LARGE_SMOKE, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5,
                    30, 0.5, 0.5, 0.5, 0.02);
            level.playSound(null, pos, SoundEvents.ENDERMAN_SCREAM, SoundSource.BLOCKS, 1.0F, 1.0F);
        }
        return true;
    }

    static void tickTraps() {
        for (Spot spot : new ArrayList<>(TRAPS.keySet())) {
            if (spot.level.isLoaded(spot.pos) && !spot.level.getBlockState(spot.pos).is(Blocks.CHEST)) {
                spring(spot.level, spot.pos);
            }
        }
    }

    static void reset() {
        CARRIERS.forEach(EndermanTreasure::drop);
        CARRIERS.clear();
        ACTS.clear();
        TRAPS.clear();
    }
}
