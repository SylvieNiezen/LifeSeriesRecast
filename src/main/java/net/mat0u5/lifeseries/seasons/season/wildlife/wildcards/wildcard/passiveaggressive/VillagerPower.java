package net.mat0u5.lifeseries.seasons.season.wildlife.wildcards.wildcard.passiveaggressive;

import net.mat0u5.lifeseries.mixin.PassiveAggressiveItemAccessor;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.npc.villager.AbstractVillager;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

public class VillagerPower extends ThrowPower {
    public VillagerPower() {
        super(3.0F, 0.3, 45, 22);
    }

    @Override
    protected boolean canStart(Mob mob, ServerPlayer target, PowerState state) {
        if (mob.isSleeping() || mob instanceof AbstractVillager villager && villager.isTrading()) return false;
        return super.canStart(mob, target, state);
    }

    @Override
    protected void signal(Mob mob, ServerPlayer target, PowerState state) {
        sound(mob, SoundEvents.VILLAGER_NO);
        if (mob instanceof AbstractVillager villager) villager.setUnhappyCounter(windupTicks);
        hold(mob, state, new ItemStack(Items.EMERALD));
    }

    @Override
    protected void shoot(Mob mob, ServerPlayer target, PowerState state) {
        release(mob, state);
        sound(mob, SoundEvents.SNOWBALL_THROW, 1.3F);
        launchAt(mob, target, new MobShot((ServerLevel) mob.level(), mob, new ItemStack(Items.EMERALD),
                (shot, player) -> struck(shot, mob, player), VillagerPower::leaveEmerald), 1.1F, 0.12);
    }

    private static void leaveEmerald(MobShot shot) {
        ItemEntity emerald = new ItemEntity(shot.level(), shot.getX(), shot.getY(), shot.getZ(),
                new ItemStack(Items.EMERALD));
        emerald.setNeverPickUp();
        ((PassiveAggressiveItemAccessor) emerald).lifeseries$setAge(6000 - 600);
        shot.level().addFreshEntity(emerald);
    }
}
