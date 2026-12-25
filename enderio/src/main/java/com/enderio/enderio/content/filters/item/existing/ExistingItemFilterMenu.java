package com.enderio.enderio.content.filters.item.existing;

import com.enderio.core.annotations.UseOnly;
import com.enderio.core.common.network.menu.BoolSyncSlot;
import com.enderio.core.common.network.menu.IntSyncSlot;
import com.enderio.enderio.content.filters.AbstractFilterMenu;
import com.enderio.enderio.init.EIODataComponents;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.util.Mth;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.neoforged.fml.LogicalSide;
import org.jetbrains.annotations.Nullable;

public class ExistingItemFilterMenu extends AbstractFilterMenu<ExistingItemFilter> {

    public static final int IS_INVERTED_BUTTON_ID = 1;
    public static final int SHOULD_COMPARE_COMPONENTS_BUTTON_ID = 2;
    public static final int SNAPSHOT_BUTTON_ID = 3;
    public static final int MERGE_BUTTON_ID = 4;
    public static final int CLEAR_BUTTON_ID = 5;
    public static final int PREVIOUS_PAGE_BUTTON_ID = 6;
    public static final int NEXT_PAGE_BUTTON_ID = 7;
    public static final int SHOULD_MATCH_TAGS_BUTTON_ID = 8;
    public static final int IS_STICKY_BUTTON_ID = 9;

    public static final int ROW_COUNT = 3;
    public static final int SLOTS_PER_PAGE = ROW_COUNT * 9;

    /**
     * Height of the row holding the snapshot buttons, between the snapshot and the player inventory.
     */
    public static final int BUTTON_ROW_HEIGHT = 20;

    // Only the visible page is synced, as a snapshot can be far larger than what fits on screen.
    private final Container visibleSnapshot = new SimpleContainer(SLOTS_PER_PAGE);

    @UseOnly(LogicalSide.SERVER)
    private int page = 0;

    private final BoolSyncSlot isInvertedSyncSlot;
    private final BoolSyncSlot shouldCompareComponentsSyncSlot;
    private final BoolSyncSlot shouldMatchTagsSyncSlot;
    private final BoolSyncSlot isStickySyncSlot;
    private final BoolSyncSlot hasSnapshotSyncSlot;
    private final BoolSyncSlot canTakeSnapshotSyncSlot;
    private final IntSyncSlot pageSyncSlot;
    private final IntSyncSlot pageCountSyncSlot;

    public ExistingItemFilterMenu(@Nullable MenuType<?> menuType, int containerId, Inventory playerInventory,
            FilterAccess filterAccess) {
        super(menuType, containerId, playerInventory, filterAccess);

        this.isInvertedSyncSlot = addSyncSlot(BoolSyncSlot.readOnly(() -> getFilter().isInverted()));
        this.shouldCompareComponentsSyncSlot = addSyncSlot(
                BoolSyncSlot.readOnly(() -> getFilter().shouldCompareComponents()));
        this.shouldMatchTagsSyncSlot = addSyncSlot(BoolSyncSlot.readOnly(() -> getFilter().shouldMatchTags()));
        this.isStickySyncSlot = addSyncSlot(BoolSyncSlot.readOnly(() -> getFilter().isSticky()));
        this.hasSnapshotSyncSlot = addSyncSlot(BoolSyncSlot.readOnly(() -> getFilter().hasSnapshot()));
        this.canTakeSnapshotSyncSlot = addSyncSlot(BoolSyncSlot.readOnly(() -> getConnectedInventory() != null));
        this.pageSyncSlot = addSyncSlot(IntSyncSlot.readOnly(() -> page));
        this.pageCountSyncSlot = addSyncSlot(IntSyncSlot.readOnly(this::calculatePageCount));

        addSlots();
    }

    public ExistingItemFilterMenu(@Nullable MenuType<?> menuType, int containerId, Inventory playerInventory) {
        super(menuType, containerId, playerInventory);

        this.isInvertedSyncSlot = addSyncSlot(BoolSyncSlot.standalone());
        this.shouldCompareComponentsSyncSlot = addSyncSlot(BoolSyncSlot.standalone());
        this.shouldMatchTagsSyncSlot = addSyncSlot(BoolSyncSlot.standalone());
        this.isStickySyncSlot = addSyncSlot(BoolSyncSlot.standalone());
        this.hasSnapshotSyncSlot = addSyncSlot(BoolSyncSlot.standalone());
        this.canTakeSnapshotSyncSlot = addSyncSlot(BoolSyncSlot.standalone());
        this.pageSyncSlot = addSyncSlot(IntSyncSlot.standalone());
        this.pageCountSyncSlot = addSyncSlot(IntSyncSlot.standalone());

        addSlots();
    }

