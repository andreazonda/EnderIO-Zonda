package com.enderio.enderio.content.conduits.type.fluid;

import com.enderio.enderio.api.conduits.network.node.NodeData;
import com.enderio.enderio.api.conduits.network.node.NodeDataType;
import com.enderio.enderio.init.EIOConduitTypes;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.Direction;

import java.util.HashMap;
import java.util.Map;
import java.util.Objects;

/**
 * Stores round-robin indexes for this node.
 */
public final class FluidConduitNodeData implements NodeData {

    public static final MapCodec<FluidConduitNodeData> CODEC = RecordCodecBuilder
            .mapCodec(instance -> instance.group(Codec.unboundedMap(Direction.CODEC, Codec.INT)
                    .fieldOf("round_robin_indexes")
                    .forGetter(i -> i.roundRobinIndexes)).apply(instance, FluidConduitNodeData::new));

    public static final NodeDataType<FluidConduitNodeData> TYPE = new NodeDataType<>(FluidConduitNodeData.CODEC,
            FluidConduitNodeData::new);
    private final Map<Direction, Integer> roundRobinIndexes;

    public FluidConduitNodeData() {
        this(Map.of());
    }

    public FluidConduitNodeData(Map<Direction, Integer> roundRobinIndexes) {
        this.roundRobinIndexes = new HashMap<>(roundRobinIndexes);
    }

    @Override
    public NodeDataType<?> type() {
        return EIOConduitTypes.NodeData.FLUID.get();
    }

    public int getIndex(Direction side) {
        return roundRobinIndexes.getOrDefault(side, 0);
    }

    public void setIndex(Direction side, int index) {
        roundRobinIndexes.put(side, index);
    }

    @Override
    public boolean equals(Object o) {
        if (!(o instanceof FluidConduitNodeData other)) {
            return false;
        }
        return Objects.equals(roundRobinIndexes, other.roundRobinIndexes);
    }

    @Override
    public int hashCode() {
        return Objects.hashCode(roundRobinIndexes);
    }
}
