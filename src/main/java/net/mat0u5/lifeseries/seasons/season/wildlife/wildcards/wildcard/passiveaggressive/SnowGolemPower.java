package net.mat0u5.lifeseries.seasons.season.wildlife.wildcards.wildcard.passiveaggressive;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

public class SnowGolemPower extends ThrowPower {
    public SnowGolemPower() {
        super(1.0F, 0.2, 55, 18);
    }

    @Override
    protected void signal(Mob mob, ServerPlayer target, PowerState state) {
        sound(mob, SoundEvents.SNOW_GOLEM_AMBIENT, 1.4F);
    }

    @Override
    protected void shoot(Mob mob, ServerPlayer target, PowerState state) {
        sound(mob, SoundEvents.SNOW_GOLEM_SHOOT);
        launchAt(mob, target, new MobShot((ServerLevel) mob.level(), mob, new ItemStack(Items.SNOWBALL),
                (shot, player) -> {
                    if (!struck(shot, mob, player)) return;
                    player.setTicksFrozen(player.getTicksRequiredToFreeze() + 100);
                    player.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 60, 1), mob);
                }, null), 1.1F, 0.12);
    }
}
