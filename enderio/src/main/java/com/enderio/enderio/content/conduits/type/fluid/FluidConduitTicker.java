package com.enderio.enderio.content.conduits.type.fluid;

import com.enderio.enderio.api.EnderIOCapabilities;
import com.enderio.enderio.api.conduits.Conduit;
import com.enderio.enderio.api.conduits.connection.ConduitBlockConnection;
import com.enderio.enderio.api.conduits.connection.path.ConduitConnectionPath;
import com.enderio.enderio.api.conduits.network.ConduitNetwork;
import com.enderio.enderio.api.conduits.ticker.ConduitTickerBase;
import com.enderio.enderio.content.conduits.upgrade.ExtractSpeedUpgradeItem;
import com.enderio.enderio.init.EIOConduitTypes;
import com.google.common.collect.Maps;
import net.minecraft.core.Holder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.material.Fluid;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.FluidUtil;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;

import java.util.List;
import java.util.Map;
import java.util.Objects;

public class FluidConduitTicker extends ConduitTickerBase<FluidConduit> {

    public static final FluidConduitTicker INSTANCE = new FluidConduitTicker();

    private FluidConduitTicker() {
        super(EIOConduitTypes.FLUID::get);
    }

    @Override
    protected void tickNetwork(ServerLevel level, ConduitNetwork network, List<Holder<Conduit<?, ?>>> tickableConduits) {
        Map<ConduitConnectionPath, Integer> insertedPerPath = Maps.newHashMap();
        
        for (var channel : network.allChannels()) {
            for (var extractConnection : network.extractConnections(channel)) {
                var insertPaths = network.insertConnectionsFrom(extractConnection);
                if (insertPaths.isEmpty()) {
                    continue;
                }

                IFluidHandler extractHandler = extractConnection.getSidedCapability(Capabilities.FluidHandler.BLOCK);
                if (extractHandler == null) {
                    continue;
                }

                final var extractConduit = extractConnection.node().conduit(conduitType());
                final int tickRate = conduitType().getTickRate(extractConduit);
                final int conduitRate = extractConduit.value().transferRatePerTick();
                final int upgradedRate = ExtractSpeedUpgradeItem.getFluidPerTick(
                    extractConnection.inventory().getStackInSlot(FluidConduit.EXTRACT_UPGRADE_SLOT), conduitRate);
                final int fluidRate = upgradedRate * tickRate;

                // Upgrades raise the limits of the paths too, or they would do nothing with a single target.
                final int bonusRate = Math.max(0, upgradedRate - conduitRate);

                int remaining = fluidRate;

                for (int i = 0; i < extractHandler.getTanks() && remaining > 0; i++) {
                    if (extractHandler.getFluidInTank(i).isEmpty()) {
                        continue;
                    }

                    FluidStack fluid = extractHandler.getFluidInTank(i);
                    remaining = doFluidTransfer(fluid, remaining, extractConnection, insertPaths, insertedPerPath, tickRate, bonusRate);
                }
            }
        }
    }

