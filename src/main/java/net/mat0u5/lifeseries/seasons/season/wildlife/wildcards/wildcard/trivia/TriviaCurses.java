package net.mat0u5.lifeseries.seasons.season.wildlife.wildcards.wildcard.trivia;

import net.mat0u5.lifeseries.seasons.season.wildlife.WildLifeConfig;
import net.mat0u5.lifeseries.utils.player.PlayerUtils;
import net.mat0u5.matlib.utils.world.ItemStackUtils;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.item.PrimedTnt;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.equipment.Equippable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

public final class TriviaCurses {
    public static final String CARROT_TAG = "TriviaCarrot";

    private static final Identifier FLIP_ID = Identifier.fromNamespaceAndPath("lifeseries", "trivia_flip");
    private static final double SPACE_Y = 330;

    // Stats copied from the chosen item.
    private static final List<DataComponentType<?>> STATS = List.of(
            DataComponents.ATTRIBUTE_MODIFIERS, DataComponents.TOOL, DataComponents.WEAPON,
            DataComponents.ATTACK_RANGE, DataComponents.KINETIC_WEAPON,
            DataComponents.PIERCING_WEAPON, DataComponents.BLOCKS_ATTACKS);

    private static final Set<UUID> flipped = new HashSet<>();
    private static final Set<UUID> carrot = new HashSet<>();

    private static final int FLIP_DELAY = 100; // 5 seconds
    private static final int TNT_INTERVAL = 200; // 10 seconds
    private static final float DUD_CHANCE = 0.8f;
    private static final int BOAT_COUNT = 100;

    private record DroppedTnt(UUID owner, PrimedTnt tnt, boolean dud) {}
    private record Wall(ServerLevel level, BlockPos pos, BlockState before) {}

    private static final Map<UUID, Integer> flipDelay = new HashMap<>();
    private static final Map<UUID, Integer> tntTimer = new HashMap<>();
    private static final List<DroppedTnt> droppedTnt = new ArrayList<>();
    private static final Set<UUID> walled = new HashSet<>();
    private static final Map<UUID, Wall> walls = new HashMap<>();
    private static final Map<UUID, List<Entity>> boats = new HashMap<>();

    private TriviaCurses() {}

    public static void curseTnt(ServerPlayer player) {
        tntTimer.put(player.getUUID(), TNT_INTERVAL);
    }

    public static void curseWall(ServerPlayer player) {
        walled.add(player.getUUID());
    }

    public static void curseBoats(ServerPlayer player) {
        ServerLevel level = (ServerLevel) player.level();
        List<Entity> spawned = boats.computeIfAbsent(player.getUUID(), id -> new ArrayList<>());
        for (int i = 0; i < BOAT_COUNT; i++) {
            var boat = EntityTypes.OAK_BOAT.create(level, EntitySpawnReason.COMMAND);
            if (boat == null) continue;
            boat.setPos(
                    player.getX() + player.getRandom().nextDouble() * 10 - 5,
                    player.getY() + 20 + player.getRandom().nextDouble() * 40,
                    player.getZ() + player.getRandom().nextDouble() * 10 - 5);
            level.addFreshEntity(boat);
            spawned.add(boat);
        }
    }

    public static void curseFlip(ServerPlayer player) {
        flipped.add(player.getUUID());
        flipDelay.put(player.getUUID(), FLIP_DELAY);

        var color = ChatFormatting.LIGHT_PURPLE;
        player.sendSystemMessage(Component.literal("<").withStyle(color)
                .append(Component.literal("Watcher").withStyle(color, ChatFormatting.OBFUSCATED))
                .append(Component.literal("> Someone wants to see the sun!").withStyle(color)));
    }

    public static void curseCarrot(ServerPlayer player) {
        carrot.add(player.getUUID());
    }

