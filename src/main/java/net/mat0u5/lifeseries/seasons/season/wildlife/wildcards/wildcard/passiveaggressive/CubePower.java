package net.mat0u5.lifeseries.seasons.season.wildlife.wildcards.wildcard.passiveaggressive;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.Mob;

public class CubePower extends LeapPower {
    public CubePower() {
        super(1.0, 2.0F, 0.6, 30, 16, 8.0);
    }

    @Override
    protected void signal(Mob mob, ServerPlayer target, PowerState state) {
        sound(mob, SoundEvents.SLIME_SQUISH, 0.6F);
        MobAnimations.play(mob, MobAnimation.SQUASH, windupTicks);
    }
}
