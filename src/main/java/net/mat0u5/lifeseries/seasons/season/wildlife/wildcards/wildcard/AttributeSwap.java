package net.mat0u5.lifeseries.seasons.season.wildlife.wildcards.wildcard;

import net.minecraft.ChatFormatting;
import net.mat0u5.lifeseries.network.packets.simple.SimplePackets;
import net.mat0u5.lifeseries.seasons.season.wildlife.WildLifeConfig;
import net.mat0u5.lifeseries.utils.other.TaskScheduler;
import net.mat0u5.lifeseries.seasons.season.wildlife.wildcards.Wildcard;
import net.mat0u5.lifeseries.seasons.season.wildlife.wildcards.WildcardManager;
import net.mat0u5.lifeseries.seasons.season.wildlife.wildcards.Wildcards;
import net.mat0u5.lifeseries.utils.player.PlayerUtils;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Prediction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.equipment.Equippable;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static net.mat0u5.lifeseries.LifeSeries.blacklist;

public class AttributeSwap extends Wildcard {
    private static final int MESSAGE_DELAY_TICKS = 20 * 4;

    private static final int MAX_SWAPS = 3;

    private record Line(String speaker, String text) {
    }

    // Speaker names are shown scrambled: 6 characters for the researcher, 5 for the boss.
    private static Line researcher(String text) {
        return new Line("XXXXXX", text);
    }

    private static Line boss(String text) {
        return new Line("XXXXX", text);
    }

    // One conversation per reveal.
    private static final List<List<Line>> REVEAL_MESSAGES = List.of(
            List.of(
                    researcher("Our research team has finished, sir. It appears that she's messed with the magical properties of the players equipment."),
                    boss("Can you catalogue all the changes?"),
                    researcher("Already done, here you go sir.")
            ),
            List.of(
                    researcher("So.. apologies for the time it took, but here's the new list. Our researchers expect one more swap to happen."),
                    boss("If they have time to spare, see if they can figure out a way to get rid of that archer.")
            ),
            List.of(
                    researcher("Last one, here you go sir."),
                    boss("For the next one I want the research team ready, before the change happens, yes?"),
                    researcher("Understood, sir.")
            )
    );

    private int elapsedTicks;
    private boolean attributesRevealed;
    private int revealCount;
    private int swapCount;

    @Override
    public Wildcards getType() {
        return Wildcards.ATTRIBUTE_SWAP;
    }

    @Override
    public void activate() {
        removeEquipmentModifiers();
        super.activate();
        if (!isActive()) {
            addEquipmentModifiers();
            return;
        }

        if (!AttributeSwapItemRegistry.isInitialized()) {
            AttributeSwapItemRegistry.initialize();
        }
        if (!AttributeSwapProfileRegistry.isInitialized()) {
            AttributeSwapProfileRegistry.initialize();
        }

        elapsedTicks = 0;
        attributesRevealed = false;
        revealCount = 0;
        swapCount = 1;
        AttributeSwapShuffleManager.shuffleAll();
        addEquipmentModifiers();
        removeInvalidEquippedArmor();
        reloadItemBlacklist();
        syncClientData();

    }

    @Override
    public void deactivate() {
        removeEquipmentModifiers();
        super.deactivate();
        addEquipmentModifiers();
        removeInvalidEquippedArmor();
        reloadItemBlacklist();
        syncClientData();
    }

    @Override
    public void tick() {
        if (!isEnabled()) return;
        elapsedTicks++;

        int swapTicks = 20 * 60 * Math.max(1, WildLifeConfig.get().WILDCARD_ATTRIBUTESWAP_SWAP_MINUTES.get());
        int revealTicks = Math.min(swapTicks - 20, 20 * Math.max(0, WildLifeConfig.get().WILDCARD_ATTRIBUTESWAP_REVEAL_DELAY.get()));

        if (!attributesRevealed && elapsedTicks >= revealTicks) {
            attributesRevealed = true;
            syncClientData();
            broadcastRevealMessages();
        }

        if (swapCount < MAX_SWAPS && elapsedTicks >= swapTicks) {
            swapCount++;
            elapsedTicks = 0;
            attributesRevealed = false;
            removeEquipmentModifiers();
            AttributeSwapShuffleManager.shuffleAll();
            addEquipmentModifiers();
            removeInvalidEquippedArmor();
            syncClientData();
            PlayerUtils.broadcastMessage(Component.literal("Attribute Swap assignments have reshuffled."));
        }
    }

    private void broadcastRevealMessages() {
        List<Line> lines = REVEAL_MESSAGES.get(Math.min(revealCount, REVEAL_MESSAGES.size() - 1));
        revealCount++;
        for (int i = 0; i < lines.size(); i++) {
            Line line = lines.get(i);
            Component message = Component.literal("<")
                    .append(Component.literal(line.speaker()).withStyle(ChatFormatting.OBFUSCATED))
                    .append(Component.literal("> " + line.text()));
            TaskScheduler.scheduleTask(i * MESSAGE_DELAY_TICKS + 1, () -> {
                if (isEnabled()) PlayerUtils.broadcastMessage(message);
            });
        }
    }

