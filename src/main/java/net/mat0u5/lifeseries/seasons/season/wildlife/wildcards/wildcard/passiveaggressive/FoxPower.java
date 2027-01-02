package net.mat0u5.lifeseries.seasons.season.wildlife.wildcards.wildcard.passiveaggressive;

import net.mat0u5.lifeseries.entity.mothercow.CowTable;
import net.mat0u5.lifeseries.mixin.PassiveAggressiveFoxAccessor;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.util.DefaultRandomPos;
import net.minecraft.world.entity.animal.fox.Fox;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

public class FoxPower extends LeapPower {
    private static final int RUN_TICKS = 100;
    private static final int DIG_TICKS = 30;
    private static final double FLEE_DISTANCE = 50.0;
    private static final int FLEE_TICKS = 600;

    public FoxPower() {
        super(1.4, 1.0F, 0.2, 40, 18, 5.0);
    }

    @Override
    public double range() {
        return 32.0;
    }

    @Override
    public boolean canTarget(Mob mob, ServerPlayer player) {
        if (Thieves.isThief(mob)) return true;
        return !player.getMainHandItem().isEmpty() && !CowTable.is(player.getMainHandItem())
                && !(mob instanceof PassiveAggressiveFoxAccessor fox && fox.lifeseries$trusts(player));
    }

    @Override
    public void move(Mob mob, ServerPlayer target, PowerState state) {
        if (state.fleeTicks > 0) return;
        if (!Thieves.isThief(mob)) {
            super.move(mob, target, state);
            return;
        }
        if (state.dashTicks > 0) {
            mob.getNavigation().stop();
            return;
        }
        if (mob.tickCount % 8 == 0 || mob.getNavigation().isDone()) {
            Vec3 away = mob.position().subtract(target.position()).normalize().scale(8.0)
                    .yRot((mob.getRandom().nextFloat() - 0.5F) * 1.6F);
            mob.getNavigation().moveTo(mob.getX() + away.x, mob.getY(), mob.getZ() + away.z, 1.5);
        }
    }

    @Override
    public void act(Mob mob, ServerPlayer target, PowerState state) {
        if (state.fleeTicks <= 0 && !Thieves.isThief(mob)) super.act(mob, target, state);
    }

    @Override
    public void tick(Mob mob, PowerState state) {
        if (state.fleeTicks > 0) flee(mob, state);
        if (!Thieves.isThief(mob)) return;
        if (mob.hurtTime > 0 && mob.getLastHurtByMob() instanceof ServerPlayer) {
            if (state.dashTicks > 0) MobAnimations.play(mob, MobAnimation.HEAD_DOWN, 0);
            state.dashTicks = 0;
            state.cooldown = 200;
            Thieves.drop(mob);
            return;
        }
        BlockPos ground = mob.blockPosition().below();
        BlockState block = mob.level().getBlockState(ground);
        if (state.dashTicks > 0) {
            mob.getNavigation().stop();
            if (state.dashTicks % 3 == 0) {
                particles(mob, new BlockParticleOption(ParticleTypes.BLOCK, block),
                        mob.position().add(0.0, 0.1, 0.0), 10, 0.25);
            }
            if (state.dashTicks % 8 == 0) sound(mob, SoundEvents.BRUSH_GRAVEL);
            if (--state.dashTicks == 0) {
                if (canBuryIn(mob, ground, block)) {
                    Thieves.bury(mob, ground);
                    state.cooldown = 1200;
                    state.fleeTicks = FLEE_TICKS;
                    state.anchor = Vec3.atCenterOf(ground);
                    state.path = null;
                }
            }
            return;
        }
        if (--state.timer > 0) return;
        if (mob.onGround() && canBuryIn(mob, ground, block)) {
            state.dashTicks = DIG_TICKS;
            sound(mob, SoundEvents.FOX_SNIFF);
            MobAnimations.play(mob, MobAnimation.HEAD_DOWN, DIG_TICKS);
        } else if (state.timer < -400) {
            Thieves.drop(mob);
            state.cooldown = 400;
        }
    }

    static void flee(Mob mob, PowerState state) {
        if (--state.fleeTicks <= 0 || mob.distanceToSqr(state.anchor) >= FLEE_DISTANCE * FLEE_DISTANCE) {
            state.fleeTicks = 0;
            state.path = null;
            mob.getNavigation().stop();
            return;
        }
        if (state.path == null || state.path.isDone() || mob.tickCount >= state.nextPathTick) {
            Vec3 away = mob instanceof PathfinderMob walker
                    ? DefaultRandomPos.getPosAway(walker, 16, 7, state.anchor) : null;
            state.path = away == null ? null : mob.getNavigation().createPath(away.x, away.y, away.z, 0);
            state.nextPathTick = mob.tickCount + 40;
        }
        if (state.path != null) mob.getNavigation().moveTo(state.path, 1.6);
    }

    private static boolean canBuryIn(Mob mob, BlockPos pos, BlockState block) {
        float hardness = block.getDestroySpeed(mob.level(), pos);
        return block.isCollisionShapeFullBlock(mob.level(), pos) && !block.hasBlockEntity()
                && hardness >= 0.0F && hardness <= 3.0F;
    }

    @Override
    protected boolean canStart(Mob mob, ServerPlayer target, PowerState state) {
        return !mob.isSleeping() && !target.getMainHandItem().isEmpty() && super.canStart(mob, target, state);
    }

    @Override
    protected void signal(Mob mob, ServerPlayer target, PowerState state) {
        sound(mob, SoundEvents.FOX_SNIFF);
        particles(mob, ParticleTypes.ANGRY_VILLAGER, mob.position().add(0.0, 0.9, 0.0), 1, 0.1);
    }

    @Override
    protected void winding(Mob mob, ServerPlayer target, PowerState state) {
        if (mob instanceof Fox fox) fox.setIsCrouching(true);
    }

    @Override
    protected void strike(Mob mob, ServerPlayer target, PowerState state) {
        if (mob instanceof Fox fox) fox.setIsCrouching(false);
        super.strike(mob, target, state);
    }

    @Override
    protected void landed(Mob mob, ServerPlayer target, PowerState state, boolean hit) {
        if (!hit || CowTable.is(target.getMainHandItem())) return;
        Thieves.take(mob, target, target.getInventory().getSelectedSlot());
        state.timer = RUN_TICKS;
        sound(mob, SoundEvents.FOX_BITE);
    }

    @Override
    public void stop(Mob mob, PowerState state) {
        if (!Thieves.isThief(mob)) super.stop(mob, state);
    }

    @Override
    public void shutdown(Mob mob, PowerState state) {
        Thieves.drop(mob);
    }
}
