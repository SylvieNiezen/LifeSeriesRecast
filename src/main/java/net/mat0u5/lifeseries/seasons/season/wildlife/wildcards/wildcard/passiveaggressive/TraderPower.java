package net.mat0u5.lifeseries.seasons.season.wildlife.wildcards.wildcard.passiveaggressive;

import net.minecraft.core.Holder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.projectile.throwableitemprojectile.ThrownSplashPotion;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.Potion;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;

import java.util.List;

public class TraderPower extends ThrowPower {
    public TraderPower() {
        super(0.0F, 0.0, 70, 24);
    }

    @Override
    protected void signal(Mob mob, ServerPlayer target, PowerState state) {
        List<Holder<Potion>> potions = List.of(Potions.HARMING, Potions.SLOWNESS, Potions.WEAKNESS);
        Holder<Potion> potion = potions.get(mob.getRandom().nextInt(potions.size()));
        sound(mob, SoundEvents.WANDERING_TRADER_DRINK_POTION.value());
        hold(mob, state, PotionContents.createItemStack(Items.SPLASH_POTION, potion));
    }

    @Override
    protected void shoot(Mob mob, ServerPlayer target, PowerState state) {
        ItemStack potion = mob.getMainHandItem().copy();
        release(mob, state);
        if (!potion.is(Items.SPLASH_POTION)) return;
        sound(mob, SoundEvents.WITCH_THROW);
        launchAt(mob, target, new ThrownSplashPotion((ServerLevel) mob.level(), mob, potion), 0.75F, 0.2);
    }
}
