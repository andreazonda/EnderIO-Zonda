package com.enderio.enderio.gametests.conduits;

import com.enderio.enderio.api.conduits.Conduit;
import com.enderio.enderio.api.conduits.connection.config.ConnectionConfig;
import com.enderio.enderio.api.io.RedstoneControl;
import com.enderio.enderio.content.conduits.type.fluid.FluidConduit;
import com.enderio.enderio.content.conduits.type.fluid.FluidConduitConnectionConfig;
import com.enderio.enderio.content.conduits.type.item.ItemConduit;
import com.enderio.enderio.content.conduits.type.item.ItemConduitConnectionConfig;
import com.enderio.enderio.content.filters.item.general.DamageFilterMode;
import com.enderio.enderio.content.filters.item.general.EnderItemFilter;
import com.enderio.enderio.init.EIOBlocks;
import com.enderio.enderio.init.EIOConduits;
import com.enderio.enderio.init.EIODataComponents;
import com.enderio.enderio.init.EIOItems;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.testframework.DynamicTest;
import net.neoforged.testframework.annotation.ForEachTest;
import net.neoforged.testframework.annotation.TestHolder;
import net.neoforged.testframework.gametest.StructureTemplateBuilder;

import java.util.List;
import java.util.function.Supplier;

/**
 * Tests for conduit features that existed in 1.12.2.
 *
 * <p>Every test uses the same layout: a conduit line at x = 1, extracting from the block at (2, 1, 0).
 * It inserts into the blocks at (2, 1, 2), which is the closest, and (0, 1, 2).
 */
@ForEachTest(groups = "conduit.parity")
public class ConduitParityTests {

    static final ItemConduitConnectionConfig ITEM_EXTRACT = ItemConduitConnectionConfig.DEFAULT
        .withExtractRedstoneControl(RedstoneControl.ALWAYS_ACTIVE);
    static final ItemConduitConnectionConfig ITEM_INSERT = ItemConduitConnectionConfig.DEFAULT.withIsExtract(false).withIsInsert(true);

    static final FluidConduitConnectionConfig FLUID_EXTRACT = FluidConduitConnectionConfig.DEFAULT
        .withExtractRedstoneControl(RedstoneControl.ALWAYS_ACTIVE);
    static final FluidConduitConnectionConfig FLUID_INSERT = FluidConduitConnectionConfig.DEFAULT.withIsExtract(false).withIsInsert(true);

    @GameTest
    @TestHolder(description = "Items matching a sticky filter only go there, even if other targets are closer or have a higher priority.")
    public static void stickyFilterClaimsMatchingItems(final DynamicTest test) {
        registerLayout(test, () -> Blocks.CHEST);

        test.onGameTest(ConduitGameTestHelper.class, helper -> {
            var conduit = helper.getConduit(EIOConduits.ITEM);
            final int tickRate = conduit.value().type().getTickRate(conduit);

            helper.startSequence()
                .thenExecute(() -> {
                    connect(helper, conduit, ITEM_EXTRACT, ITEM_INSERT.withPriority(5), ITEM_INSERT);
                    setSlot(helper, conduit, 2, Direction.WEST, ItemConduit.INSERT_FILTER_SLOT, stickyFilter(Items.COBBLESTONE));
                    helper.insertIntoContainer(2, 1, 0, Items.COBBLESTONE, 5);
                    helper.insertIntoContainer(2, 1, 0, Items.DIRT, 5);
                })
                .thenExecuteAfter(tickRate * 3, () -> {
                    helper.assertContainerHasExactly(0, 1, 2, Items.COBBLESTONE, 5);
                    helper.assertContainerHasExactly(0, 1, 2, Items.DIRT, 0);
                    helper.assertContainerHasExactly(2, 1, 2, Items.DIRT, 5);
                })
                .thenSucceed();
        });
    }

    @GameTest
    @TestHolder(description = "A sticky filter on the connection that items are extracted from does not hold them back.")
    public static void stickyFilterOnTheSourceIsIgnored(final DynamicTest test) {
        registerLayout(test, () -> Blocks.CHEST);

        test.onGameTest(ConduitGameTestHelper.class, helper -> {
            var conduit = helper.getConduit(EIOConduits.ITEM);
            final int tickRate = conduit.value().type().getTickRate(conduit);

            helper.startSequence()
                .thenExecute(() -> {
                    connect(helper, conduit, ITEM_EXTRACT.withIsInsert(true), ITEM_INSERT, ITEM_INSERT);
                    setSlot(helper, conduit, 0, Direction.EAST, ItemConduit.INSERT_FILTER_SLOT, stickyFilter(Items.COBBLESTONE));
                    helper.insertIntoContainer(2, 1, 0, Items.COBBLESTONE, 5);
                })
                .thenExecuteAfter(tickRate * 3, () -> helper.assertContainerHasExactly(2, 1, 2, Items.COBBLESTONE, 5))
                .thenSucceed();
        });
    }

