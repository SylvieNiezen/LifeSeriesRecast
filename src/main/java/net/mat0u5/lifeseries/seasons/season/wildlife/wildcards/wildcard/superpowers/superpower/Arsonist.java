package net.mat0u5.lifeseries.seasons.season.wildlife.wildcards.wildcard.superpowers.superpower;

//? if >= 26.1 {
import net.mat0u5.lifeseries.seasons.season.wildlife.wildcards.wildcard.superpowers.Superpower;
import net.mat0u5.lifeseries.seasons.season.wildlife.wildcards.wildcard.superpowers.Superpowers;
import net.mat0u5.lifeseries.utils.interfaces.IPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseFireBlock;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;

public class Arsonist extends Superpower {
    private static final double RANGE = 100.0;
    // The client reports the held key every tick; this long without a report counts as letting go
    private static final long RELEASE_AFTER_MILLIS = 300;

    private long lastHeld = 0;

    public Arsonist(ServerPlayer player) {
        super(player);
    }

    @Override
    public Superpowers getSuperpower() {
        return Superpowers.ARSONIST;
    }

    @Override
    public int getCooldownMillis() {
        return 300000;
    }

    // No cooldown yet: it starts when the key is released
    @Override
    public void activate() {
        active = true;
        lastHeld = System.currentTimeMillis();
        triggerActivated();
    }

    public void hold() {
        if (active) lastHeld = System.currentTimeMillis();
    }

    @Override
    public void tick() {
        ServerPlayer player = getPlayer();
        if (player == null) return;
        boolean alive = ((IPlayer) player).ls$isAlive() && !player.isSpectator();
        if (alive) {
            player.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 40, 0, false, false, true));
        }
        if (!active) return;
        if (!alive || System.currentTimeMillis() - lastHeld > RELEASE_AFTER_MILLIS) {
            active = false;
            cooldown(getCooldownMillis());
            sendCooldownPacket();
            return;
        }
        igniteTarget(player);
    }

    private void igniteTarget(ServerPlayer player) {
        if (!player.mayBuild()) return;
        HitResult hit = player.pick(RANGE, 1.0F, false);
        if (!(hit instanceof BlockHitResult blockHit) || hit.getType() != HitResult.Type.BLOCK) return;
        Level level = player.level();
        BlockPos pos = blockHit.getBlockPos().relative(blockHit.getDirection());
        if (BaseFireBlock.canBePlacedAt(level, pos, player.getDirection())) {
            level.setBlockAndUpdate(pos, BaseFireBlock.getState(level, pos));
        }
    }

    @Override
    public void deactivate() {
        ServerPlayer player = getPlayer();
        if (player != null) player.removeEffect(MobEffects.FIRE_RESISTANCE);
        super.deactivate();
    }
}
//?}