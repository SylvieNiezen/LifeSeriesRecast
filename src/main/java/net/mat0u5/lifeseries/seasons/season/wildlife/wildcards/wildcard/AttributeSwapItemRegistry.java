package net.mat0u5.lifeseries.seasons.season.wildlife.wildcards.wildcard;

import net.mat0u5.lifeseries.LifeSeries;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.equipment.Equippable;

import java.util.ArrayList;
import java.util.List;

public final class AttributeSwapItemRegistry {
    private static final List<ItemEntry> ARMOR_ITEMS = new ArrayList<>();
    private static final List<ItemEntry> EQUIPMENT_ITEMS = new ArrayList<>();
    private static boolean initialized;

    private AttributeSwapItemRegistry() {
    }

    public static void initialize() {
        ARMOR_ITEMS.clear();
        EQUIPMENT_ITEMS.clear();

        for (Item item : BuiltInRegistries.ITEM) {
            ItemStack defaultStack = new ItemStack(item);
            int maxDurability = defaultStack.getMaxDamage();

            Identifier itemId = BuiltInRegistries.ITEM.getKey(item);
            boolean specialProfileOnly = itemId.toString().equals("minecraft:spyglass")
                    || itemId.toString().equals("minecraft:totem_of_undying");
            if (maxDurability <= 0 && !specialProfileOnly) {
                continue;
            }
            if (itemId.toString().equals("minecraft:wolf_armor")) {
                continue;
            }
            Equippable equippable = defaultStack.get(DataComponents.EQUIPPABLE);
            Category category = isArmorSlot(equippable) ? Category.ARMOR : Category.EQUIPMENT;

            ItemEntry entry = new ItemEntry(item, itemId, maxDurability, category);

            if (category == Category.ARMOR) {
                ARMOR_ITEMS.add(entry);
            } else {
                EQUIPMENT_ITEMS.add(entry);
            }
        }

        ensureSpecialItem(Items.TOTEM_OF_UNDYING, Category.EQUIPMENT);

        initialized = true;
        logResults();
    }

    private static void ensureSpecialItem(Item item, Category category) {
        Identifier itemId = BuiltInRegistries.ITEM.getKey(item);
        boolean alreadyRegistered = ARMOR_ITEMS.stream().anyMatch(entry -> entry.id().equals(itemId))
                || EQUIPMENT_ITEMS.stream().anyMatch(entry -> entry.id().equals(itemId));
        if (alreadyRegistered) {
            return;
        }

        ItemEntry entry = new ItemEntry(item, itemId, new ItemStack(item).getMaxDamage(), category);
        if (category == Category.ARMOR) {
            ARMOR_ITEMS.add(entry);
        } else {
            EQUIPMENT_ITEMS.add(entry);
        }
    }

    private static boolean isArmorSlot(Equippable equippable) {
        if (equippable == null) {
            return false;
        }

        EquipmentSlot slot = equippable.slot();
        return slot == EquipmentSlot.HEAD
                || slot == EquipmentSlot.CHEST
                || slot == EquipmentSlot.LEGS
                || slot == EquipmentSlot.FEET
                || slot == EquipmentSlot.BODY;
    }

    private static void logResults() {
        LifeSeries.LOGGER.info("[Attribute Swap] Found {} eligible item profiles: {} armor and {} equipment.",
                ARMOR_ITEMS.size() + EQUIPMENT_ITEMS.size(), ARMOR_ITEMS.size(), EQUIPMENT_ITEMS.size());
    }

    public static List<ItemEntry> getArmorItems() {
        ensureInitialized();
        return List.copyOf(ARMOR_ITEMS);
    }

    public static List<ItemEntry> getEquipmentItems() {
        ensureInitialized();
        return List.copyOf(EQUIPMENT_ITEMS);
    }

    public static List<ItemEntry> getAllItems() {
        ensureInitialized();
        List<ItemEntry> result = new ArrayList<>(ARMOR_ITEMS.size() + EQUIPMENT_ITEMS.size());
        result.addAll(ARMOR_ITEMS);
        result.addAll(EQUIPMENT_ITEMS);
        return List.copyOf(result);
    }

    public static boolean isInitialized() {
        return initialized;
    }

    private static void ensureInitialized() {
        if (!initialized) {
            initialize();
        }
    }

    public enum Category {
        ARMOR,
        EQUIPMENT
    }

    public static final class ItemEntry {
        private final Item item;
        private final Identifier id;
        private final int maxDurability;
        private final Category category;

        private ItemEntry(Item item, Identifier id, int maxDurability, Category category) {
            this.item = item;
            this.id = id;
            this.maxDurability = maxDurability;
            this.category = category;
        }

        public Item item() {
            return item;
        }

        public Identifier id() {
            return id;
        }

        public int maxDurability() {
            return maxDurability;
        }

        public Category category() {
            return category;
        }
    }
}
