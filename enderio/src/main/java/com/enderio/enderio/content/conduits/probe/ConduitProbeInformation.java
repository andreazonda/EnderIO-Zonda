package com.enderio.enderio.content.conduits.probe;

import com.enderio.core.common.util.TooltipUtil;
import com.enderio.enderio.api.conduits.Conduit;
import com.enderio.enderio.api.conduits.bundle.ConduitBundle;
import com.enderio.enderio.api.conduits.connection.ConduitBlockConnection;
import com.enderio.enderio.api.conduits.connection.ConnectionStatus;
import com.enderio.enderio.api.conduits.network.node.ConduitNode;
import com.enderio.enderio.content.conduits.ConduitLang;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.function.Consumer;

/**
 * Collects the text shown when probing a conduit.
 */
public final class ConduitProbeInformation {

    private ConduitProbeInformation() {
    }

    /**
     * @param side   the side of the connection to describe, or null for all connections.
     * @param sample when not empty, only describe how this item (or the fluid it contains) is moved.
     */
    public static List<Component> collect(ServerLevel level, ConduitBundle bundle, Holder<Conduit<?, ?>> conduit,
            @Nullable Direction side, ItemStack sample) {
        List<Component> lines = new ArrayList<>();
        var name = conduit.value().description();
        var node = bundle.getConduitNode(conduit);
        var network = node.getNetwork();
        network.ensureCachesReady();

        var sides = Arrays.stream(Direction.values())
                .filter(s -> bundle.getConnectionStatus(conduit, s) == ConnectionStatus.CONNECTED_BLOCK)
                .toList();
        if (side != null && sides.contains(side)) {
            sides = List.of(side);
        }

        if (sides.isEmpty()) {
            lines.add(title(ConduitLang.PROBE_NO_CONNECTIONS, name));
        }

        for (var connectedSide : sides) {
            var connection = new ConduitBlockConnection(node, connectedSide);
            lines.add(title(ConduitLang.PROBE_CONNECTED_TO, name, blockName(level, connection.connectedBlockPos())));
            conduit.value().addConnectionProbeInformation(level, connection, sample, lines::add);
        }

        lines.add(TooltipUtil.withArgs(ConduitLang.PROBE_NETWORK, network.nodeCount(), network.blockConnections().size()));
        if (!network.nodes().stream().allMatch(ConduitNode::isLoaded)) {
            lines.add(ConduitLang.PROBE_NETWORK_PARTIALLY_LOADED.copy().withStyle(ChatFormatting.YELLOW));
        }

        conduit.value().addNetworkProbeInformation(level, node, lines::add);
        return lines;
    }

    /**
     * Add the lines for the blocks that a connection exchanges resources with.
     *
     * @param sampleName the name of the resource the blocks were filtered by, or null if there was none.
     * @param targets    where resources are sent, or null if this connection does not extract.
     * @param sources    where resources come from, or null if this connection does not insert.
     */
    public static void addTargets(Consumer<Component> consumer, @Nullable Component sampleName,
            @Nullable List<Component> targets, @Nullable List<Component> sources) {
        if (targets != null) {
            if (targets.isEmpty()) {
                consumer.accept(ConduitLang.PROBE_NO_TARGETS);
            } else {
                consumer.accept(sampleName == null ? ConduitLang.PROBE_INSERTS_INTO
                        : TooltipUtil.withArgs(ConduitLang.PROBE_SAMPLE_INSERTS_INTO, sampleName));
                targets.forEach(consumer);
            }
        }

        if (sources == null || sources.isEmpty()) {
            consumer.accept(ConduitLang.PROBE_NO_SOURCES);
        } else {
            consumer.accept(sampleName == null ? ConduitLang.PROBE_RECEIVES_FROM
                    : TooltipUtil.withArgs(ConduitLang.PROBE_SAMPLE_RECEIVES_FROM, sampleName));
            sources.forEach(consumer);
        }
    }

    public static Component describe(ServerLevel level, ConduitBlockConnection connection, int priority, int distance) {
        var pos = connection.connectedBlockPos();
        return TooltipUtil.withArgs(ConduitLang.PROBE_TARGET, blockName(level, pos), pos.toShortString(), priority, distance)
                .withStyle(ChatFormatting.GRAY);
    }

    private static Component title(MutableComponent text, Object... args) {
        return TooltipUtil.withArgs(text, args).withStyle(ChatFormatting.AQUA);
    }

    private static Component blockName(ServerLevel level, BlockPos pos) {
        return level.isLoaded(pos) ? level.getBlockState(pos).getBlock().getName() : Component.literal("?");
    }
}
