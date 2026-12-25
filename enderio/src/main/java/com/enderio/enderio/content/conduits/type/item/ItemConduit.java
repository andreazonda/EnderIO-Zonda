package com.enderio.enderio.content.conduits.type.item;

import com.enderio.core.common.util.TooltipUtil;
import com.enderio.enderio.api.EnderIOCapabilities;
import com.enderio.enderio.api.conduits.Conduit;
import com.enderio.enderio.api.conduits.ConduitCapabilityAccessor;
import com.enderio.enderio.api.conduits.ConduitType;
import com.enderio.enderio.api.conduits.bundle.ConduitBundle;
import com.enderio.enderio.api.conduits.bundle.SlotType;
import com.enderio.enderio.api.conduits.connection.ConduitBlockConnection;
import com.enderio.enderio.api.conduits.connection.config.ConnectionConfig;
import com.enderio.enderio.api.conduits.connection.path.ConnectionPathProperty;
import com.enderio.enderio.api.conduits.connection.path.ConnectionPathPropertyConsumer;
import com.enderio.enderio.api.conduits.connection.path.SpeedAndTickRatePair;
import com.enderio.enderio.api.conduits.network.node.ConduitNode;
import com.enderio.enderio.api.conduits.network.node.legacy.ConduitDataAccessor;
import com.enderio.enderio.api.io.RedstoneControl;
import com.enderio.enderio.config.conduits.ConduitsConfig;
import com.enderio.enderio.content.conduits.ConduitLang;
import com.enderio.enderio.content.conduits.probe.ConduitProbeInformation;
import com.enderio.enderio.content.conduits.upgrade.ExtractSpeedUpgradeItem;
import com.enderio.enderio.init.EIOConduitTypes;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.items.IItemHandler;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector2i;

import java.util.List;
import java.util.function.BiConsumer;
import java.util.function.Consumer;

