package com.enderio.enderio.content.conduits.type.item;

import com.enderio.enderio.api.EnderIOCapabilities;
import com.enderio.enderio.api.conduits.Conduit;
import com.enderio.enderio.api.conduits.ConduitType;
import com.enderio.enderio.api.conduits.connection.ConduitBlockConnection;
import com.enderio.enderio.api.conduits.connection.path.ConduitConnectionPath;
import com.enderio.enderio.api.conduits.network.ConduitNetwork;
import com.enderio.enderio.api.conduits.ticker.ConduitTickerBase;
import com.enderio.enderio.api.filter.ItemFilter;
import com.enderio.enderio.api.filter.ItemFilterContext;
import com.enderio.enderio.api.filter.ItemFilterDirection;
import com.enderio.enderio.content.conduits.upgrade.ExtractSpeedUpgradeItem;
import com.enderio.enderio.init.EIOConduitTypes;
import com.google.common.collect.Maps;
import com.mojang.logging.LogUtils;
import net.minecraft.core.Holder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemHandlerHelper;
import org.jetbrains.annotations.Nullable;
import org.slf4j.Logger;

import java.util.List;
import java.util.Map;

public class ItemConduitTicker extends ConduitTickerBase<ItemConduit> {

    public static final ItemConduitTicker INSTANCE = new ItemConduitTicker();

    private ItemConduitTicker() {
        super(EIOConduitTypes.ITEM::get);
    }

    @Override
    protected void tickNetwork(ServerLevel level, ConduitNetwork network, List<Holder<Conduit<?, ?>>> tickableConduits) {
        Map<ConduitConnectionPath, Integer> insertedPerPath = Maps.newHashMap();

        for (var channel : network.allChannels()) {
            tickChannel(network, tickableConduits, insertedPerPath, channel);
        }
    }

    private void tickChannel(ConduitNetwork network, List<Holder<Conduit<?, ?>>> tickableConduits, Map<ConduitConnectionPath, Integer> insertedPerPath, DyeColor channel) {
        toNextExtract: for (var extractConnection : network.extractConnections(channel)) {
            var insertPaths = network.insertConnectionsFrom(extractConnection);
            if (insertPaths.isEmpty()) {
                continue;
            }

            var extractConduit = extractConnection.node().conduit(conduitType());

            // If this conduit isn't allowed to tick, skip it.
            if (!tickableConduits.contains(extractConduit)) {
                continue;
            }

            // Get extract handler from the connection.
            IItemHandler extractHandler = extractConnection.getSidedCapability(Capabilities.ItemHandler.BLOCK);
            if (extractHandler == null) {
                continue;
            }

            // Get node data for round robin index and connection config
            var nodeData = extractConnection.node().getOrCreateNodeData(EIOConduitTypes.NodeData.ITEM.get());
            var connectionConfig = extractConnection.connectionConfig(EIOConduitTypes.ConnectionTypes.ITEM.get());

            // Get extraction filter
            var extractFilter = extractConnection.inventory()
                .getStackInSlot(ItemConduit.EXTRACT_FILTER_SLOT)
                .getCapability(EnderIOCapabilities.ITEM_FILTER);

            int extracted = 0;
            int conduitSpeed = extractConduit.value().transferRatePerCycle();
            int speed = ExtractSpeedUpgradeItem.getItemsPerCycle(
                extractConnection.inventory().getStackInSlot(ItemConduit.EXTRACT_UPGRADE_SLOT), conduitSpeed,
                extractConduit.value().networkTickRate());

            // Upgrades raise the limits of the paths too, or they would do nothing with a single target.
            int bonusSpeed = Math.max(0, speed - conduitSpeed);

            var stickyPaths = getStickyPaths(extractConnection, insertPaths);

            nextItem: for (int i = 0; i < extractHandler.getSlots(); i++) {
                ItemStack extractedItem = extractHandler.extractItem(i, speed - extracted, true);
                if (extractedItem.isEmpty()) {
                    continue;
                }

                // Ensure we cap the stack to its max size, even if the parent handler doesn't respect it.
                int extractedItemMaxStack = extractedItem.getMaxStackSize();
                if (extractedItem.getCount() > extractedItemMaxStack) {
                    extractedItem.setCount(extractedItemMaxStack);
                }

                if (extractFilter != null) {
                    extractedItem = extractFilter.test(extractedItem, new ItemFilterContext(extractHandler, ItemFilterDirection.EXTRACT));
                    if (extractedItem.isEmpty()) {
                        continue;
                    }
                }

                boolean isClaimed = isClaimedByStickyFilter(stickyPaths, extractedItem);

                int startingIndex = 0;
                if (connectionConfig.isRoundRobin()) {
                    startingIndex = nodeData.getIndex(extractConnection.connectionSide());
                    if (insertPaths.size() <= startingIndex) {
                        startingIndex = 0;
                    }
                }

                for (int j = startingIndex; j < startingIndex + insertPaths.size(); j++) {
                    int senderIndex = j % insertPaths.size();
                    var insertPath = insertPaths.get(senderIndex);
                    var insertConnection = insertPath.end();

                    // Items claimed by a sticky filter may only go to targets with one.
                    if (isClaimed && !stickyPaths.contains(insertPath)) {
                        continue;
                    }

                    // Get the adjusted speed (as some conduits tick at differing speeds)
                    var pathSpeedAndTickRate = insertPath.property(ItemConduit.PATH_SPEED_AND_TICK_RATE);
                    final int maxSpeed = pathSpeedAndTickRate.getAdjustedSpeed(extractConduit.value().networkTickRate()) + bonusSpeed;

                    // Calculate remaining 'speed' for this path
                    int remaining = maxSpeed - insertedPerPath.getOrDefault(insertPath, 0);
                    if (remaining <= 0) {
                        continue;
                    }

                    var insertHandler = insertConnection.getSidedCapability(Capabilities.ItemHandler.BLOCK);
                    if (insertHandler == null) {
                        continue;
                    }

                    // Prevent self-feeding
                    if (isForbiddenSelfFeed(extractConnection, insertConnection)) {
                        continue;
                    }

                    // Copy the stack so we can modify the count (if the path limit is reached) and to ensure extractedItem isn't modified by
                    // item handler implementations (Create Chute for example)
                    ItemStack itemToInsert = extractedItem.copy();

                    // Limit to path's max speed
                    if (itemToInsert.getCount() > remaining) {
                        itemToInsert.setCount(remaining);
                    }

                    var insertFilter = getInsertFilter(insertConnection);

                    if (insertFilter != null) {
                        itemToInsert = insertFilter.test(itemToInsert, new ItemFilterContext(insertConnection.getSidedCapability(Capabilities.ItemHandler.BLOCK),
                            ItemFilterDirection.INSERT));
                        if (itemToInsert.isEmpty()) {
                            continue;
                        }
                    }

                    ItemStack notInserted = ItemHandlerHelper.insertItem(insertHandler, itemToInsert, false);
                    int successfullyInserted = itemToInsert.getCount() - notInserted.getCount();

                    if (successfullyInserted > 0) {
                        extracted += successfullyInserted;
                        extractHandler.extractItem(i, successfullyInserted, false);

                        // Track how much was inserted through this path.
                        insertedPerPath.compute(insertPath, (k, v) -> v == null ? successfullyInserted : v + successfullyInserted);

                        if (connectionConfig.isRoundRobin()) {
                            nodeData.setIndex(extractConnection.connectionSide(), senderIndex + 1);
                        }

                        if (extracted >= speed || isEmpty(extractHandler, i + 1)) {
                            continue toNextExtract;
                        } else {
                            continue nextItem;
                        }
                    }
                }
            }
        }
    }

