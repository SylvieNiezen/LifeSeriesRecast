package net.mat0u5.lifeseries.mixin;

import dev.kikugie.fletching_table.annotation.MixinEnvironment;
import net.mat0u5.lifeseries.LifeSeries;
import net.mat0u5.lifeseries.seasons.season.Season;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import static net.mat0u5.lifeseries.LifeSeries.currentSession;

//? if >= 1.20.5 {
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.component.PatchedDataComponentMap;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.HashSet;
import java.util.Objects;
import java.util.Set;
//?}
//? if >= 26.4 {
import net.mat0u5.lifeseries.seasons.season.wildlife.wildcards.wildcard.AttributeSwapClientData;
import net.mat0u5.lifeseries.seasons.season.wildlife.wildcards.wildcard.AttributeSwapProfileRegistry;
import net.mat0u5.lifeseries.seasons.season.wildlife.wildcards.wildcard.AttributeSwapBehaviorHandler;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.TooltipFlag;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
//?}
//? if <= 1.20.3 {
/*import net.minecraft.world.entity.LivingEntity;
import java.util.function.Consumer;
*///?} else if <= 1.20.5 {
/*import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
*///?} else if <= 1.21 {
/*import org.jetbrains.annotations.Nullable;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import java.util.function.Consumer;
*///?} else {
import org.jetbrains.annotations.Nullable;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import java.util.function.Consumer;
//?}

@Mixin(value = ItemStack.class, priority = 1)
@MixinEnvironment(type = MixinEnvironment.Env.MAIN)
public class ItemStackMixin {
    //? if >= 26.4 {
    //?}
    //isSameItemSameTags in 1.20, but i think it'll work fine without it?
    //? if >= 1.20.5 {
    @Inject(method = "isSameItemSameComponents", at = @At("HEAD"), cancellable = true)
    private static void areItemsAndComponentsEqual(ItemStack stack, ItemStack otherStack, CallbackInfoReturnable<Boolean> cir) {
        if (!stack.is(otherStack.getItem()) || LifeSeries.modDisabled()) return;

        if (stack.isEmpty() && otherStack.isEmpty()) {
            cir.setReturnValue(true);
            return;
        }
        if (stack.equals(otherStack)) {
            cir.setReturnValue(true);
            return;
        }
        PatchedDataComponentMap comp1 = new PatchedDataComponentMap(stack.getComponents());
        PatchedDataComponentMap comp2 = new PatchedDataComponentMap(otherStack.getComponents());

        comp1.set(DataComponents.FOOD, stack.getPrototype().get(DataComponents.FOOD));
        comp2.set(DataComponents.FOOD, stack.getPrototype().get(DataComponents.FOOD));
        //? if >= 1.21.2 {
        comp1.set(DataComponents.CONSUMABLE, stack.getPrototype().get(DataComponents.CONSUMABLE));
        comp2.set(DataComponents.CONSUMABLE, stack.getPrototype().get(DataComponents.CONSUMABLE));
         //?}
        if (Objects.equals(comp1, comp2)) {
            cir.setReturnValue(true);
            return;
        }

        boolean componentsEqual = true;

        Set<DataComponentType<?>> allTypes = new HashSet<>();
        allTypes.addAll(comp1.keySet());
        allTypes.addAll(comp2.keySet());

        for (DataComponentType<?> type : allTypes) {
            if (type.equals(DataComponents.FOOD)) continue;
            //? if >= 1.21.2
            if (type.equals(DataComponents.CONSUMABLE)) continue;

            Object value1 = comp1.get(type);
            Object value2 = comp2.get(type);

            if (!Objects.equals(value1, value2)) {
                componentsEqual = false;
                break;
            }
        }

        cir.setReturnValue(componentsEqual);
    }
    //?}

