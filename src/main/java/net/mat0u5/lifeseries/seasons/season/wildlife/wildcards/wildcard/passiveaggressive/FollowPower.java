package net.mat0u5.lifeseries.seasons.season.wildlife.wildcards.wildcard.passiveaggressive;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.Mob;

public class FollowPower extends MobPower {
    private final double stopDistance;
    private final SoundEvent greeting;

    public FollowPower(double speed, double stopDistance, SoundEvent greeting) {
        super(speed, 0.0F, 0.0, 0, 0);
        this.stopDistance = stopDistance;
        this.greeting = greeting;
    }

    @Override
    public double range() {
        return 24.0;
    }

    @Override
    public void move(Mob mob, ServerPlayer target, PowerState state) {
        if (isWithin(mob, target, stopDistance)) {
            mob.getNavigation().stop();
            face(mob, target);
            return;
        }
        follow(mob, target, state, speed);
    }

    @Override
    public void act(Mob mob, ServerPlayer target, PowerState state) {
        if (greeting != null && isWithin(mob, target, stopDistance + 1.0) && mob.getRandom().nextInt(60) == 0) {
            sound(mob, greeting);
        }
    }
}