    private void addSlots() {
        for (int i = 0; i < SLOTS_PER_PAGE; i++) {
            addSlot(new SnapshotSlot(visibleSnapshot, i, 14 + (i % 9) * 18, 27 + 18 * (i / 9)));
        }

        addPlayerInventorySlots(14, 45 + ROW_COUNT * 18 + BUTTON_ROW_HEIGHT);
    }

    @Override
    protected DataComponentType<ExistingItemFilter> dataComponentType() {
        return EIODataComponents.EXISTING_ITEM_FILTER;
    }

    @Override
    protected ExistingItemFilter defaultFilter() {
        return ExistingItemFilter.EMPTY;
    }

    public boolean isInverted() {
        return isInvertedSyncSlot.get();
    }

    public boolean shouldCompareComponents() {
        return shouldCompareComponentsSyncSlot.get();
    }

    public boolean shouldMatchTags() {
        return shouldMatchTagsSyncSlot.get();
    }

    public boolean isSticky() {
        return isStickySyncSlot.get();
    }

    public boolean hasSnapshot() {
        return hasSnapshotSyncSlot.get();
    }

    /**
     * @return whether the filter is installed somewhere with an inventory to take a snapshot of.
     */
    public boolean canTakeSnapshot() {
        return canTakeSnapshotSyncSlot.get();
    }

    public int page() {
        return pageSyncSlot.get();
    }

    public int pageCount() {
        return pageCountSyncSlot.get();
    }

    @UseOnly(LogicalSide.SERVER)
    private int calculatePageCount() {
        return Math.max(1, Mth.positiveCeilDiv(getFilter().snapshot().size(), SLOTS_PER_PAGE));
    }

    @UseOnly(LogicalSide.SERVER)
    private void updateVisibleSnapshot() {
        page = Mth.clamp(page, 0, calculatePageCount() - 1);

        var snapshot = getFilter().snapshot();
        for (int i = 0; i < SLOTS_PER_PAGE; i++) {
            int index = page * SLOTS_PER_PAGE + i;
            visibleSnapshot.setItem(i, index < snapshot.size() ? snapshot.get(index).copy() : ItemStack.EMPTY);
        }
    }

    @Override
    public void broadcastChanges() {
        updateVisibleSnapshot();
        super.broadcastChanges();
    }

    @Override
    public void sendAllDataToRemote() {
        updateVisibleSnapshot();
        super.sendAllDataToRemote();
    }

    @Override
    public boolean clickMenuButton(Player player, int id) {
        switch (id) {
        case IS_INVERTED_BUTTON_ID -> modifyFilter(filter -> filter.withInverted(!filter.isInverted()));
        case SHOULD_COMPARE_COMPONENTS_BUTTON_ID ->
            modifyFilter(filter -> filter.withCompareComponents(!filter.shouldCompareComponents()));
        case SHOULD_MATCH_TAGS_BUTTON_ID -> modifyFilter(filter -> filter.withMatchTags(!filter.shouldMatchTags()));
        case IS_STICKY_BUTTON_ID -> modifyFilter(filter -> filter.withSticky(!filter.isSticky()));
        case SNAPSHOT_BUTTON_ID -> {
            var inventory = getConnectedInventory();
            if (inventory != null) {
                page = 0;
                modifyFilter(filter -> filter.withSnapshotOf(inventory));
            }
        }
        case MERGE_BUTTON_ID -> {
            var inventory = getConnectedInventory();
            if (inventory != null && getFilter().hasSnapshot()) {
                modifyFilter(filter -> filter.withMerged(inventory));
            }
        }
        case CLEAR_BUTTON_ID -> modifyFilter(ExistingItemFilter::withoutSnapshot);
        case PREVIOUS_PAGE_BUTTON_ID -> page--;
        case NEXT_PAGE_BUTTON_ID -> page++;
        default -> {
            return super.clickMenuButton(player, id);
        }
        }

        updateVisibleSnapshot();
        return true;
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        return ItemStack.EMPTY;
    }

    /**
     * Displays an item in the snapshot, it can't be interacted with.
     */
    private static class SnapshotSlot extends Slot {
        public SnapshotSlot(Container container, int slot, int x, int y) {
            super(container, slot, x, y);
        }

        @Override
        public boolean mayPlace(ItemStack stack) {
            return false;
        }

        @Override
        public boolean mayPickup(Player player) {
            return false;
        }
    }
}
