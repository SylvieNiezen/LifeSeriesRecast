package net.mat0u5.lifeseries.entity.mothercow;

import net.mat0u5.lifeseries.LifeSeries;
import net.mat0u5.lifeseries.config.modifiable.ModifiableTextManager;
import net.mat0u5.lifeseries.seasons.season.wildlife.WildLifeConfig;
import net.mat0u5.matlib.utils.world.ItemStackUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.WeakHashMap;

public final class CowTable {
    public static final String MARK = "CowTable";
    private static final Map<ItemEntity, Vec3> SAFE = new WeakHashMap<>();
    private static final Map<UUID, Integer> HELD = new HashMap<>();
    private static Set<UUID> holders = new HashSet<>();
    private static MinecraftServer running;

    private CowTable() {
    }

    public static ItemStack create() {
        ItemStack stack = new ItemStack(Items.ENCHANTING_TABLE);
        stack.set(DataComponents.CUSTOM_NAME, Component.literal("\u00a7dMother Cow's Enchanting Table"));
        stack.set(DataComponents.MAX_STACK_SIZE, 1);
        stack.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true);
        ItemStackUtils.setCustomComponentBoolean(stack, MARK, true);
        ItemStackUtils.setCustomComponentBoolean(stack, "IgnoreBlacklist", true);
        return stack;
    }

    public static boolean is(ItemStack stack) {
        return !stack.isEmpty() && stack.is(Items.ENCHANTING_TABLE)
                && ItemStackUtils.hasCustomComponentEntry(stack, MARK);
    }

    public static void broadcast(MinecraftServer server, String text) {
        server.getPlayerList().broadcastSystemMessage(
                Component.literal(ModifiableTextManager.toMinecraftColorFormatting(text)), false);
    }

    public static void protect(ItemEntity item) {
        item.setPermanentlyInvulnerable(true);
        item.setUnlimitedLifetime();
        item.setGlowingTag(true);
        if (item.isNoGravity() && !CowFinale.isFlying(item)) {
            item.setNoGravity(false);
            item.setPickUpDelay(10);
        }
        if (item.onGround()) SAFE.put(item, item.position());
        if (item.getY() >= item.level().getMinY() - 10) return;
        Vec3 safe = SAFE.get(item);
        if (safe == null) {
            Player near = item.level().getNearestPlayer(item, -1.0);
            if (near == null) return;
            safe = near.position();
        }
        item.setPos(safe.x, safe.y + 0.5, safe.z);
        item.setDeltaMovement(Vec3.ZERO);
        item.needsSync = true;
    }

    public static boolean blocksClick(AbstractContainerMenu menu, int slotIndex, int button, ContainerInput input,
                                      Player player) {
        if (menu == player.inventoryMenu) return false;
        Slot slot = slotIndex >= 0 && slotIndex < menu.slots.size() ? menu.slots.get(slotIndex) : null;
        if (slot == null) return false;
        boolean foreign = slot.container != player.getInventory();
        if (foreign && is(menu.getCarried())) return true;
        if (!foreign && input == ContainerInput.QUICK_MOVE) return is(slot.getItem());
        return foreign && input == ContainerInput.SWAP && button >= 0
                && button < player.getInventory().getContainerSize() && is(player.getInventory().getItem(button));
    }

    public static void dropFrom(ServerPlayer player) {
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            ItemStack stack = player.getInventory().getItem(i);
            if (!is(stack)) continue;
            player.getInventory().setItem(i, ItemStack.EMPTY);
            spawn((ServerLevel) player.level(), player.position().add(0.0, 0.5, 0.0), stack);
        }
        if (is(player.containerMenu.getCarried())) {
            spawn((ServerLevel) player.level(), player.position().add(0.0, 0.5, 0.0),
                    player.containerMenu.getCarried());
            player.containerMenu.setCarried(ItemStack.EMPTY);
        }
        dropFromMenu(player, player.containerMenu);
        if (player.containerMenu != player.inventoryMenu) dropFromMenu(player, player.inventoryMenu);
    }

    private static void dropFromMenu(ServerPlayer player, AbstractContainerMenu menu) {
        for (Slot slot : menu.slots) {
            ItemStack stack = slot.getItem();
            if (!is(stack)) continue;
            slot.set(ItemStack.EMPTY);
            spawn((ServerLevel) player.level(), player.position().add(0.0, 0.5, 0.0), stack);
        }
    }

    private static void spawn(ServerLevel level, Vec3 pos, ItemStack stack) {
        ItemEntity item = new ItemEntity(level, pos.x, pos.y, pos.z, stack.copy());
        item.setPickUpDelay(40);
        protect(item);
        level.addFreshEntity(item);
    }

    public static boolean isPlaced(ServerLevel level, BlockPos pos) {
        if (!level.getBlockState(pos).is(Blocks.ENCHANTING_TABLE)) return false;
        BlockEntity entity = level.getBlockEntity(pos);
        if (entity == null) return false;
        ItemStack probe = new ItemStack(Items.ENCHANTING_TABLE);
        probe.applyComponents(entity.components());
        return is(probe);
    }

    public static boolean inSession() {
        return LifeSeries.currentSession != null && LifeSeries.currentSession.statusStarted();
    }

    public static void locked(ServerPlayer player) {
        player.sendOverlayMessage(Component.literal(ModifiableTextManager.toMinecraftColorFormatting(
                WildLifeConfig.get().COWBOSS_LOCKED_MESSAGE.get())));
    }

    public static boolean mine(ServerLevel level, BlockPos pos) {
        if (!isPlaced(level, pos)) return false;
        level.removeBlock(pos, false);
        spawn(level, Vec3.atCenterOf(pos), create());
        return true;
    }

    public static void tick(MinecraftServer server) {
        if (running != server) {
            running = server;
            SAFE.clear();
            holders = new HashSet<>();
            HELD.clear();
            CowFinale.reset();
        }
        CowFinale.tick(server);
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            returnFromStorage(player);
        }
        if (server.getTickCount() % 20 == 0) trackHoarding(server);
        if (server.getTickCount() % 5 != 0) return;
        announceHolders(server);
    }

    private static void returnFromStorage(ServerPlayer player) {
        AbstractContainerMenu menu = player.containerMenu;
        if (menu == player.inventoryMenu) return;
        for (Slot slot : menu.slots) {
            if (slot.container == player.getInventory() || !is(slot.getItem())) continue;
            ItemStack stack = slot.getItem().copy();
            slot.set(ItemStack.EMPTY);
            give(player, stack);
        }
    }

    private static void give(ServerPlayer player, ItemStack stack) {
        if (!player.getInventory().add(stack)) {
            spawn((ServerLevel) player.level(), player.position().add(0.0, 0.5, 0.0), stack);
        }
    }

    private static void announceHolders(MinecraftServer server) {
        Set<UUID> current = new HashSet<>();
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            if (!carries(player)) continue;
            current.add(player.getUUID());
            if (!holders.contains(player.getUUID())) {
                broadcast(server, WildLifeConfig.get().COWBOSS_PICKUP_MESSAGE.get()
                        .replace("{player}", player.getName().getString()));
                player.sendSystemMessage(Component.literal(ModifiableTextManager.toMinecraftColorFormatting(
                        WildLifeConfig.get().COWBOSS_HOLDER_WARNING.get())));
            }
        }
        holders = current;
    }

    private static void trackHoarding(MinecraftServer server) {
        if (LifeSeries.currentSession == null || LifeSeries.currentSession.statusNotStarted()
                || LifeSeries.currentSession.statusFinished()) {
            HELD.clear();
            return;
        }
        int limit = Math.clamp(WildLifeConfig.get().COWBOSS_HOARD_MINUTES.get(), 0, 1440) * 60;
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            if (!player.isAlive() || !carries(player)) continue;
            int seconds = HELD.getOrDefault(player.getUUID(), 0);
            if (inSession()) HELD.put(player.getUUID(), ++seconds);
            if (seconds >= limit) {
                player.addEffect(new MobEffectInstance(MobEffects.GLOWING, 40, 0, false, false, true));
            }
        }
    }

    private static boolean carries(ServerPlayer player) {
        if (is(player.containerMenu.getCarried())) return true;
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            if (is(player.getInventory().getItem(i))) return true;
        }
        for (Slot slot : player.inventoryMenu.slots) {
            if (is(slot.getItem())) return true;
        }
        return false;
    }
}