public record ItemConduit(ResourceLocation texture, Component description, int transferRatePerCycle, int networkTickRate)
    implements Conduit<ItemConduit, ItemConduitConnectionConfig> {

    public static final int EXTRACT_FILTER_SLOT = 0;
    public static final int INSERT_FILTER_SLOT = 1;
    public static final int EXTRACT_UPGRADE_SLOT = 2;

    public static final MapCodec<ItemConduit> CODEC = RecordCodecBuilder.mapCodec(builder -> builder
        .group(ResourceLocation.CODEC.fieldOf("texture").forGetter(Conduit::texture),
            ComponentSerialization.CODEC.fieldOf("description").forGetter(Conduit::description),
            // Using optionals in order to support the old conduit format.
            Codec.INT.optionalFieldOf("transfer_rate", 4).forGetter(ItemConduit::transferRatePerCycle),
            Codec.intRange(1, 20).optionalFieldOf("ticks_per_cycle", 20).forGetter(ItemConduit::networkTickRate))
        .apply(builder, ItemConduit::new));

    public static final ConnectionPathProperty<SpeedAndTickRatePair> PATH_SPEED_AND_TICK_RATE = SpeedAndTickRatePair.minProperty(SpeedAndTickRatePair.ZERO);

    @Override
    public ConduitType<ItemConduit, ItemConduitConnectionConfig> type() {
        return EIOConduitTypes.ITEM.get();
    }

    @Override
    public boolean hasMenu() {
        return true;
    }

    @Override
    public boolean canReplaceConduit(ItemConduit otherConduit) {
        return compareTo(otherConduit) > 0;
    }

    @Override
    public boolean shouldCheckConnectionsOnNeighborChange() {
        return false;
    }

    @Override
    public boolean canConnectToConduit(ItemConduit other) {
        return ConduitsConfig.COMMON.CAN_MIX_ITEM_CONDUIT_TIERS.get();
    }

    @Override
    public void collectNodePathProperties(ConduitNode node, ConnectionPathPropertyConsumer consumer) {
        consumer.accept(PATH_SPEED_AND_TICK_RATE, new SpeedAndTickRatePair(transferRatePerCycle(), networkTickRate()));
    }

    @Override
    public void addToTooltip(Item.TooltipContext context, Consumer<Component> tooltipAdder,
            TooltipFlag tooltipFlag) {
        String calculatedTransferLimitFormatted = String.format("%,d",
                (int) Math.floor(transferRatePerCycle() * (20.0 / networkTickRate())));
        tooltipAdder.accept(
                TooltipUtil.styledWithArgs(ConduitLang.ITEM_EFFECTIVE_RATE_TOOLTIP, calculatedTransferLimitFormatted));

        if (tooltipFlag.hasShiftDown()) {
            String transferLimitFormatted = String.format("%,d", transferRatePerCycle());
            tooltipAdder.accept(TooltipUtil.styledWithArgs(ConduitLang.ITEM_RAW_RATE_TOOLTIP, transferLimitFormatted));
        }
    }

    @Override
    public boolean hasAdvancedTooltip() {
        return true;
    }

    @Override
    public boolean showDebugTooltip() {
        return true;
    }

    @Override
    public boolean canConnectToBlock(Level level, ConduitCapabilityAccessor capabilityAccessor, BlockPos conduitPos, Direction direction) {
        IItemHandler capability = capabilityAccessor.getSidedCapability(Capabilities.ItemHandler.BLOCK, direction);
        return capability != null;
    }

    @Override
    public ItemConduitConnectionConfig convertConnection(boolean isInsert, boolean isExtract, DyeColor inputChannel,
            DyeColor outputChannel, RedstoneControl redstoneControl, DyeColor redstoneChannel) {
        return new ItemConduitConnectionConfig(isInsert, inputChannel, isExtract, outputChannel, redstoneControl,
                redstoneChannel, false, false, 0);
    }

    @Override
    public void copyLegacyData(ConduitNode node, ConduitDataAccessor legacyDataAccessor,
            BiConsumer<Direction, ConnectionConfig> connectionConfigSetter) {
        var legacyData = legacyDataAccessor.getData(EIOConduitTypes.Data.ITEM.get());
        if (legacyData == null) {
            return;
        }

        // Copy connection config
        for (Direction side : Direction.values()) {
            if (node.isConnectedToBlock(side)) {
                var oldSideConfig = legacyData.get(side);
                var currentConfig = node.getConnectionConfig(side, ItemConduitConnectionConfig.TYPE);

                connectionConfigSetter.accept(side,
                        currentConfig.withIsRoundRobin(oldSideConfig.isRoundRobin)
                                .withIsSelfFeed(oldSideConfig.isSelfFeed)
                                .withPriority(oldSideConfig.priority));
            }
        }
    }

    @Override
    public int getInventorySize() {
        return 3;
    }

    @Override
    public boolean isItemValid(int slot, ItemStack stack) {
        if (slot == EXTRACT_UPGRADE_SLOT) {
            return ExtractSpeedUpgradeItem.isUpgrade(stack);
        }

        return stack.getCapability(EnderIOCapabilities.ITEM_FILTER) != null;
    }

    @Override
    public Vector2i getInventorySlotPosition(int slot) {
        return switch (slot) {
        case EXTRACT_FILTER_SLOT -> new Vector2i(113, 71);
        case INSERT_FILTER_SLOT -> new Vector2i(23, 71);
        case EXTRACT_UPGRADE_SLOT -> new Vector2i(131, 71);
        default -> throw new IndexOutOfBoundsException();
        };
    }

    @Override
    public int getIndexForLegacySlot(SlotType slotType) {
        return switch (slotType) {
        case FILTER_EXTRACT -> EXTRACT_FILTER_SLOT;
        case FILTER_INSERT -> INSERT_FILTER_SLOT;
        default -> -1;
        };
    }

    @Override
    public Component getSlotTooltip(int slot) {
        return switch (slot) {
            case EXTRACT_FILTER_SLOT -> ConduitLang.ITEM_FILTER_SLOT_TOOLTIP;
            case INSERT_FILTER_SLOT -> ConduitLang.ITEM_FILTER_SLOT_TOOLTIP;
            case EXTRACT_UPGRADE_SLOT -> ConduitLang.UPGRADE_SLOT_TOOLTIP;
            default -> Component.empty();
        };
    }

    @Override
    @Nullable
    public CompoundTag getExtraGuiData(ConduitBundle conduitBundle, ConduitNode node, Direction side) {
        if (!node.isConnectedToBlock(side)) {
            return null;
        }

        var config = node.getConnectionConfig(side, type().connectionConfigType());
        if (!config.extractRedstoneControl().isRedstoneSensitive()) {
            return null;
        }

        CompoundTag tag = new CompoundTag();
        tag.putBoolean("HasRedstoneSignal", node.hasRedstoneSignal(config.extractRedstoneChannel()));
        tag.putBoolean("HasRedstoneConduit", conduitBundle.hasConduitOfType(EIOConduitTypes.REDSTONE.get()));
        return tag;
    }

    @Override
    public int compareTo(@NotNull ItemConduit o) {
        double selfEffectiveSpeed = transferRatePerCycle() * (20.0 / networkTickRate());
        double otherEffectiveSpeed = o.transferRatePerCycle() * (20.0 / o.networkTickRate());

        if (selfEffectiveSpeed < otherEffectiveSpeed) {
            return -1;
        } else if (selfEffectiveSpeed > otherEffectiveSpeed) {
            return 1;
        }

        return 0;
    }

    @Override
    public void addConnectionProbeInformation(ServerLevel level, ConduitBlockConnection connection, ItemStack sample,
            Consumer<Component> consumer) {
        var network = connection.node().getNetwork();
        var config = connection.connectionConfig(ItemConduitConnectionConfig.TYPE);

        List<Component> targets = null;
        if (config.isExtract() && !config.canExtract(connection.node()::hasRedstoneSignal)) {
            consumer.accept(ConduitLang.PROBE_EXTRACTION_PAUSED);
        } else if (config.isExtract()) {
            targets = ItemConduitTicker.getTargets(network, connection, sample)
                    .stream()
                    .map(path -> ConduitProbeInformation.describe(level, path.end(),
                            path.end().connectionConfig(ItemConduitConnectionConfig.TYPE).priority(), path.length()))
                    .toList();
        }

        List<Component> sources = null;
        if (config.isInsert()) {
            sources = network.extractConnectionsFrom(connection)
                    .stream()
                    // Paths may be stored in either direction.
                    .map(path -> path.end().equals(connection) ? path.reverse() : path)
                    .filter(path -> path.end().node().isLoaded() && ItemConduitTicker.getTargets(network, path.end(), sample)
                            .stream()
                            .anyMatch(target -> target.end().equals(connection)))
                    .map(path -> ConduitProbeInformation.describe(level, path.end(), config.priority(), path.length()))
                    .toList();
        }

        ConduitProbeInformation.addTargets(consumer, sample.isEmpty() ? null : sample.getHoverName(), targets, sources);
    }
}
