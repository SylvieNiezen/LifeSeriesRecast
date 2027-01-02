package net.mat0u5.lifeseries.seasons.season.wildlife.wildcards.wildcard.passiveaggressive;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.animal.panda.Panda;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

public class PandaPower extends ThrowPower {
    public PandaPower() {
        super(2.0F, 0.4, 60, 22);
    }

    @Override
    protected void signal(Mob mob, ServerPlayer target, PowerState state) {
        sound(mob, SoundEvents.PANDA_AGGRESSIVE_AMBIENT);
        if (mob instanceof Panda panda) panda.sit(true);
    }

    @Override
    protected void shoot(Mob mob, ServerPlayer target, PowerState state) {
        if (mob instanceof Panda panda) panda.sit(false);
        sound(mob, SoundEvents.SNOWBALL_THROW, 0.6F);
        launchAt(mob, target, new MobShot((ServerLevel) mob.level(), mob, new ItemStack(Items.COCOA_BEANS),
                (shot, player) -> {
                    if (struck(shot, mob, player)) {
                        player.addEffect(new MobEffectInstance(MobEffects.NAUSEA, 120, 0), mob);
                    }
                }, null), 1.0F, 0.15);
    }

    @Override
    public void stop(Mob mob, PowerState state) {
        if (state.windup > 0 && mob instanceof Panda panda) panda.sit(false);
        super.stop(mob, state);
    }
}