    // Next trivia bot, or the clear command.
    public static void clear(ServerPlayer player) {
        carrot.remove(player.getUUID());
        stopHazards(player.getUUID());
        List<Entity> spawned = boats.remove(player.getUUID());
        if (spawned != null) spawned.forEach(Entity::discard);

        flipDelay.remove(player.getUUID());
        if (flipped.remove(player.getUUID())) {
            removeGravity(player);
            // So they survive the drop back down.
            player.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 1200, 0));
        }
    }

    public static void onDeath(ServerPlayer player) {
        carrot.remove(player.getUUID());
        flipped.remove(player.getUUID());
        flipDelay.remove(player.getUUID());
        removeGravity(player);
        stopHazards(player.getUUID());
    }

    private static void stopHazards(UUID id) {
        tntTimer.remove(id);
        droppedTnt.removeIf(dropped -> {
            if (!dropped.owner().equals(id)) return false;
            dropped.tnt().discard();
            return true;
        });
        walled.remove(id);
        removeWall(id);
    }

    private static void tickDroppedTnt() {
        droppedTnt.removeIf(dropped -> {
            PrimedTnt tnt = dropped.tnt();
            if (tnt.isRemoved()) return true;
            if (!dropped.dud() || tnt.getFuse() > 5) return false;
            // Remove the dud just before it would explode.
            ((ServerLevel) tnt.level()).sendParticles(net.minecraft.core.particles.ParticleTypes.SMOKE,
                    tnt.getX(), tnt.getY() + 0.5, tnt.getZ(), 20, 0.2, 0.2, 0.2, 0.02);
            tnt.discard();
            return true;
        });
    }

    private static void tickTnt(ServerPlayer player) {
        Integer time = tntTimer.get(player.getUUID());
        if (time == null) return;
        if (time > 1) {
            tntTimer.put(player.getUUID(), time - 1);
            return;
        }
        tntTimer.put(player.getUUID(), TNT_INTERVAL);

        ServerLevel level = (ServerLevel) player.level();
        var facing = player.getDirection();
        PrimedTnt tnt = new PrimedTnt(level,
                player.getX() + facing.getStepX() * 2, player.getY() + 3,
                player.getZ() + facing.getStepZ() * 2, null);
        level.addFreshEntity(tnt);
        droppedTnt.add(new DroppedTnt(player.getUUID(), tnt, player.getRandom().nextFloat() < DUD_CHANCE));
    }

    // Keeps one bedrock block at head height, in whichever direction the player faces.
    private static void tickWall(ServerPlayer player) {
        UUID id = player.getUUID();
        if (!walled.contains(id)) return;

        ServerLevel level = (ServerLevel) player.level();
        BlockPos head = player.blockPosition().above();
        BlockPos target = head.relative(player.getDirection());
        // Never place it inside the player.
        if (player.getBoundingBox().intersects(new AABB(target))) {
            target = head.relative(player.getDirection(), 2);
        }

        Wall old = walls.get(id);
        if (old != null && old.level() == level && old.pos().equals(target)) return;
        removeWall(id);

        BlockState before = level.getBlockState(target);
        if (!before.isAir() && !before.is(Blocks.WATER)) return; // already blocked
        level.setBlock(target, Blocks.BEDROCK.defaultBlockState(), Block.UPDATE_CLIENTS);
        walls.put(id, new Wall(level, target.immutable(), before));
    }

    private static void removeWall(UUID id) {
        Wall wall = walls.remove(id);
        if (wall != null && wall.level().getBlockState(wall.pos()).is(Blocks.BEDROCK)) {
            wall.level().setBlock(wall.pos(), wall.before(), Block.UPDATE_CLIENTS);
        }
    }

    public static void tick() {
        tickDroppedTnt();

        // Take down the walls of players who have logged off.
        Set<UUID> online = new HashSet<>();
        PlayerUtils.getAllPlayers().forEach(player -> online.add(player.getUUID()));
        for (UUID id : new ArrayList<>(walls.keySet())) {
            if (!online.contains(id)) removeWall(id);
        }

        for (ServerPlayer player : PlayerUtils.getAllPlayers()) {
            boolean active = player.isAlive() && !player.isSpectator();
            if (active) {
                tickTnt(player);
                tickWall(player);
                flipDelay.computeIfPresent(player.getUUID(), (id, time) -> time > 1 ? time - 1 : null);
            }

            if (active && flipped.contains(player.getUUID()) && !flipDelay.containsKey(player.getUUID())) {
                applyGravity(player);
                if (player.getY() > SPACE_Y && player.tickCount % 20 == 0) {
                    player.hurtServer((ServerLevel) player.level(), player.damageSources().drown(), 2.0f);
                }
            }

            // Also restores marked items for anyone who is no longer cursed.
            boolean cursed = carrot.contains(player.getUUID());
            var inventory = player.getInventory();
            for (int i = 0; i < inventory.getContainerSize(); i++) {
                ItemStack stack = inventory.getItem(i);
                if (stack.isEmpty()) continue;
                boolean marked = ItemStackUtils.hasCustomComponentEntry(stack, CARROT_TAG);
                if (cursed && !marked && !isArmour(stack)) makeCarrot(stack);
                else if (!cursed && marked) restore(stack);
            }
        }
    }

    private static void applyGravity(ServerPlayer player) {
        AttributeInstance gravity = player.getAttribute(Attributes.GRAVITY);
        if (gravity == null) return;

        double strength = WildLifeConfig.get().WILDCARD_TRIVIA_FLIP_GRAVITY.get();
        strength = Math.max(0.04, Math.min(2.0, strength));
        double amount = -strength - 1.0;

        AttributeModifier existing = gravity.getModifier(FLIP_ID);
        if (existing != null && existing.amount() == amount) return;
        gravity.addOrUpdateTransientModifier(new AttributeModifier(
                FLIP_ID, amount, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
    }

    private static void removeGravity(ServerPlayer player) {
        AttributeInstance gravity = player.getAttribute(Attributes.GRAVITY);
        if (gravity != null) gravity.removeModifier(FLIP_ID);
    }

    private static boolean isArmour(ItemStack stack) {
        Equippable equippable = stack.get(DataComponents.EQUIPPABLE);
        return equippable != null && equippable.slot().getType() == EquipmentSlot.Type.HUMANOID_ARMOR;
    }

    // The item set in the config, or carrot on a stick if the ID is wrong.
    private static Item curseItem() {
        Identifier id = Identifier.tryParse(WildLifeConfig.get().WILDCARD_TRIVIA_CURSE_ITEM.get().trim());
        if (id == null || !BuiltInRegistries.ITEM.containsKey(id)) return Items.CARROT_ON_A_STICK;
        return BuiltInRegistries.ITEM.getValue(id);
    }

    private static void makeCarrot(ItemStack stack) {
        Item item = curseItem();
        ItemStack source = new ItemStack(item);
        for (DataComponentType<?> type : STATS) copy(source.getPrototype(), stack, type);

        // The ID is stored on the stack, so the client can read it too.
        String id = BuiltInRegistries.ITEM.getKey(item).toString();
        CustomData.update(DataComponents.CUSTOM_DATA, stack, tag -> tag.putString(CARROT_TAG, id));
    }

    public static Identifier getCurseItemId(ItemStack stack) {
        CustomData data = stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY);
        String id = data.copyTag().getStringOr(CARROT_TAG, "");
        return id.isEmpty() ? null : Identifier.tryParse(id);
    }

    private static void restore(ItemStack stack) {
        for (DataComponentType<?> type : STATS) copy(stack.getPrototype(), stack, type);
        CustomData.update(DataComponents.CUSTOM_DATA, stack, tag -> tag.remove(CARROT_TAG));
    }

    private static <T> void copy(DataComponentMap from, ItemStack to, DataComponentType<T> type) {
        T value = from.get(type);
        if (value == null) to.remove(type);
        else to.set(type, value);
    }
}
