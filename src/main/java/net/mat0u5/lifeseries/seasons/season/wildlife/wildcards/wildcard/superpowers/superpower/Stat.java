package net.mat0u5.lifeseries.seasons.season.wildlife.wildcards.wildcard.superpowers.superpower;

//? if >= 26.1 {
import net.mat0u5.lifeseries.seasons.season.wildlife.wildcards.wildcard.superpowers.Superpower;
import net.mat0u5.lifeseries.seasons.season.wildlife.wildcards.wildcard.superpowers.Superpowers;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.mat0u5.lifeseries.utils.player.PlayerUtils;

public class Stat extends Superpower {
    public Stat(ServerPlayer player) {
        super(player);
    }

    @Override
    public Superpowers getSuperpower() {
        return Superpowers.STAT;
    }

    @Override
    public int getCooldownMillis() {
        return 0;
    }

    // Passive: the superpower key does nothing except say so
    @Override
    public KeyPressResult onKeyPressed() {
        ServerPlayer player = getPlayer();
        if (player != null) {
            PlayerUtils.displayMessageToPlayer(player, Component.literal("Stat is passive"), 40);
        }
        return KeyPressResult.ACTIVATED;
    }
}
//?}