    @GameTest
    @TestHolder(description = "Items matching a sticky filter wait for space instead of going to another target.")
    public static void stickyFilterHoldsItemsWhenFull(final DynamicTest test) {
        registerLayout(test, () -> Blocks.CHEST);

        test.onGameTest(ConduitGameTestHelper.class, helper -> {
            var conduit = helper.getConduit(EIOConduits.ITEM);
            final int tickRate = conduit.value().type().getTickRate(conduit);

            helper.startSequence()
                .thenExecute(() -> {
                    connect(helper, conduit, ITEM_EXTRACT, ITEM_INSERT, ITEM_INSERT);
                    setSlot(helper, conduit, 2, Direction.WEST, ItemConduit.INSERT_FILTER_SLOT, stickyFilter(Items.COBBLESTONE));
                    helper.insertIntoContainer(0, 1, 2, Items.STONE, 64 * 27);
                    helper.insertIntoContainer(2, 1, 0, Items.COBBLESTONE, 5);
                    helper.insertIntoContainer(2, 1, 0, Items.DIRT, 5);
                })
                .thenExecuteAfter(tickRate * 3, () -> {
                    helper.assertContainerHasExactly(2, 1, 0, Items.COBBLESTONE, 5);
                    helper.assertContainerHasExactly(2, 1, 2, Items.COBBLESTONE, 0);
                    helper.assertContainerHasExactly(2, 1, 2, Items.DIRT, 5);
                })
                .thenSucceed();
        });
    }

    @GameTest
    @TestHolder(description = "Round robin only cycles between the targets that claim an item.")
    public static void stickyFilterRestrictsRoundRobin(final DynamicTest test) {
        registerLayout(test, () -> Blocks.CHEST);

        test.onGameTest(ConduitGameTestHelper.class, helper -> {
            var conduit = helper.getConduit(EIOConduits.ITEM);
            final int tickRate = conduit.value().type().getTickRate(conduit);

            helper.startSequence()
                .thenExecute(() -> {
                    connect(helper, conduit, ITEM_EXTRACT.withIsRoundRobin(true), ITEM_INSERT, ITEM_INSERT);
                    setSlot(helper, conduit, 2, Direction.WEST, ItemConduit.INSERT_FILTER_SLOT, stickyFilter(Items.COBBLESTONE));
                    helper.insertIntoContainer(2, 1, 0, Items.COBBLESTONE, 64);
                })
                .thenExecuteAfter(tickRate * 4, () -> {
                    helper.assertContainerHasExactly(0, 1, 2, Items.COBBLESTONE, 64);
                    helper.assertContainerHasExactly(2, 1, 2, Items.COBBLESTONE, 0);
                })
                .thenSucceed();
        });
    }

    @GameTest
    @TestHolder(description = "Speed upgrades raise the number of items extracted each cycle, also when there is only one target.")
    public static void speedUpgradeExtractsMoreItems(final DynamicTest test) {
        registerLayout(test, () -> Blocks.CHEST);
        testItemSpeed(test, () -> new ItemStack(EIOItems.EXTRACT_SPEED_UPGRADE.get(), 15), 152);
    }

    @GameTest
    @TestHolder(description = "Speed downgrades extract an exact number of items each cycle.")
    public static void speedDowngradeExtractsFewerItems(final DynamicTest test) {
        registerLayout(test, () -> Blocks.CHEST);
        testItemSpeed(test, () -> new ItemStack(EIOItems.EXTRACT_SPEED_DOWNGRADE.get(), 2), 2);
    }

    private static void testItemSpeed(DynamicTest test, Supplier<ItemStack> upgrade, int expected) {
        test.onGameTest(ConduitGameTestHelper.class, helper -> {
            var conduit = helper.getConduit(EIOConduits.ITEM);
            final int tickRate = conduit.value().type().getTickRate(conduit);

            helper.startSequence()
                .thenExecute(() -> {
                    connect(helper, conduit, ITEM_EXTRACT, ITEM_INSERT, ITEM_INSERT);
                    setSlot(helper, conduit, 0, Direction.EAST, ItemConduit.EXTRACT_UPGRADE_SLOT, upgrade.get());
                    helper.insertIntoContainer(2, 1, 0, Items.DIRT, 64 * 5);
                })
                .thenExecuteAfter(tickRate, () -> helper.assertContainerHasExactly(2, 1, 2, Items.DIRT, expected))
                .thenSucceed();
        });
    }

