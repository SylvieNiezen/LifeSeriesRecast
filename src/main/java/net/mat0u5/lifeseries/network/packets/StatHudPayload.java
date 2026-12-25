package net.mat0u5.lifeseries.network.packets;

//? if >= 26.1 {
import net.mat0u5.lifeseries.utils.other.IdentifierHelper;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.item.ItemStack;
import java.util.List;

public record StatHudPayload(String playerUUID, List<ItemStack> hotbar, float health, float maxHealth,
                             float saturation, long cooldownRemaining, int selectedSlot, int foodLevel) implements CustomPacketPayload {
    public static final CustomPacketPayload.Type<StatHudPayload> ID =
            new CustomPacketPayload.Type<>(IdentifierHelper.lifeseries("stat_hud"));
    public static final StreamCodec<RegistryFriendlyByteBuf, StatHudPayload> CODEC = StreamCodec.composite(
            ByteBufCodecs.STRING_UTF8, StatHudPayload::playerUUID,
            ItemStack.OPTIONAL_LIST_STREAM_CODEC, StatHudPayload::hotbar,
            ByteBufCodecs.FLOAT, StatHudPayload::health,
            ByteBufCodecs.FLOAT, StatHudPayload::maxHealth,
            ByteBufCodecs.FLOAT, StatHudPayload::saturation,
            ByteBufCodecs.VAR_LONG, StatHudPayload::cooldownRemaining,
            ByteBufCodecs.VAR_INT, StatHudPayload::selectedSlot,
            ByteBufCodecs.VAR_INT, StatHudPayload::foodLevel,
            StatHudPayload::new
    );

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return ID;
    }
}
//?}