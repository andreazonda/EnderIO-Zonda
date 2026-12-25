package com.enderio.enderio.content.conduits.type.fluid;

import com.enderio.enderio.api.conduits.ConduitRedstoneSignalAware;
import com.enderio.enderio.api.conduits.connection.config.ConnectionConfig;
import com.enderio.enderio.api.conduits.connection.config.ConnectionConfigType;
import com.enderio.enderio.api.conduits.connection.config.IOConnectionConfig;
import com.enderio.enderio.api.conduits.connection.config.RedstoneSensitiveConnectionConfig;
import com.enderio.enderio.api.io.RedstoneControl;
import com.enderio.enderio.api.network.MassiveStreamCodec;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.DyeColor;

import java.util.List;

public record FluidConduitConnectionConfig(boolean isInsert, DyeColor insertChannel, boolean isExtract,
        DyeColor extractChannel, RedstoneControl extractRedstoneControl, DyeColor extractRedstoneChannel, int insertPriority,
        boolean isRoundRobin, boolean isSelfFeed)
        implements IOConnectionConfig, RedstoneSensitiveConnectionConfig {

    public static final FluidConduitConnectionConfig DEFAULT = new FluidConduitConnectionConfig(false, DyeColor.GREEN, true,
            DyeColor.GREEN, RedstoneControl.NEVER_ACTIVE, DyeColor.RED, 0, false, false);

    public static final MapCodec<FluidConduitConnectionConfig> CODEC = RecordCodecBuilder.mapCodec(instance -> instance
            .group(Codec.BOOL.fieldOf("is_insert").forGetter(FluidConduitConnectionConfig::isInsert),
                    DyeColor.CODEC.fieldOf("insert_channel").forGetter(FluidConduitConnectionConfig::insertChannel),
                    Codec.BOOL.fieldOf("is_extract").forGetter(FluidConduitConnectionConfig::isExtract),
                    DyeColor.CODEC.fieldOf("extract_channel").forGetter(FluidConduitConnectionConfig::extractChannel),
                    RedstoneControl.CODEC.fieldOf("extract_redstone_control")
                            .forGetter(FluidConduitConnectionConfig::extractRedstoneControl),
                    DyeColor.CODEC.fieldOf("extract_redstone_channel")
                            .forGetter(FluidConduitConnectionConfig::extractRedstoneChannel),
                    Codec.INT.optionalFieldOf("insert_priority", 0)
                            .forGetter(FluidConduitConnectionConfig::insertPriority),
                    Codec.BOOL.optionalFieldOf("is_round_robin", false)
                            .forGetter(FluidConduitConnectionConfig::isRoundRobin),
                    Codec.BOOL.optionalFieldOf("is_self_feed", false)
                            .forGetter(FluidConduitConnectionConfig::isSelfFeed))
            .apply(instance, FluidConduitConnectionConfig::new));

    // @formatter:off
    public static final StreamCodec<ByteBuf, FluidConduitConnectionConfig> STREAM_CODEC = MassiveStreamCodec.composite(
        ByteBufCodecs.BOOL,
        FluidConduitConnectionConfig::isInsert,
        DyeColor.STREAM_CODEC,
        FluidConduitConnectionConfig::insertChannel,
        ByteBufCodecs.BOOL,
        FluidConduitConnectionConfig::isExtract,
        DyeColor.STREAM_CODEC,
        FluidConduitConnectionConfig::extractChannel,
        RedstoneControl.STREAM_CODEC,
        FluidConduitConnectionConfig::extractRedstoneControl,
        DyeColor.STREAM_CODEC,
        FluidConduitConnectionConfig::extractRedstoneChannel,
        ByteBufCodecs.INT,
        FluidConduitConnectionConfig::insertPriority,
        ByteBufCodecs.BOOL,
        FluidConduitConnectionConfig::isRoundRobin,
        ByteBufCodecs.BOOL,
        FluidConduitConnectionConfig::isSelfFeed,
        FluidConduitConnectionConfig::new);
    // @formatter:on

    public static final ConnectionConfigType<FluidConduitConnectionConfig> TYPE = new ConnectionConfigType<>(CODEC,
            STREAM_CODEC.cast(), () -> DEFAULT);

    @Override
    public ConnectionConfig reconnected() {
        return new FluidConduitConnectionConfig(DEFAULT.isInsert, insertChannel, DEFAULT.isExtract, extractChannel,
                extractRedstoneControl, extractRedstoneChannel, insertPriority, isRoundRobin, isSelfFeed);
    }

    @Override
    public ConnectionConfig disconnected() {
        return new FluidConduitConnectionConfig(false, insertChannel, false, extractChannel, extractRedstoneControl,
                extractRedstoneChannel, insertPriority, isRoundRobin, isSelfFeed);
    }

    @Override
    public boolean canInsert(ConduitRedstoneSignalAware signalAware) {
        // TODO: insertRedstoneControl
        return isInsert();
    }

    @Override
    public boolean canExtract(ConduitRedstoneSignalAware signalAware) {
        if (!isExtract()) {
            return false;
        }

        if (extractRedstoneControl.isRedstoneSensitive()) {
            return extractRedstoneControl.isActive(signalAware.hasRedstoneSignal(extractRedstoneChannel));
        } else {
            return extractRedstoneControl == RedstoneControl.ALWAYS_ACTIVE;
        }
    }

    @Override
    public List<DyeColor> getRedstoneSignalColors() {
        if (extractRedstoneControl.isRedstoneSensitive()) {
            return List.of(extractRedstoneChannel);
        }

        return List.of();
    }

    public FluidConduitConnectionConfig withIsInsert(boolean isInsert) {
        return new FluidConduitConnectionConfig(isInsert, insertChannel, isExtract, extractChannel,
                extractRedstoneControl, extractRedstoneChannel, insertPriority, isRoundRobin, isSelfFeed);
    }

    public FluidConduitConnectionConfig withInsertChannel(DyeColor insertChannel) {
        return new FluidConduitConnectionConfig(isInsert, insertChannel, isExtract, extractChannel,
                extractRedstoneControl, extractRedstoneChannel, insertPriority, isRoundRobin, isSelfFeed);
    }

    public FluidConduitConnectionConfig withIsExtract(boolean isExtract) {
        return new FluidConduitConnectionConfig(isInsert, insertChannel, isExtract, extractChannel,
                extractRedstoneControl, extractRedstoneChannel, insertPriority, isRoundRobin, isSelfFeed);
    }

    public FluidConduitConnectionConfig withExtractChannel(DyeColor extractChannel) {
        return new FluidConduitConnectionConfig(isInsert, insertChannel, isExtract, extractChannel,
                extractRedstoneControl, extractRedstoneChannel, insertPriority, isRoundRobin, isSelfFeed);
    }

    public FluidConduitConnectionConfig withExtractRedstoneControl(RedstoneControl extractRedstoneControl) {
        return new FluidConduitConnectionConfig(isInsert, insertChannel, isExtract, extractChannel,
                extractRedstoneControl, extractRedstoneChannel, insertPriority, isRoundRobin, isSelfFeed);
    }

    public FluidConduitConnectionConfig withExtractRedstoneChannel(DyeColor extractRedstoneChannel) {
        return new FluidConduitConnectionConfig(isInsert, insertChannel, isExtract, extractChannel,
                extractRedstoneControl, extractRedstoneChannel, insertPriority, isRoundRobin, isSelfFeed);
    }

    public FluidConduitConnectionConfig withPriority(int priority) {
        return new FluidConduitConnectionConfig(isInsert, insertChannel, isExtract, extractChannel,
                extractRedstoneControl, extractRedstoneChannel, Math.min(9999, Math.max(-9999, priority)),
                isRoundRobin, isSelfFeed);
    }

    public FluidConduitConnectionConfig withIsRoundRobin(boolean isRoundRobin) {
        return new FluidConduitConnectionConfig(isInsert, insertChannel, isExtract, extractChannel,
                extractRedstoneControl, extractRedstoneChannel, insertPriority, isRoundRobin, isSelfFeed);
    }

    public FluidConduitConnectionConfig withIsSelfFeed(boolean isSelfFeed) {
        return new FluidConduitConnectionConfig(isInsert, insertChannel, isExtract, extractChannel,
                extractRedstoneControl, extractRedstoneChannel, insertPriority, isRoundRobin, isSelfFeed);
    }

    @Override
    public ConnectionConfigType<FluidConduitConnectionConfig> type() {
        return TYPE;
    }
}
