
package net.mat0u5.lifeseries.seasons.season.wildlife.wildcards.wildcard;
import net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket;
import net.mat0u5.lifeseries.seasons.season.wildlife.wildcards.Wildcard;
import net.mat0u5.lifeseries.seasons.season.wildlife.wildcards.Wildcards;
import net.mat0u5.matlib.utils.other.Time;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;

import static net.mat0u5.lifeseries.LifeSeries.currentSession;
import static net.mat0u5.matlib.MatLib.server;

public class GravitySwap extends Wildcard {

    private static final float DURATION_TICKS = 20 * 60 * 90;

    private static final double VANILLA_GRAVITY = 0.08;
    private static final double MAX_VERTICAL_SPEED = 1.5;

    private Time activatedAt = Time.nullTime();

    private float gravityMultiplier = 3.0f;

    @Override
    public Wildcards getType() {
        return Wildcards.GRAVITY_SWAP;
    }

    @Override
    public void activate() {
        super.activate();

        if (currentSession == null) return;

        activatedAt = currentSession.getPassedTime();
        gravityMultiplier = 3.0f;
    }

    @Override
    public void tickSessionOn() {
        if (!active || currentSession == null) return;

        float elapsed = currentSession.getPassedTime()
                .diff(activatedAt).getTicks();

        float progress = Math.max(0.0f,
                Math.min(1.0f, elapsed / DURATION_TICKS));

        // Progress from 3x gravity to -1x gravity.
        gravityMultiplier = 3.0f - (4.0f * progress);
    }

    @Override
    public void tick() {
        if (!active || server == null) return;

        // Calculate the additional acceleration required.
        double extraGravity =
                -VANILLA_GRAVITY * (gravityMultiplier - 1.0f);

        for (ServerPlayer player : server.getPlayerList().getPlayers()) {

            if (player.isSpectator()
                    || player.getAbilities().flying
                    || player.isFallFlying()
                    || player.isPassenger()) {
                continue;
            }

            Vec3 velocity = player.getDeltaMovement();

            double newY = velocity.y + extraGravity;

            // Limit vertical speed.
            newY = Math.max(-MAX_VERTICAL_SPEED,
                    Math.min(MAX_VERTICAL_SPEED, newY));

            player.setDeltaMovement(
                    velocity.x,
                    newY,
                    velocity.z
            );
            player.connection.send(new ClientboundSetEntityMotionPacket(player));
            
        }
    }

    @Override
    public void deactivate() {
        super.deactivate();

        activatedAt = Time.nullTime();
        gravityMultiplier = 1.0f;
    }
}