    public static boolean isEnabled() {
        Wildcard wildcard = WildcardManager.activeWildcards.get(Wildcards.ATTRIBUTE_SWAP);
        return wildcard instanceof AttributeSwap attributeSwap
                && attributeSwap.isActive()
                && AttributeSwapShuffleManager.isInitialized();
    }

    public static boolean areAttributesRevealed() {
        Wildcard wildcard = WildcardManager.activeWildcards.get(Wildcards.ATTRIBUTE_SWAP);
        return wildcard instanceof AttributeSwap attributeSwap && attributeSwap.isActive() && attributeSwap.attributesRevealed;
    }

    public static boolean shouldTemporarilyUnban(Item item) {
        if (!isEnabled() || item == null) return false;
        Identifier id = BuiltInRegistries.ITEM.getKey(item);
        if (item.builtInRegistryHolder().is(ItemTags.SPEARS)) {
            return true;
        }
        if (id.toString().equals("minecraft:elytra")) {
            return true;
        }
        AttributeSwapProfileRegistry.ItemProfile profile = AttributeSwapProfileRegistry.getProfile(id);
        return profile != null
                && profile.category() == AttributeSwapItemRegistry.Category.ARMOR
                && profile.equippable() != null
                && profile.equippable().slot() == EquipmentSlot.HEAD;
    }

    public static void syncClientData() {
        List<ServerPlayer> players = PlayerUtils.getAllPlayers();
        if (!isEnabled()) {
            SimplePackets.ATTRIBUTE_SWAP_DATA.sendToClient(List.of("false", "false"), players);
            return;
        }
        List<String> packet = buildClientData();
        SimplePackets.ATTRIBUTE_SWAP_DATA.sendToClient(packet, players);
    }

    public static void syncClientData(ServerPlayer player) {
        if (player == null) return;
        List<String> packet = isEnabled() ? buildClientData() : List.of("false", "false");
        SimplePackets.ATTRIBUTE_SWAP_DATA.sendToClient(packet, player);
    }

    private static List<String> buildClientData() {
        List<String> packet = new ArrayList<>();
        packet.add("true");
        packet.add(Boolean.toString(areAttributesRevealed()));
        for (Map.Entry<Identifier, AttributeSwapProfileRegistry.ItemProfile> entry : AttributeSwapShuffleManager.getAllAssignments().entrySet()) {
            packet.add(entry.getKey() + "|" + entry.getValue().id());
        }
        return packet;
    }

    private static void reloadItemBlacklist() {
        if (blacklist != null) {
            blacklist.reloadBlacklist();
        }
    }

    private static void removeInvalidEquippedArmor() {
        for (ServerPlayer player : PlayerUtils.getAllPlayers()) {
            removeInvalidEquippedArmor(player);
        }
    }

    public static void removeInvalidEquippedArmor(ServerPlayer player) {
        for (EquipmentSlot slot : List.of(EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET)) {
            ItemStack equipped = player.getItemBySlot(slot);
            if (equipped.isEmpty()) continue;

            Identifier itemId = BuiltInRegistries.ITEM.getKey(equipped.getItem());
            if (AttributeSwapProfileRegistry.getProfile(itemId) == null) continue;
            Equippable equippable = equipped.get(DataComponents.EQUIPPABLE);
            if (equippable != null && equippable.slot() == slot) continue;

            ItemStack removed = equipped.copy();
            player.setItemSlot(slot, ItemStack.EMPTY);
            if (!player.getInventory().add(removed)) {
                player.drop(removed, false, Prediction.PREDICTED);
            }
        }
    }

    // Vanilla only refreshes equipment stats when a stack changes, so do it by hand around each swap.
    private static void removeEquipmentModifiers() {
        for (ServerPlayer player : PlayerUtils.getAllPlayers()) {
            for (EquipmentSlot slot : EquipmentSlot.VALUES) {
                player.getItemBySlot(slot).forEachModifier(slot, (attribute, modifier) -> {
                    AttributeInstance instance = player.getAttribute(attribute);
                    if (instance != null) instance.removeModifier(modifier.id());
                });
            }
        }
    }

    private static void addEquipmentModifiers() {
        for (ServerPlayer player : PlayerUtils.getAllPlayers()) {
            for (EquipmentSlot slot : EquipmentSlot.VALUES) {
                ItemStack stack = player.getItemBySlot(slot);
                if (stack.isBroken()) continue;
                stack.forEachModifier(slot, (attribute, modifier) -> {
                    AttributeInstance instance = player.getAttribute(attribute);
                    if (instance != null) instance.addOrUpdateTransientModifier(modifier);
                });
            }
        }
    }
}
