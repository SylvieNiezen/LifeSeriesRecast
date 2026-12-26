package net.mat0u5.lifeseries.seasons.season.wildlife.wildcards.wildcard.superpowers.superpower;

//? if >= 26.1 {
import net.mat0u5.lifeseries.network.packets.simple.SimplePackets;
import net.mat0u5.lifeseries.seasons.season.wildlife.wildcards.wildcard.superpowers.Superpower;
import net.mat0u5.lifeseries.seasons.season.wildlife.wildcards.wildcard.superpowers.Superpowers;
import net.mat0u5.lifeseries.utils.interfaces.IPlayer;
import net.mat0u5.lifeseries.utils.other.IdentifierHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class AntiGravity extends Superpower {
    private static final double RADIUS = 25.0;
    private static final double MAX_LIFT = 2.0;
    private static final long LINGER_MILLIS = 3000;
    private static final long MAX_MILLIS = 10000;

    private static class Lifted {
        final LivingEntity entity;
        final double startY;
        long until;
        Lifted(LivingEntity entity) {
            this.entity = entity;
            this.startY = entity.getY();
        }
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

        // Add or refresh everyone inside the radius
        for (LivingEntity target : owner.level().getEntitiesOfClass(LivingEntity.class, owner.getBoundingBox().inflate(RADIUS))) {
            if (target == owner || target.distanceToSqr(owner) > RADIUS * RADIUS || !canAffect(target)) continue;
            lifted.computeIfAbsent(target.getUUID(), uuid -> new Lifted(target)).until = Math.min(now + LINGER_MILLIS, endsAt);
        }

        // Apply to all tracked targets, including those that have just left
        for (Lifted state : new ArrayList<>(lifted.values())) {
            LivingEntity target = state.entity;
            if (now >= state.until || target.isRemoved() || !canAffect(target)) {
                restoreGravity(target);
                lifted.remove(target.getUUID());
                continue;
            }
            affect(target, state);
            if (target instanceof ServerPlayer player) SimplePackets.PURPLE_TINT.sendToClient(player);
        }
    }

    // Players and mobs, but not things like armour stands
    private boolean canAffect(LivingEntity target) {
        if (!target.isAlive()) return false;
        if (target instanceof ServerPlayer player) return !player.isSpectator() && ((IPlayer) player).ls$isAlive();
        return target instanceof Mob;
    }

    private void affect(LivingEntity target, Lifted state) {
        // Short durations, so both effects wear off by themselves
        target.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 5, 1, false, false, true));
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

    private void restoreGravity(LivingEntity target) {
        AttributeInstance gravity = target.getAttribute(Attributes.GRAVITY);
        if (gravity != null) gravity.removeModifier(IdentifierHelper.lifeseries("anti_gravity"));
    }

    private void stopField() {
        lifted.values().forEach(state -> restoreGravity(state.entity));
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