package net.mat0u5.lifeseries.seasons.season.wildlife.wildcards.wildcard;

import net.mat0u5.lifeseries.seasons.season.wildlife.wildcards.Wildcard;
import net.mat0u5.lifeseries.seasons.season.wildlife.wildcards.Wildcards;
import net.mat0u5.matlib.utils.other.Time;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;

import static net.mat0u5.lifeseries.LifeSeries.currentSession;
import static net.mat0u5.matlib.MatLib.server;

public class GravitySwap extends Wildcard {

    private static final float DURATION_TICKS = 20 * 60 * 90;

    private static final float START_MULTIPLIER = 3.0f;
    private static final float END_MULTIPLIER = -1.0f;

    private static final int REFRESH_INTERVAL = 20;

private static final Identifier MODIFIER_ID =
        Identifier.fromNamespaceAndPath("lifeseries", "gravity_swap");

    private Time activatedAt = Time.nullTime();
    private float gravityMultiplier = START_MULTIPLIER;

    @Override
    public Wildcards getType() {
        return Wildcards.GRAVITY_SWAP;
    }

    @Override
    public void activate() {
        super.activate();

        if (currentSession == null) return;

        activatedAt = currentSession.getPassedTime();
        gravityMultiplier = START_MULTIPLIER;
        applyToAllPlayers();
    }

    @Override
    public void tickSessionOn() {
        if (!active || currentSession == null) return;

        float elapsed = currentSession.getPassedTime()
                .diff(activatedAt).getTicks();

        float progress = Math.max(0.0f, Math.min(1.0f, elapsed / DURATION_TICKS));

        gravityMultiplier = START_MULTIPLIER + (END_MULTIPLIER - START_MULTIPLIER) * progress;
    }

    @Override
    public void tick() {
        if (!active || server == null) return;
        if (server.getTickCount() % REFRESH_INTERVAL != 0) return;

        applyToAllPlayers();
    }

    @Override
    public void deactivate() {
        super.deactivate();

        removeFromAllPlayers();
        activatedAt = Time.nullTime();
        gravityMultiplier = 1.0f;
    }

    private void applyToAllPlayers() {
        if (server == null) return;
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            apply(player);
        }
    }

    private void removeFromAllPlayers() {
        if (server == null) return;
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            AttributeInstance gravity = player.getAttribute(Attributes.GRAVITY);
            if (gravity != null) gravity.removeModifier(MODIFIER_ID);
        }
    }

    private void apply(ServerPlayer player) {
        AttributeInstance gravity = player.getAttribute(Attributes.GRAVITY);
        if (gravity == null) return;

        double amount = gravityMultiplier - 1.0;

        AttributeModifier existing = gravity.getModifier(MODIFIER_ID);
        if (existing != null && Math.abs(existing.amount() - amount) < 0.01) return;

        gravity.addOrUpdateTransientModifier(new AttributeModifier(
                MODIFIER_ID,
                amount,
                AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL
        ));
    }
}