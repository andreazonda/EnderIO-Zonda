package com.enderio.enderio.gametests.conduits.item;

import com.enderio.enderio.api.io.RedstoneControl;
import com.enderio.enderio.content.conduits.menu.ConduitMenu;
import com.enderio.enderio.content.conduits.type.item.ItemConduit;
import com.enderio.enderio.content.conduits.type.item.ItemConduitConnectionConfig;
import com.enderio.enderio.content.filters.item.existing.ExistingItemFilter;
import com.enderio.enderio.content.filters.item.existing.ExistingItemFilterMenu;
import com.enderio.enderio.gametests.conduits.ConduitGameTestHelper;
import com.enderio.enderio.init.EIOConduits;
import com.enderio.enderio.init.EIODataComponents;
import com.enderio.enderio.init.EIOItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.neoforged.testframework.DynamicTest;
import net.neoforged.testframework.annotation.ForEachTest;
import net.neoforged.testframework.annotation.TestHolder;
import net.neoforged.testframework.gametest.StructureTemplateBuilder;

import java.util.List;

@ForEachTest(groups = "conduit.item.existing_filter")
public class ExistingItemFilterTests {

    @GameTest
    @TestHolder(description = "Without a snapshot, only items already in the destination are inserted.")
    public static void existingFilterUsesLiveInventory(final DynamicTest test) {
        registerTwoChests(test);

        test.onGameTest(ConduitGameTestHelper.class, helper -> {
            var itemConduit = helper.getConduit(EIOConduits.ITEM);
            final int tickRate = itemConduit.value().type().getTickRate(itemConduit);

            helper.startSequence()
                .thenExecute(() -> setupConduit(helper, new ItemStack(EIOItems.EXISTING_ITEM_FILTER.get())))
                .thenExecute(() -> helper.insertIntoContainer(0, 1, 2, Items.COBBLESTONE, 1))
                .thenExecute(() -> helper.insertIntoContainer(0, 1, 0, Items.DIRT, 5))
                .thenExecute(() -> helper.insertIntoContainer(0, 1, 0, Items.COBBLESTONE, 5))
                .thenExecuteAfter(tickRate * 3, () -> {
                    helper.assertContainerHasExactly(0, 1, 2, Items.COBBLESTONE, 6);
                    helper.assertContainerHasExactly(0, 1, 2, Items.DIRT, 0);
                    helper.assertContainerHasExactly(0, 1, 0, Items.DIRT, 5);
                })
                .thenSucceed();
        });
    }

    @GameTest
    @TestHolder(description = "The snapshot buttons, opened through the conduit screen, read the inventory the conduit is connected to.")
    public static void existingFilterSnapshotFromConduitMenu(final DynamicTest test) {
        registerTwoChests(test);

        test.onGameTest(ConduitGameTestHelper.class, helper -> {
            var itemConduit = helper.getConduit(EIOConduits.ITEM);

            helper.startSequence()
                .thenExecute(() -> setupConduit(helper, new ItemStack(EIOItems.EXISTING_ITEM_FILTER.get())))
                .thenExecute(() -> helper.insertIntoContainer(0, 1, 2, Items.COBBLESTONE, 1))
                .thenExecute(() -> {
                    var player = helper.makeTickingMockServerPlayerInCorner(GameType.CREATIVE);
                    var bundle = helper.getConduitBundle(0, 1, 1, false);

                    ConduitMenu.openConduitMenu(player, bundle, Direction.SOUTH, itemConduit);
                    ((ConduitMenu) player.containerMenu).tryOpenFilterMenu(ItemConduit.INSERT_FILTER_SLOT);

                    if (!(player.containerMenu instanceof ExistingItemFilterMenu menu)) {
                        throw new GameTestAssertException("Filter menu did not open, got " + player.containerMenu);
                    }

                    // Merging needs a snapshot to merge into, as in 1.12.2.
                    menu.clickMenuButton(player, ExistingItemFilterMenu.MERGE_BUTTON_ID);
                    assertFilter(getInstalledFilter(helper), ExistingItemFilter.EMPTY);

                    menu.clickMenuButton(player, ExistingItemFilterMenu.SNAPSHOT_BUTTON_ID);
                    assertSnapshot(getInstalledFilter(helper), Items.COBBLESTONE.getDefaultInstance());

                    helper.insertIntoContainer(0, 1, 2, Items.DIRT, 1);
                    menu.clickMenuButton(player, ExistingItemFilterMenu.MERGE_BUTTON_ID);
                    assertSnapshot(getInstalledFilter(helper), Items.COBBLESTONE.getDefaultInstance(),
                        Items.DIRT.getDefaultInstance());

                    menu.clickMenuButton(player, ExistingItemFilterMenu.CLEAR_BUTTON_ID);
                    assertFilter(getInstalledFilter(helper), ExistingItemFilter.EMPTY);

                    player.closeContainer();
                })
                .thenSucceed();
        });
    }

