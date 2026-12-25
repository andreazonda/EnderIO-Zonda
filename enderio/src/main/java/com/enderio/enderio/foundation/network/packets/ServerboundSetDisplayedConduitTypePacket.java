package com.enderio.enderio.foundation.network.packets;

import com.enderio.enderio.EnderIO;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

import java.util.Optional;

public record ServerboundSetDisplayedConduitTypePacket(Optional<ResourceLocation> conduitType) implements CustomPacketPayload {

    public static final Type<ServerboundSetDisplayedConduitTypePacket> TYPE = new Type<>(EnderIO.rl("set_displayed_conduit_type"));

    public static final StreamCodec<ByteBuf, ServerboundSetDisplayedConduitTypePacket> STREAM_CODEC = ResourceLocation.STREAM_CODEC
        .apply(ByteBufCodecs::optional)
        .map(ServerboundSetDisplayedConduitTypePacket::new, ServerboundSetDisplayedConduitTypePacket::conduitType);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
