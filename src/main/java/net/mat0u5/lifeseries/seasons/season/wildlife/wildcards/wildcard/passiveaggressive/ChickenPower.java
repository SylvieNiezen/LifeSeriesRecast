package net.mat0u5.lifeseries.seasons.season.wildlife.wildcards.wildcard.passiveaggressive;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

public class ChickenPower extends ThrowPower {
    public ChickenPower() {
        super(2.0F, 0.3, 45, 14);
    }

    @Override
    protected void signal(Mob mob, ServerPlayer target, PowerState state) {
        sound(mob, SoundEvents.CHICKEN_EGG, 0.6F);
        MobAnimations.play(mob, MobAnimation.FLAP, windupTicks);
    }

    @Override
    protected void shoot(Mob mob, ServerPlayer target, PowerState state) {
        sound(mob, SoundEvents.EGG_THROW);
        launchAt(mob, target, new MobShot((ServerLevel) mob.level(), mob, new ItemStack(Items.EGG),
                (shot, player) -> struck(shot, mob, player), null), 1.1F, 0.12);
    }
}
