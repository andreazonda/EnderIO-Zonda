package com.enderio.enderio.tests.filters;

import com.enderio.enderio.content.filters.item.existing.ExistingItemFilter;
import com.mojang.serialization.JsonOps;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemStackHandler;
import net.neoforged.testframework.junit.EphemeralTestServerProvider;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import java.util.List;

@ExtendWith(EphemeralTestServerProvider.class)
public class ExistingItemFilterSnapshotTests {

    @Test
    public void testLiveInventoryOnlyAllowsItemsAlreadyPresent(MinecraftServer server) {
        var target = inventoryOf(new ItemStack(Items.SAND));

        assertAllowed(ExistingItemFilter.EMPTY, target, new ItemStack(Items.SAND, 32));
        assertDenied(ExistingItemFilter.EMPTY, target, new ItemStack(Items.DIRT));
    }

    @Test
    public void testLiveInventoryDenyListBlocksItemsAlreadyPresent(MinecraftServer server) {
        var target = inventoryOf(new ItemStack(Items.SAND));
        var filter = ExistingItemFilter.EMPTY.withInverted(true);

        assertDenied(filter, target, new ItemStack(Items.SAND));
        assertAllowed(filter, target, new ItemStack(Items.DIRT));
    }

    @Test
    public void testSnapshotIgnoresLaterInventoryChanges(MinecraftServer server) {
        var filter = ExistingItemFilter.EMPTY.withSnapshotOf(inventoryOf(new ItemStack(Items.SAND)));
        var emptyTarget = inventoryOf();

        assertAllowed(filter, emptyTarget, new ItemStack(Items.SAND));
        assertDenied(filter, inventoryOf(new ItemStack(Items.DIRT)), new ItemStack(Items.DIRT));
    }

    @Test
    public void testSnapshotStoresEachItemOnceWithSingleCount(MinecraftServer server) {
        var filter = ExistingItemFilter.EMPTY.withSnapshotOf(
            inventoryOf(new ItemStack(Items.SAND, 64), ItemStack.EMPTY, new ItemStack(Items.DIRT, 5), new ItemStack(Items.SAND, 3)));

        Assertions.assertTrue(filter.hasSnapshot());
        assertSnapshot(filter, new ItemStack(Items.SAND), new ItemStack(Items.DIRT));
    }

    @Test
    public void testSnapshotDoesNotModifyInventory(MinecraftServer server) {
        var inventory = inventoryOf(new ItemStack(Items.SAND, 64));
        ExistingItemFilter.EMPTY.withSnapshotOf(inventory);

        Assertions.assertEquals(64, inventory.getStackInSlot(0).getCount());
    }

    @Test
    public void testNewSnapshotReplacesPreviousOne(MinecraftServer server) {
        var filter = ExistingItemFilter.EMPTY.withSnapshotOf(inventoryOf(new ItemStack(Items.SAND)))
            .withSnapshotOf(inventoryOf(new ItemStack(Items.DIRT)));

        assertSnapshot(filter, new ItemStack(Items.DIRT));
    }

    @Test
    public void testMergeAddsOnlyMissingItems(MinecraftServer server) {
        var filter = ExistingItemFilter.EMPTY.withSnapshotOf(inventoryOf(new ItemStack(Items.SAND)))
            .withMerged(inventoryOf(new ItemStack(Items.SAND), new ItemStack(Items.DIRT)));

        assertSnapshot(filter, new ItemStack(Items.SAND), new ItemStack(Items.DIRT));
    }

    @Test
    public void testMergeWithNothingNewLeavesFilterUnchanged(MinecraftServer server) {
        var filter = ExistingItemFilter.EMPTY.withSnapshotOf(inventoryOf(new ItemStack(Items.SAND)));

        Assertions.assertEquals(filter, filter.withMerged(inventoryOf(new ItemStack(Items.SAND))));
        Assertions.assertEquals(ExistingItemFilter.EMPTY, ExistingItemFilter.EMPTY.withMerged(inventoryOf()));
    }

    @Test
    public void testSnapshotKeepsVariantsOnlyWhenComparingComponents(MinecraftServer server) {
        var damagedSword = new ItemStack(Items.DIAMOND_SWORD);
        damagedSword.setDamageValue(10);
        var inventory = inventoryOf(new ItemStack(Items.DIAMOND_SWORD), damagedSword);

        assertSnapshot(ExistingItemFilter.EMPTY.withSnapshotOf(inventory), new ItemStack(Items.DIAMOND_SWORD));
        assertSnapshot(ExistingItemFilter.EMPTY.withCompareComponents(true).withSnapshotOf(inventory),
            new ItemStack(Items.DIAMOND_SWORD), damagedSword);
    }

    @Test
    public void testClearReturnsToLiveInventoryAndKeepsSettings(MinecraftServer server) {
        var filter = ExistingItemFilter.EMPTY.withInverted(true)
            .withCompareComponents(true)
            .withSnapshotOf(inventoryOf(new ItemStack(Items.SAND)))
            .withoutSnapshot();

        Assertions.assertEquals(ExistingItemFilter.EMPTY.withInverted(true).withCompareComponents(true), filter);
    }

    /**
     * The codecs reject lists over the limit, so an oversized snapshot would fail to save or disconnect the player.
     */
    @Test
    public void testSnapshotOfHugeInventoryIsCappedAndCanBeSaved(MinecraftServer server) {
        var everything = BuiltInRegistries.ITEM.stream()
            .filter(item -> item != Items.AIR)
            .limit(ExistingItemFilter.MAX_SNAPSHOT_SIZE + 50)
            .map(ItemStack::new)
            .toArray(ItemStack[]::new);

        var filter = ExistingItemFilter.EMPTY.withSnapshotOf(inventoryOf(everything));
        Assertions.assertEquals(ExistingItemFilter.MAX_SNAPSHOT_SIZE, filter.snapshot().size());

        var ops = server.registryAccess().createSerializationContext(JsonOps.INSTANCE);
        var json = ExistingItemFilter.CODEC.encodeStart(ops, filter).getOrThrow();
        Assertions.assertEquals(filter, ExistingItemFilter.CODEC.parse(ops, json).getOrThrow());
    }

    private static IItemHandler inventoryOf(ItemStack... stacks) {
        var handler = new ItemStackHandler(stacks.length);
        for (int i = 0; i < stacks.length; i++) {
            handler.setStackInSlot(i, stacks[i].copy());
        }
        return handler;
    }

    @SuppressWarnings("removal")
    private static void assertAllowed(ExistingItemFilter filter, IItemHandler target, ItemStack stack) {
        Assertions.assertTrue(ItemStack.matches(stack, filter.test(target, stack)), stack + " should pass the filter");
    }

    @SuppressWarnings("removal")
    private static void assertDenied(ExistingItemFilter filter, IItemHandler target, ItemStack stack) {
        Assertions.assertTrue(filter.test(target, stack).isEmpty(), stack + " should not pass the filter");
    }

    private static void assertSnapshot(ExistingItemFilter filter, ItemStack... expected) {
        Assertions.assertTrue(ItemStack.listMatches(List.of(expected), filter.snapshot()),
            "Expected " + List.of(expected) + " but snapshot was " + filter.snapshot());
    }
}
