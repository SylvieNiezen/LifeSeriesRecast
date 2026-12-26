package net.mat0u5.lifeseries.mixin;

import dev.kikugie.fletching_table.annotation.MixinEnvironment;
import net.mat0u5.lifeseries.seasons.season.wildlife.wildcards.wildcard.AttributeSwapBehaviorHandler;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.animal.armadillo.Armadillo;
import net.minecraft.world.entity.animal.cow.MushroomCow;
import net.minecraft.world.entity.animal.golem.CopperGolem;
import net.minecraft.world.entity.animal.golem.SnowGolem;
import net.minecraft.world.entity.animal.sheep.Sheep;
import net.minecraft.world.entity.decoration.LeashFenceKnotEntity;
import net.minecraft.world.entity.monster.cubemob.SulfurCube;
import net.minecraft.world.entity.monster.skeleton.Bogged;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.FishingHook;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.BeehiveBlock;
import net.minecraft.world.level.block.CandleCakeBlock;
import net.minecraft.world.level.block.PumpkinBlock;
import net.minecraft.world.level.block.TntBlock;
import net.minecraft.world.level.block.TripWireBlock;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** Vanilla spots that check for one specific item instead of asking the item itself. */
@Mixin({Sheep.class, MushroomCow.class, SnowGolem.class, CopperGolem.class, Bogged.class, SulfurCube.class,
        Armadillo.class, PumpkinBlock.class, BeehiveBlock.class, TripWireBlock.class, TntBlock.class,
        CandleCakeBlock.class, LeashFenceKnotEntity.class, Entity.class, FishingHook.class, Player.class})
@MixinEnvironment(type = MixinEnvironment.Env.MAIN)
public abstract class AttributeSwapItemChecksMixin {
    @Redirect(
            method = {"mobInteract", "useItemOn", "playerWillDestroy", "interact", "shouldStopFishing", "isScoping"},
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/ItemStack;is(Ljava/lang/Object;)Z")
    )
    private boolean attributeSwap$checkAssignedItem(ItemStack stack, Object item) {
        return AttributeSwapBehaviorHandler.behavesAs(stack, item);
    }
}