    //? if <= 1.20.3 {
    /*@Inject(method = "hurtAndBreak", at = @At("HEAD"), cancellable = true)
    private <T extends LivingEntity> void cancelItemDamage(int i, LivingEntity livingEntity, Consumer<T> consumer, CallbackInfo ci) {
    *///?} else if <= 1.20.5 {
    /*@Inject(method = "hurtAndBreak(ILnet/minecraft/util/RandomSource;Lnet/minecraft/server/level/ServerPlayer;Ljava/lang/Runnable;)V", at = @At("HEAD"), cancellable = true)
    private void cancelItemDamage(int i, RandomSource randomSource, ServerPlayer serverPlayer, Runnable runnable, CallbackInfo ci) {
    *///?} else if <= 1.21 {
    /*@Inject(method = "hurtAndBreak(ILnet/minecraft/server/level/ServerLevel;Lnet/minecraft/server/level/ServerPlayer;Ljava/util/function/Consumer;)V", at = @At("HEAD"), cancellable = true)
    private void cancelItemDamage(int i, ServerLevel serverLevel, @Nullable ServerPlayer serverPlayer, Consumer<Item> consumer, CallbackInfo ci) {
    *///?} else {
    @Inject(method = "applyDamage", at = @At("HEAD"), cancellable = true)
    private void cancelItemDamage(int newDamage, @Nullable ServerPlayer player, Consumer<Item> onBreak, CallbackInfo ci) {
    //?}
        if (LifeSeries.isClientOrDisabled() || !Season.ONLY_LOSE_DURABILITY_IN_SESSION.get()) return;
        if (!currentSession.statusStarted()) {
            ci.cancel();
        }
    }

    //? if >= 26.4 {
    // Run the assigned item's code wherever ItemStack would run its own item's code.
    @Redirect(
            method = {"useOn", "use", "hurtEnemy", "postHurtEnemy", "mineBlock", "getDestroySpeed",
                    "isCorrectToolForDrops", "interactLivingEntity", "getUseDuration", "getUseAnimation",
                    "releaseUsing", "onUseTick", "getDamageSource"},
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/ItemStack;getItem()Lnet/minecraft/world/item/Item;")
    )
    private Item attributeSwapBehaviorItem(ItemStack stack) {
        return AttributeSwapBehaviorHandler.getBehaviorItem(stack);
    }

    @Inject(method = "useOnRelease", at = @At("HEAD"), cancellable = true)
    private void attributeSwapUseOnRelease(CallbackInfoReturnable<Boolean> cir) {
        ItemStack stack = (ItemStack) (Object) this;
        Item behavior = AttributeSwapBehaviorHandler.getBehaviorItem(stack);
        if (behavior != stack.getItem()) {
            cir.setReturnValue(behavior instanceof CrossbowItem);
        }
    }

