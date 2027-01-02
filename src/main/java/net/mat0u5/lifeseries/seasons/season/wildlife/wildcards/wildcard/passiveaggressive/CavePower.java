package net.mat0u5.lifeseries.seasons.season.wildlife.wildcards.wildcard.passiveaggressive;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.Vec3;

public class CavePower extends RoutePower {
    public CavePower(SoundEvent warning) {
        super(warning);
    }

    @Override
    public void carry(Mob mob, ServerPlayer captive, PowerState state) {
        super.carry(mob, captive, state);
        mob.getNavigation().stop();
        if (mob.isInLava()) {
            burn(mob, captive);
            return;
        }
        if (state.phase == AIRBORNE) {
            if (++state.timer > 10 && (mob.onGround() || mob.isInWater())) {
                state.phase = TRAVEL;
                state.route = null;
                state.nextPathTick = mob.tickCount + 40;
            }
            return;
        }
        if (walk(mob, state)) return;
        if (state.route != null && state.goal != null && mob.onGround() && isInReach(mob, state.goal)) {
            plunge(mob, state);
        } else if (mob.tickCount >= state.nextPathTick) {
            setRoute(state, RouteFinder.find((ServerLevel) mob.level(), mob.position(), true, true));
            state.nextPathTick = mob.tickCount + 100;
        }
    }

    private static boolean isInReach(Mob mob, Vec3 lava) {
        return Math.abs(lava.x - mob.getX()) < 5.0 && Math.abs(lava.z - mob.getZ()) < 5.0 && lava.y < mob.getY();
    }

    private void plunge(Mob mob, PowerState state) {
        Vec3 offset = state.goal.subtract(mob.position());
        mob.getMoveControl().setWait();
        fireproof(mob);
        mob.setDeltaMovement(offset.x / 8.0, 0.45, offset.z / 8.0);
        mob.needsSync = true;
        state.phase = AIRBORNE;
        state.timer = 0;
        state.route = null;
        sound(mob, warning, 0.6F);
    }

    private static void fireproof(Mob mob) {
        mob.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 200, 0, false, false));
    }

    private static void burn(Mob mob, ServerPlayer captive) {
        mob.getMoveControl().setWait();
        fireproof(mob);
        if (mob.tickCount % 10 != 0) return;
        ServerLevel level = (ServerLevel) mob.level();
        captive.hurtServer(level, level.damageSources().lava(), 4.0F);
        captive.igniteForSeconds(5.0F);
    }
}