    private int doFluidTransfer(FluidStack fluid, int maxTransfer, ConduitBlockConnection extractConnection,
        List<ConduitConnectionPath> insertPaths, Map<ConduitConnectionPath, Integer> insertedPerPath, int tickRate, int bonusRate) {
        var extractHandler = Objects
            .requireNonNull(extractConnection.getSidedCapability(Capabilities.FluidHandler.BLOCK));

        // Attempt to drain fluid from the target.
        FluidStack extractedFluid = extractHandler.drain(fluid.copyWithAmount(maxTransfer),
            IFluidHandler.FluidAction.SIMULATE);
        if (extractedFluid.isEmpty()) {
            return maxTransfer;
        }

        // Test the extracted fluid against the target
        var extractFilter = extractConnection.inventory()
            .getStackInSlot(FluidConduit.EXTRACT_FILTER_SLOT)
            .getCapability(EnderIOCapabilities.FLUID_FILTER);

        if (extractFilter != null) {
            extractedFluid = extractFilter.test(extractHandler, extractedFluid);
            if (extractedFluid.isEmpty()) {
                return maxTransfer;
            }
        }

        // Get node data for round robin index and connection config
        var nodeData = extractConnection.node().getOrCreateNodeData(EIOConduitTypes.NodeData.FLUID.get());
        var connectionConfig = extractConnection.connectionConfig(EIOConduitTypes.ConnectionTypes.FLUID.get());

        int startingIndex = 0;
        if (connectionConfig.isRoundRobin()) {
            startingIndex = nodeData.getIndex(extractConnection.connectionSide()) % insertPaths.size();
        }

        // Insert into any available blocks
        for (int i = startingIndex; i < startingIndex + insertPaths.size(); i++) {
            int insertIndex = i % insertPaths.size();
            var insertPath = insertPaths.get(insertIndex);
            var insertConnection = insertPath.end();

            // Prevent self-feeding
            if (isForbiddenSelfFeed(extractConnection, insertConnection)) {
                continue;
            }

            final int maxInsertSpeed = (insertPath.property(FluidConduit.PATH_MAX_TRANSFER_RATE) + bonusRate) * tickRate;

            // Calculate remaining 'speed' for this path
            int remaining = maxInsertSpeed - insertedPerPath.getOrDefault(insertPath, 0);
            if (remaining <= 0) {
                continue;
            }

            IFluidHandler insertHandler = insertConnection.getSidedCapability(Capabilities.FluidHandler.BLOCK);
            if (insertHandler == null) {
                continue;
            }

            var fluidToInsert = extractedFluid.copy();

            // Limit to path's max speed
            fluidToInsert.setAmount(Math.min(fluidToInsert.getAmount(), Math.min(remaining, maxTransfer)));

            // Test fluid against insert filter.
            var insertFilter = insertConnection.inventory()
                .getStackInSlot(FluidConduit.INSERT_FILTER_SLOT)
                .getCapability(EnderIOCapabilities.FLUID_FILTER);

            if (insertFilter != null) {
                fluidToInsert = insertFilter.test(insertHandler, fluidToInsert);
                if (fluidToInsert.isEmpty()) {
                    continue;
                }
            }

            // Attempt to transfer fluid.
            FluidStack transferredFluid = FluidUtil.tryFluidTransfer(insertHandler, extractHandler, fluidToInsert,
                true);

            // Deduct the transferred fluid from our maximum transfer.
            maxTransfer -= transferredFluid.getAmount();

            // Store the amount transferred in this path
            insertedPerPath.compute(insertPath, (k, v) -> v == null ? transferredFluid.getAmount() : v + transferredFluid.getAmount());

            if (connectionConfig.isRoundRobin() && !transferredFluid.isEmpty()) {
                nodeData.setIndex(extractConnection.connectionSide(), insertIndex + 1);
            }

            if (maxTransfer <= 0) {
                break;
            }
        }

        return maxTransfer;
    }

    /**
     * Find where a fluid would be sent.
     *
     * @param fluid the fluid to test, or an empty stack to get the targets for any fluid.
     * @return the possible targets, starting with the preferred target.
     */
    static List<ConduitConnectionPath> getTargets(ConduitNetwork network, ConduitBlockConnection extractConnection, FluidStack fluid) {
        var paths = network.insertConnectionsFrom(extractConnection)
            .stream()
            .filter(path -> path.end().node().isLoaded() && !isForbiddenSelfFeed(extractConnection, path.end()))
            .toList();
        if (fluid.isEmpty()) {
            return paths;
        }

        var extractFilter = extractConnection.inventory()
            .getStackInSlot(FluidConduit.EXTRACT_FILTER_SLOT)
            .getCapability(EnderIOCapabilities.FLUID_FILTER);
        var extractHandler = extractConnection.getSidedCapability(Capabilities.FluidHandler.BLOCK);
        if (extractFilter != null && (extractHandler == null || extractFilter.test(extractHandler, fluid).isEmpty())) {
            return List.of();
        }

        return paths.stream().filter(path -> canInsert(path.end(), fluid)).toList();
    }

    private static boolean canInsert(ConduitBlockConnection connection, FluidStack fluid) {
        var target = connection.getSidedCapability(Capabilities.FluidHandler.BLOCK);
        if (target == null) {
            return false;
        }

        var filter = connection.inventory()
            .getStackInSlot(FluidConduit.INSERT_FILTER_SLOT)
            .getCapability(EnderIOCapabilities.FLUID_FILTER);
        if (filter != null && filter.test(target, fluid).isEmpty()) {
            return false;
        }

        // Full tanks still count, as they may have space later.
        for (int i = 0; i < target.getTanks(); i++) {
            var stored = target.getFluidInTank(i);
            if (target.isFluidValid(i, fluid) && (stored.isEmpty() || FluidStack.isSameFluidSameComponents(stored, fluid))) {
                return true;
            }
        }

        return false;
    }

    private static boolean isForbiddenSelfFeed(ConduitBlockConnection extractConnection, ConduitBlockConnection insertConnection) {
        return extractConnection.equals(insertConnection)
            && !extractConnection.connectionConfig(EIOConduitTypes.ConnectionTypes.FLUID.get()).isSelfFeed();
    }
}