    @GameTest
    @TestHolder(description = "Using the filter on an inventory while crouching adds its contents to the snapshot.")
    public static void existingFilterMergesWhenUsedOnInventory(final DynamicTest test) {
        registerTwoChests(test);

        test.onGameTest(ConduitGameTestHelper.class, helper -> helper.startSequence()
            .thenExecute(() -> helper.insertIntoContainer(0, 1, 0, Items.COBBLESTONE, 10))
            .thenExecute(() -> helper.insertIntoContainer(0, 1, 2, Items.DIRT, 10))
            .thenExecute(() -> {
                var filter = new ItemStack(EIOItems.EXISTING_ITEM_FILTER.get());

                useOnChest(helper, filter, 0, false);
                assertFilter(getFilter(filter), ExistingItemFilter.EMPTY);

                useOnChest(helper, filter, 0, true);
                assertSnapshot(getFilter(filter), Items.COBBLESTONE.getDefaultInstance());

                useOnChest(helper, filter, 2, true);
                assertSnapshot(getFilter(filter), Items.COBBLESTONE.getDefaultInstance(), Items.DIRT.getDefaultInstance());

                // Nothing may be taken from the chests.
                helper.assertContainerHasExactly(0, 1, 0, Items.COBBLESTONE, 10);
                helper.assertContainerHasExactly(0, 1, 2, Items.DIRT, 10);
            })
            .thenSucceed());
    }

    private static void registerTwoChests(DynamicTest test) {
        test.registerGameTestTemplate(() -> StructureTemplateBuilder.withSize(1, 1, 3)
            // Sender
            .set(0, 0, 0, Blocks.CHEST.defaultBlockState())
            // Receiver
            .set(0, 0, 2, Blocks.CHEST.defaultBlockState()));
    }

    private static void setupConduit(ConduitGameTestHelper helper, ItemStack insertFilter) {
        var itemConduit = helper.getConduit(EIOConduits.ITEM);
        helper.setBlock(0, 1, 1, Blocks.AIR);
        helper.placeConduit(itemConduit, 0, 1, 1);

        var bundle = helper.getConduitBundle(0, 1, 1, false);
        bundle.setConnectionConfig(itemConduit, Direction.NORTH, ItemConduitConnectionConfig.DEFAULT.withIsExtract(true)
            .withIsInsert(false)
            .withExtractRedstoneControl(RedstoneControl.ALWAYS_ACTIVE));
        bundle.setConnectionConfig(itemConduit, Direction.SOUTH,
            ItemConduitConnectionConfig.DEFAULT.withIsExtract(false).withIsInsert(true));
        bundle.getConnectionInventory(itemConduit, Direction.SOUTH).setStackInSlot(ItemConduit.INSERT_FILTER_SLOT, insertFilter);
    }

    private static void useOnChest(ConduitGameTestHelper helper, ItemStack filter, int z, boolean crouching) {
        var player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, filter);
        player.setShiftKeyDown(crouching);

        var pos = helper.absolutePos(new BlockPos(0, 1, z));
        var hit = new BlockHitResult(pos.getCenter(), Direction.UP, pos, false);
        filter.useOn(new UseOnContext(helper.getLevel(), player, InteractionHand.MAIN_HAND, filter, hit));
    }

    private static ExistingItemFilter getInstalledFilter(ConduitGameTestHelper helper) {
        var itemConduit = helper.getConduit(EIOConduits.ITEM);
        return getFilter(helper.getConduitBundle(0, 1, 1, false)
            .getConnectionInventory(itemConduit, Direction.SOUTH)
            .getStackInSlot(ItemConduit.INSERT_FILTER_SLOT));
    }

    private static ExistingItemFilter getFilter(ItemStack stack) {
        return stack.getOrDefault(EIODataComponents.EXISTING_ITEM_FILTER, ExistingItemFilter.EMPTY);
    }

    private static void assertSnapshot(ExistingItemFilter actual, ItemStack... expected) {
        assertFilter(actual, new ExistingItemFilter(true, List.of(expected), false, false));
    }

    private static void assertFilter(ExistingItemFilter actual, ExistingItemFilter expected) {
        if (!actual.equals(expected)) {
            throw new GameTestAssertException("Expected " + expected + " but got " + actual);
        }
    }
}
