package net.mat0u5.lifeseries.seasons.season.wildlife.wildcards.wildcard.passiveaggressive;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

public class AllayPower extends MobPower {
    public AllayPower() {
        super(1.6, 0.0F, 0.0, 40, 18);
    }

    @Override
    public boolean canTarget(Mob mob, ServerPlayer player) {
        return Thieves.isThief(mob) || !filledSlots(player).isEmpty();
    }

    @Override
    public void move(Mob mob, ServerPlayer target, PowerState state) {
        if (!Thieves.isThief(mob)) {
            super.move(mob, target, state);
            return;
        }
        if (mob.tickCount % 10 == 0 || mob.getNavigation().isDone()) {
            Vec3 away = mob.position().subtract(target.position()).normalize().scale(8.0);
            double height = target.getY() + 2.0 - mob.getY();
            mob.getNavigation().moveTo(mob.getX() + away.x, mob.getY() + height, mob.getZ() + away.z, 2.0);
        }
    }

    @Override
    public void act(Mob mob, ServerPlayer target, PowerState state) {
        if (!Thieves.isThief(mob)) {
            super.act(mob, target, state);
            return;
        }
        if (Thieves.wasHitBy(mob, target)) {
            Thieves.drop(mob);
            state.cooldown = 300;
        }
    }

    @Override
    public void tick(Mob mob, PowerState state) {
        if (!Thieves.isThief(mob)) return;
        if (mob.tickCount % 3 == 0) particles(mob, ParticleTypes.END_ROD, mob.position(), 1, 0.1);
        if (--state.timer <= 0 && safeBelow(mob)) {
            Thieves.drop(mob);
            state.cooldown = 300;
        }
    }

    @Override
    protected boolean canStart(Mob mob, ServerPlayer target, PowerState state) {
        return isWithin(mob, target, 3.0) && !filledSlots(target).isEmpty();
    }

    @Override
    protected void signal(Mob mob, ServerPlayer target, PowerState state) {
        sound(mob, SoundEvents.ALLAY_AMBIENT_WITHOUT_ITEM, 1.5F);
    }

    @Override
    protected void winding(Mob mob, ServerPlayer target, PowerState state) {
        double angle = state.windup * 0.8;
        particles(mob, ParticleTypes.END_ROD,
                mob.position().add(Math.cos(angle) * 0.6, 0.3, Math.sin(angle) * 0.6), 1, 0.0);
    }

    @Override
    protected void strike(Mob mob, ServerPlayer target, PowerState state) {
        state.cooldown = cooldownTicks;
        List<Integer> slots = filledSlots(target);
        if (slots.isEmpty() || !isWithin(mob, target, 3.5)) return;
        Thieves.take(mob, target, slots.get(mob.getRandom().nextInt(slots.size())));
        sound(mob, SoundEvents.ALLAY_ITEM_TAKEN);
        state.timer = 80;
    }

    @Override
    public void shutdown(Mob mob, PowerState state) {
        Thieves.drop(mob);
    }

    private static List<Integer> filledSlots(ServerPlayer player) {
        List<Integer> slots = new ArrayList<>();
        for (int i = 0; i < 9; i++) {
            if (!player.getInventory().getItem(i).isEmpty()) slots.add(i);
        }
        return slots;
    }

    private static boolean safeBelow(Mob mob) {
        BlockPos pos = mob.blockPosition();
        for (int i = 0; i < 24; i++) {
            BlockPos below = pos.below(i);
            if (mob.level().getFluidState(below).is(FluidTags.LAVA)) return false;
            if (!mob.level().getBlockState(below).isAir()) return true;
        }
        return false;
    }
}