    @Nullable
    private static ItemFilter getInsertFilter(ConduitBlockConnection connection) {
        return connection.inventory()
            .getStackInSlot(ItemConduit.INSERT_FILTER_SLOT)
            .getCapability(EnderIOCapabilities.ITEM_FILTER);
    }

    private static boolean isForbiddenSelfFeed(ConduitBlockConnection extractConnection, ConduitBlockConnection insertConnection) {
        return extractConnection.equals(insertConnection)
            && !extractConnection.connectionConfig(EIOConduitTypes.ConnectionTypes.ITEM.get()).isSelfFeed();
    }

    /**
     * Find where an item would be sent.
     *
     * @param stack the item to test, or an empty stack to get the targets for any item.
     * @return the possible targets, starting with the preferred target.
     */
    static List<ConduitConnectionPath> getTargets(ConduitNetwork network, ConduitBlockConnection extractConnection, ItemStack stack) {
        var paths = network.insertConnectionsFrom(extractConnection)
            .stream()
            .filter(path -> path.end().node().isLoaded() && !isForbiddenSelfFeed(extractConnection, path.end()))
            .toList();
        if (stack.isEmpty()) {
            return paths;
        }

        var extractFilter = extractConnection.inventory()
            .getStackInSlot(ItemConduit.EXTRACT_FILTER_SLOT)
            .getCapability(EnderIOCapabilities.ITEM_FILTER);
        var extractHandler = extractConnection.getSidedCapability(Capabilities.ItemHandler.BLOCK);
        if (extractFilter != null && (extractHandler == null
            || extractFilter.test(stack, new ItemFilterContext(extractHandler, ItemFilterDirection.EXTRACT)).isEmpty())) {
            return List.of();
        }

        var matchingPaths = paths.stream().filter(path -> passesInsertFilter(path.end(), stack)).toList();
        var stickyPaths = getStickyPaths(extractConnection, matchingPaths);
        return stickyPaths.isEmpty() ? matchingPaths : stickyPaths;
    }

    private static boolean passesInsertFilter(ConduitBlockConnection connection, ItemStack stack) {
        var target = connection.getSidedCapability(Capabilities.ItemHandler.BLOCK);
        var filter = getInsertFilter(connection);
        return target != null
            && (filter == null || !filter.test(stack, new ItemFilterContext(target, ItemFilterDirection.INSERT)).isEmpty());
    }

    private static List<ConduitConnectionPath> getStickyPaths(ConduitBlockConnection extractConnection,
        List<ConduitConnectionPath> insertPaths) {
        return insertPaths.stream().filter(path -> {
            if (isForbiddenSelfFeed(extractConnection, path.end())) {
                return false;
            }

            var filter = getInsertFilter(path.end());
            return filter != null && filter.isSticky();
        }).toList();
    }

    private static boolean isClaimedByStickyFilter(List<ConduitConnectionPath> stickyPaths, ItemStack stack) {
        for (var path : stickyPaths) {
            if (passesInsertFilter(path.end(), stack)) {
                return true;
            }
        }

        return false;
    }

    // TODO: is this necessary?
    private boolean isEmpty(IItemHandler itemHandler, int afterIndex) {
        for (var i = afterIndex; i < itemHandler.getSlots(); i++) {
            if (!itemHandler.getStackInSlot(i).isEmpty()) {
                return false;
            }
        }

        return true;
    }
}
