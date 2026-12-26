package net.mat0u5.lifeseries.seasons.season.wildlife.wildcards.wildcard.superpowers.superpower;

//? if >= 26.1 {
import net.mat0u5.lifeseries.network.packets.simple.SimplePackets;
import net.mat0u5.lifeseries.seasons.season.wildlife.wildcards.wildcard.superpowers.Superpower;
import net.mat0u5.lifeseries.seasons.season.wildlife.wildcards.wildcard.superpowers.Superpowers;
import net.mat0u5.lifeseries.utils.interfaces.IPlayer;
import net.mat0u5.lifeseries.utils.other.IdentifierHelper;
import net.mat0u5.lifeseries.utils.player.PlayerUtils;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class AntiGravity extends Superpower {
    private static final double RADIUS = 5.0;
    private static final double MAX_LIFT = 2.0;
    private static final long LINGER_MILLIS = 3000;
    private static final long MAX_MILLIS = 10000;

    private static class Lifted {
        final double startY;
        long until;
        Lifted(double startY) { this.startY = startY; }
    }

    private final Map<UUID, Lifted> lifted = new HashMap<>();
    private long endsAt = 0;

    public AntiGravity(ServerPlayer player) {
        super(player);
    }

    @Override
    public Superpowers getSuperpower() {
        return Superpowers.ANTI_GRAVITY;
    }

    @Override
    public int getCooldownMillis() {
        return 30000;
    }

    @Override
    public void activate() {
        super.activate();
        endsAt = System.currentTimeMillis() + MAX_MILLIS;
        sendCooldownPacket();
    }

    @Override
    public void tick() {
        if (!active) return;
        ServerPlayer owner = getPlayer();
        long now = System.currentTimeMillis();
        if (owner == null || !((IPlayer) owner).ls$isAlive() || now >= endsAt) {
            stopField();
            return;
        }
        SimplePackets.PURPLE_TINT.sendToClient(owner);

        for (ServerPlayer target : PlayerUtils.getAllPlayers()) {
            if (target == owner || target.isSpectator() || !((IPlayer) target).ls$isAlive()) continue;
            boolean inside = target.level() == owner.level() && target.distanceToSqr(owner) <= RADIUS * RADIUS;
            Lifted state = lifted.get(target.getUUID());
            if (inside) {
                if (state == null) {
                    state = new Lifted(target.getY());
                    lifted.put(target.getUUID(), state);
                }
                state.until = Math.min(now + LINGER_MILLIS, endsAt);
            }
            if (state == null) continue;
            if (now >= state.until) {
                restoreGravity(target);
                lifted.remove(target.getUUID());
                continue;
            }
            affect(target, state);
            SimplePackets.PURPLE_TINT.sendToClient(target);
        }
    }

    private void affect(ServerPlayer target, Lifted state) {
        // Short durations, so both effects wear off by themselves
        target.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 5, 0, false, false, true));
        double height = target.getY() - state.startY;
        AttributeInstance gravity = target.getAttribute(Attributes.GRAVITY);
        boolean hovering = gravity != null && gravity.getModifier(IdentifierHelper.lifeseries("anti_gravity")) != null;

        // At the height limit, swap Levitation for zero gravity so the player floats in place
        if (height >= MAX_LIFT - 0.1 || (hovering && height >= MAX_LIFT - 0.4)) {
            if (!hovering && gravity != null) {
                target.removeEffect(MobEffects.LEVITATION);
                gravity.addOrUpdateTransientModifier(new AttributeModifier(IdentifierHelper.lifeseries("anti_gravity"),
                        -1.0, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
                target.setDeltaMovement(target.getDeltaMovement().multiply(1.0, 0.0, 1.0));
                target.syncVelocity = true;
            }
        }
        else {
            restoreGravity(target);
            target.addEffect(new MobEffectInstance(MobEffects.LEVITATION, 5, 0, false, false, true));
        }
    }

    private void restoreGravity(ServerPlayer target) {
        AttributeInstance gravity = target.getAttribute(Attributes.GRAVITY);
        if (gravity != null) gravity.removeModifier(IdentifierHelper.lifeseries("anti_gravity"));
    }

    private void stopField() {
        for (ServerPlayer target : PlayerUtils.getAllPlayers()) {
            if (lifted.containsKey(target.getUUID())) restoreGravity(target);
        }
        lifted.clear();
        active = false;
    }

    @Override
    public void deactivate() {
        stopField();
        super.deactivate();
    }
}
//?}