    @Inject(method = "getTooltipLines", at = @At("RETURN"), cancellable = true)
    private void addAttributeSwapTooltip(Item.TooltipContext context, Player player, TooltipFlag tooltipFlag,
                                         CallbackInfoReturnable<List<Component>> cir) {
        ItemStack stack = (ItemStack) (Object) this;
        if (stack.isEmpty() || !AttributeSwapClientData.isVisible()) {
            return;
        }

        Identifier targetId = BuiltInRegistries.ITEM.getKey(stack.getItem());
        Identifier profileId = AttributeSwapClientData.getAssignedProfileId(targetId);
        if (profileId == null) {
            return;
        }

        AttributeSwapProfileRegistry.ItemProfile profile = AttributeSwapProfileRegistry.getProfile(profileId);
        if (profile == null) return;

        List<Component> lines = new ArrayList<>(cir.getReturnValue());
        lines.add(Component.empty());
        lines.add(Component.literal("Attribute Swap"));
        lines.add(Component.literal("Original item: " + targetId));
        lines.add(Component.literal("Assigned profile: " + profileId));

        String toolType = getAttributeSwapToolType(profileId);
        if (!toolType.isEmpty()) {
            lines.add(Component.literal("Tool behavior: " + toolType));
        } else if (profile.tool() != null) {
            lines.add(Component.literal("Tool behavior: mining tool"));
        }

        if (profile.tool() != null) {
            lines.add(Component.literal("Default mining speed: " + profile.tool().defaultMiningSpeed()));
            lines.add(Component.literal("Mining rules: " + profile.tool().rules().size()));
            lines.add(Component.literal("Durability per block: " + profile.tool().damagePerBlock()));
        }

        lines.add(Component.literal(profile.maxDurability() > 0
                ? "Maximum durability: " + profile.maxDurability()
                : "Maximum durability: none"));
        if (profile.equippable() != null) {
            lines.add(Component.literal("Equipment slot: " + profile.equippable().slot()));
        }

        if (profile.armorModifiers() != null && !profile.armorModifiers().modifiers().isEmpty()) {
            lines.add(Component.literal("Attribute modifiers:"));
            for (var entry : profile.armorModifiers().modifiers()) {
                String attributeName = Component.translatable(entry.attribute().value().getDescriptionId()).getString();
                double amount = entry.modifier().amount();
                String amountText = String.format(Locale.ROOT, "%+.2f", amount);
                lines.add(Component.literal("  " + attributeName + ": " + amountText + " (" + entry.modifier().operation() + ", " + entry.slot() + ")"));
            }
        }

        List<String> abilities = new ArrayList<>();
        if (profile.glider()) abilities.add("Elytra flight");
        if (profile.turtleHelmetWaterBreathing()) abilities.add("Turtle shell breathing");
        if (profile.deathProtection() != null) abilities.add("Totem of Undying effect when held");
        String profilePath = profile.id().getPath();
        if (profilePath.equals("fishing_rod")) abilities.add("can be used like a fishing rod, pulling people");
        if (profilePath.equals("carrot_on_a_stick")) abilities.add("Carrot on a Stick");
        if (profilePath.equals("flint_and_steel")) abilities.add("Flint and steel");
        if (profilePath.equals("warped_fungus_on_a_stick")) abilities.add("Warped Fungus on a Stick");
        if (profilePath.equals("shears")) abilities.add("Shears: shear sheep!");
        if (profilePath.equals("spyglass")) abilities.add("look at this item intently");
        if (profilePath.equals("brush")) abilities.add("Brush: brush suspicious blocks");
        if (profilePath.equals("mace")) abilities.add("Mace: Smash attack");
        if (profilePath.endsWith("_spear")) abilities.add("Spear: jab, or hold use to charge");
        if (profilePath.equals("shield")) abilities.add("Shield: hold use to block");
        if (profilePath.equals("trident")) abilities.add("Trident: hold right click to throw");
        if (profilePath.equals("bow")) abilities.add("Bow: draw and shoot arrows");
        if (profilePath.equals("crossbow")) abilities.add("Crossbow: load and shoot arrows");
        if (profile.blockTransformer() != null) {
            String blockInteraction = getAttributeSwapBlockInteraction(profileId);
            if (!blockInteraction.isEmpty()) abilities.add(blockInteraction);
        }
        if (!abilities.isEmpty()) {
            lines.add(Component.literal("Special abilities:"));
            for (String ability : abilities) {
                lines.add(Component.literal("  " + ability));
            }
        }

        cir.setReturnValue(lines);
    }

    private static String getAttributeSwapToolType(Identifier profileId) {
        String path = profileId.getPath();
        if (path.endsWith("_pickaxe")) return "Pickaxe";
        if (path.endsWith("_shovel")) return "Shovel";
        if (path.endsWith("_axe")) return "Axe";
        if (path.endsWith("_hoe")) return "Hoe";
        if (path.equals("shears")) return "Shears";
        if (path.equals("brush")) return "Brush";
        return "";
    }

    private static String getAttributeSwapBlockInteraction(Identifier profileId) {
        String path = profileId.getPath();
        if (path.endsWith("_hoe")) return "till grass to farmland";
        if (path.endsWith("_shovel")) return "create path blocks";
        if (path.endsWith("_axe")) return "strip logs";
        return "Block interaction: special block transformation";
    }
    //?}

}
