package net.mat0u5.lifeseries.seasons.season.wildlife.wildcards.wildcard.passiveaggressive;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

public class GhastPower extends ThrowPower {
    public GhastPower() {
        super(5.0F, 1.2, 90, 30);
    }

    @Override
    public double range() {
        return 24.0;
    }

    @Override
    public double noticeRange() {
        return 24.0;
    }

    @Override
    protected double throwRange() {
        return 22.0;
    }

    @Override
    public void move(Mob mob, ServerPlayer target, PowerState state) {
        mob.getLookControl().setLookAt(target, 30.0F, 30.0F);
    }

    @Override
    protected void signal(Mob mob, ServerPlayer target, PowerState state) {
        sound(mob, SoundEvents.HAPPY_GHAST_AMBIENT, 0.6F);
        MobAnimations.play(mob, MobAnimation.INFLATE, windupTicks);
    }

    @Override
    protected void winding(Mob mob, ServerPlayer target, PowerState state) {
        turn(mob, target.position().subtract(mob.position()));
    }

    @Override
    protected void shoot(Mob mob, ServerPlayer target, PowerState state) {
        sound(mob, SoundEvents.SNOWBALL_THROW, 0.5F);
        MobShot shot = new MobShot((ServerLevel) mob.level(), mob, new ItemStack(Items.SNOWBALL),
                (snowball, player) -> {
                    if (struck(snowball, mob, player)) {
                        player.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 80, 2), mob);
                    }
                }, null);
        shot.setNoGravity(true);
        launchAt(mob, target, shot, 1.3F, 0.0);
        MobAnimations.play(shot, MobAnimation.HUGE, 200);
    }
}