    @GameTest
    @TestHolder(description = "A fluid conduit reaches its advertised speed with a single target.")
    public static void fluidConduitReachesAdvertisedSpeed(final DynamicTest test) {
        registerLayout(test, EIOBlocks.FLUID_TANK);
        testFluidSpeed(test, () -> ItemStack.EMPTY, 200);
    }

    @GameTest
    @TestHolder(description = "Speed upgrades raise the amount of fluid extracted.")
    public static void speedUpgradeExtractsMoreFluid(final DynamicTest test) {
        registerLayout(test, EIOBlocks.FLUID_TANK);
        testFluidSpeed(test, () -> new ItemStack(EIOItems.EXTRACT_SPEED_UPGRADE.get(), 2), 600);
    }

    @GameTest
    @TestHolder(description = "Speed downgrades lower the amount of fluid extracted.")
    public static void speedDowngradeExtractsLessFluid(final DynamicTest test) {
        registerLayout(test, EIOBlocks.FLUID_TANK);
        testFluidSpeed(test, () -> new ItemStack(EIOItems.EXTRACT_SPEED_DOWNGRADE.get(), 1), 50);
    }

    private static void testFluidSpeed(DynamicTest test, Supplier<ItemStack> upgrade, int expectedPerTick) {
        test.onGameTest(ConduitGameTestHelper.class, helper -> {
            var conduit = helper.getConduit(EIOConduits.FLUID);
            final int tickRate = conduit.value().type().getTickRate(conduit);

            helper.startSequence()
                .thenExecute(() -> {
                    connect(helper, conduit, FLUID_EXTRACT, FLUID_INSERT, FLUID_INSERT.withIsInsert(false));
                    setSlot(helper, conduit, 0, Direction.EAST, FluidConduit.EXTRACT_UPGRADE_SLOT, upgrade.get());
                    helper.fillContainer(2, 1, 0, Fluids.WATER, 16000);
                })
                .thenExecuteAfter(tickRate,
                    () -> helper.assertContainerHasExactly(2, 1, 2, Fluids.WATER, expectedPerTick * tickRate))
                .thenSucceed();
        });
    }

    @GameTest
    @TestHolder(description = "Fluid conduits alternate between targets when round robin is enabled.")
    public static void fluidRoundRobin(final DynamicTest test) {
        registerLayout(test, EIOBlocks.FLUID_TANK);

        test.onGameTest(ConduitGameTestHelper.class, helper -> {
            var conduit = helper.getConduit(EIOConduits.FLUID);
            final int tickRate = conduit.value().type().getTickRate(conduit);
            final int amount = 200 * tickRate;

            helper.startSequence()
                .thenExecute(() -> {
                    connect(helper, conduit, FLUID_EXTRACT.withIsRoundRobin(true), FLUID_INSERT, FLUID_INSERT);
                    helper.fillContainer(2, 1, 0, Fluids.WATER, amount * 2);
                })
                .thenExecuteAfter(tickRate, () -> {
                    helper.assertContainerHasExactly(2, 1, 2, Fluids.WATER, amount);
                    helper.assertContainerHasExactly(0, 1, 2, Fluids.WATER, 0);
                })
                .thenExecuteAfter(tickRate, () -> {
                    helper.assertContainerHasExactly(2, 1, 2, Fluids.WATER, amount);
                    helper.assertContainerHasExactly(0, 1, 2, Fluids.WATER, amount);
                })
                .thenSucceed();
        });
    }

    @GameTest
    @TestHolder(description = "Fluid is never inserted back into the connection it was extracted from, unless self feed is enabled.")
    public static void fluidSelfFeedIsOptional(final DynamicTest test) {
        registerLayout(test, EIOBlocks.FLUID_TANK);

        test.onGameTest(ConduitGameTestHelper.class, helper -> {
            var conduit = helper.getConduit(EIOConduits.FLUID);
            final int tickRate = conduit.value().type().getTickRate(conduit);
            final int amount = 200 * tickRate;

            helper.startSequence()
                .thenExecute(() -> {
                    connect(helper, conduit, FLUID_EXTRACT.withIsInsert(true).withPriority(5), FLUID_INSERT, FLUID_INSERT);
                    helper.fillContainer(2, 1, 0, Fluids.WATER, amount * 3);
                })
                .thenExecuteAfter(tickRate, () -> helper.assertContainerHasExactly(2, 1, 2, Fluids.WATER, amount))
                .thenExecute(() -> helper.getConduitBundle(1, 1, 0, false)
                    .setConnectionConfig(conduit, Direction.EAST,
                        FLUID_EXTRACT.withIsInsert(true).withPriority(5).withIsSelfFeed(true)))
                .thenExecuteAfter(tickRate * 2, () -> helper.assertContainerHasExactly(2, 1, 2, Fluids.WATER, amount))
                .thenSucceed();
        });
    }

