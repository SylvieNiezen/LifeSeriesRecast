package net.mat0u5.lifeseries.seasons.season.wildlife.wildcards.wildcard.superpowers.superpower;

//? if >= 26.1 {
import net.mat0u5.lifeseries.network.packets.simple.SimplePackets;
import net.mat0u5.lifeseries.seasons.season.wildlife.wildcards.wildcard.SizeShifting;
import net.mat0u5.lifeseries.seasons.season.wildlife.wildcards.wildcard.superpowers.Superpower;
import net.mat0u5.lifeseries.seasons.season.wildlife.wildcards.wildcard.superpowers.Superpowers;
import net.mat0u5.lifeseries.utils.player.PlayerUtils;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.mat0u5.lifeseries.utils.other.IdentifierHelper;
import java.util.List;

public class SizeControl extends Superpower {
    private enum Size {
        SMALL(1.0 / 1.8), NORMAL(1.0), LARGE(3.0 / 1.8);

        final double scale;
        Size(double scale) { this.scale = scale; }

        List<Holder<MobEffect>> effects() {
            if (this == SMALL) return List.of(MobEffects.SPEED, MobEffects.WEAKNESS);
            if (this == LARGE) return List.of(MobEffects.SLOWNESS);
            return List.of();
        }
    }

    // Same damage as Strength I. The mod bans the Strength effect by default, so it can't be used here
    private static final double LARGE_BONUS_DAMAGE = 3.0;

    private Size size = Size.NORMAL;

    public SizeControl(ServerPlayer player) {
        super(player);
    }

    @Override
    public Superpowers getSuperpower() {
        return Superpowers.SIZE_CONTROL;
    }

    @Override
    public int getCooldownMillis() {
        return 10000;
    }

    // The key only opens the menu; the cooldown starts when a size is picked
    @Override
    public void activate() {
        ServerPlayer player = getPlayer();
        if (player != null) SimplePackets.SIZE_CONTROL_MENU.sendToClient(player);
    }

    public void selectSize(String name) {
        ServerPlayer player = getPlayer();
        if (player == null || System.currentTimeMillis() < cooldown || System.currentTimeMillis() < stolenUntil) return;
        Size newSize;
        try {
            newSize = Size.valueOf(name);
        } catch (IllegalArgumentException e) {
            return;
        }
        if (newSize == size) return;

        if (newSize.scale > size.scale && !player.level().noCollision(player, player.getDimensions(player.getPose())
                .scale((float) (newSize.scale / size.scale)).makeBoundingBox(player.position()).deflate(1.0E-7))) {
            PlayerUtils.displayMessageToPlayer(player, Component.literal("Not enough room to grow"), 60);
            return;
        }

        removeEffects(player);
        size = newSize;
        active = size != Size.NORMAL;
        SizeShifting.setPlayerSizeUnchecked(player, size.scale);
        float pitch = size == Size.SMALL ? 1.4F : size == Size.LARGE ? 0.6F : 1.0F;
        player.level().playSound(null, player.getX(), player.getY(), player.getZ(),
            net.minecraft.sounds.SoundEvents.SLIME_SQUISH, net.minecraft.sounds.SoundSource.PLAYERS, 1.0F, pitch);
        cooldown(getCooldownMillis());
        sendCooldownPacket();
        triggerActivated();
    }

    @Override
    public void tick() {
        ServerPlayer player = getPlayer();
        if (player == null || !active || player.isSpectator()) return;
        // Reapplied so it survives respawning and relogging
        if (SizeShifting.getPlayerSize(player) != size.scale) SizeShifting.setPlayerSizeUnchecked(player, size.scale);
        if (size == Size.LARGE) {
            AttributeInstance damage = player.getAttribute(Attributes.ATTACK_DAMAGE);
            if (damage != null) damage.addOrUpdateTransientModifier(new AttributeModifier(
                    IdentifierHelper.lifeseries("size_control_strength"), LARGE_BONUS_DAMAGE, AttributeModifier.Operation.ADD_VALUE));
        }
        for (Holder<MobEffect> effect : size.effects()) {
            player.addEffect(new MobEffectInstance(effect, 40, 0, false, false, true));
        }
    }

    @Override
    public void deactivate() {
        ServerPlayer player = getPlayer();
        if (player != null) {
            removeEffects(player);
            if (size != Size.NORMAL) SizeShifting.setPlayerSizeUnchecked(player, 1.0);
        }
        size = Size.NORMAL;
        super.deactivate();
    }

    private void removeEffects(ServerPlayer player) {
        size.effects().forEach(player::removeEffect);
        AttributeInstance damage = player.getAttribute(Attributes.ATTACK_DAMAGE);
        if (damage != null) damage.removeModifier(IdentifierHelper.lifeseries("size_control_strength"));
    }
}
//?}