    @GameTest
    @TestHolder(description = "Conduits saved before the upgrade slot existed keep their filters and gain an empty slot.")
    public static void upgradeSlotIsAddedToExistingConduits(final DynamicTest test) {
        registerLayout(test, () -> Blocks.CHEST);

        test.onGameTest(ConduitGameTestHelper.class, helper -> helper.startSequence().thenExecute(() -> {
            var conduit = helper.getConduit(EIOConduits.ITEM);
            connect(helper, conduit, ITEM_EXTRACT, ITEM_INSERT, ITEM_INSERT);
            setSlot(helper, conduit, 0, Direction.EAST, ItemConduit.EXTRACT_FILTER_SLOT, stickyFilter(Items.DIRT));

            var bundle = helper.getConduitBundle(1, 1, 0, false);
            var tag = bundle.saveWithoutMetadata(helper.getLevel().registryAccess());
            var saved = tag.toString();
            removeLastInventorySlot(tag);
            helper.assertFalse(saved.equals(tag.toString()), "The saved data did not contain the upgrade slot");
            bundle.loadWithComponents(tag, helper.getLevel().registryAccess());

            var inventory = bundle.getConnectionInventory(conduit, Direction.EAST);
            helper.assertValueEqual(inventory.getSlots(), 3, "slot count");
            helper.assertTrue(inventory.getStackInSlot(ItemConduit.EXTRACT_FILTER_SLOT).is(EIOItems.ADVANCED_ITEM_FILTER), "The filter was lost");
            helper.assertTrue(inventory.getStackInSlot(ItemConduit.EXTRACT_UPGRADE_SLOT).isEmpty(), "The upgrade slot should be empty");

            // Filters and upgrades may not be mixed up.
            var upgrade = new ItemStack(EIOItems.EXTRACT_SPEED_UPGRADE.get());
            helper.assertTrue(inventory.isItemValid(ItemConduit.EXTRACT_UPGRADE_SLOT, upgrade), "Upgrade not accepted");
            helper.assertFalse(inventory.isItemValid(ItemConduit.INSERT_FILTER_SLOT, upgrade), "Upgrade accepted as a filter");
            helper.assertFalse(inventory.isItemValid(ItemConduit.EXTRACT_UPGRADE_SLOT, stickyFilter(Items.DIRT)), "Filter accepted as an upgrade");
        }).thenSucceed());
    }

    private static void removeLastInventorySlot(Tag tag) {
        if (tag instanceof CompoundTag compound) {
            for (var key : compound.getAllKeys()) {
                if (key.equals("Inventory") && compound.get(key) instanceof ListTag list && list.size() == 3) {
                    list.remove(2);
                } else {
                    removeLastInventorySlot(compound.get(key));
                }
            }
        } else if (tag instanceof ListTag list) {
            list.forEach(ConduitParityTests::removeLastInventorySlot);
        }
    }

    static void registerLayout(DynamicTest test, Supplier<? extends Block> block) {
        test.registerGameTestTemplate(() -> StructureTemplateBuilder.withSize(3, 1, 3)
            .set(2, 0, 0, block.get().defaultBlockState())
            .set(0, 0, 2, block.get().defaultBlockState())
            .set(2, 0, 2, block.get().defaultBlockState()));
    }

    static void connect(ConduitGameTestHelper helper, Holder<Conduit<?, ?>> conduit, ConnectionConfig source,
        ConnectionConfig closest, ConnectionConfig furthest) {
        helper.fillAir(1, 1, 0, 1, 1, 2);
        helper.fillConduits(conduit, 1, 1, 0, 1, 1, 2);
        helper.getConduitBundle(1, 1, 0, false).setConnectionConfig(conduit, Direction.EAST, source);
        helper.getConduitBundle(1, 1, 2, false).setConnectionConfig(conduit, Direction.EAST, closest);
        helper.getConduitBundle(1, 1, 2, false).setConnectionConfig(conduit, Direction.WEST, furthest);
    }

    static void setSlot(ConduitGameTestHelper helper, Holder<Conduit<?, ?>> conduit, int z, Direction side, int slot, ItemStack stack) {
        helper.getConduitBundle(1, 1, z, false).getConnectionInventory(conduit, side).setStackInSlot(slot, stack);
    }

    static ItemStack stickyFilter(Item item) {
        var stack = new ItemStack(EIOItems.ADVANCED_ITEM_FILTER.get());
        stack.set(EIODataComponents.ITEM_FILTER,
            new EnderItemFilter(List.of(new ItemStack(item)), false, false, DamageFilterMode.IGNORE).withSticky(true));
        return stack;
    }
}
