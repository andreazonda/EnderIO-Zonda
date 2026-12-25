package com.enderio.enderio.content.filters.item.power;

import com.enderio.core.common.network.menu.BoolSyncSlot;
import com.enderio.core.common.network.menu.EnumSyncSlot;
import com.enderio.core.common.network.menu.IntSyncSlot;
import com.enderio.enderio.content.filters.AbstractFilterMenu;
import com.enderio.enderio.init.EIODataComponents;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

public class PowerItemFilterMenu extends AbstractFilterMenu<PowerItemFilter> {

    public static final int COMPARISON_BUTTON_ID = 1;
    public static final int LEVEL_BUTTON_ID = 2;
    public static final int IS_STICKY_BUTTON_ID = 3;

    public static final int CONTENT_HEIGHT = 18;

    private final EnumSyncSlot<PowerItemFilter.Comparison> comparisonSyncSlot;
    private final IntSyncSlot percentageSyncSlot;
    private final BoolSyncSlot isStickySyncSlot;

    public PowerItemFilterMenu(@Nullable MenuType<?> menuType, int containerId, Inventory playerInventory,
            FilterAccess filterAccess) {
        super(menuType, containerId, playerInventory, filterAccess);

        this.comparisonSyncSlot = addSyncSlot(
                EnumSyncSlot.readOnly(PowerItemFilter.Comparison.class, () -> getFilter().comparison()));
        this.percentageSyncSlot = addSyncSlot(IntSyncSlot.readOnly(() -> getFilter().percentage()));
        this.isStickySyncSlot = addSyncSlot(BoolSyncSlot.readOnly(() -> getFilter().isSticky()));

        addPlayerInventorySlots(14, 45 + CONTENT_HEIGHT);
    }

    public PowerItemFilterMenu(@Nullable MenuType<?> menuType, int containerId, Inventory playerInventory) {
        super(menuType, containerId, playerInventory);

        this.comparisonSyncSlot = addSyncSlot(EnumSyncSlot.standalone(PowerItemFilter.Comparison.class));
        this.percentageSyncSlot = addSyncSlot(IntSyncSlot.standalone());
        this.isStickySyncSlot = addSyncSlot(BoolSyncSlot.standalone());

        addPlayerInventorySlots(14, 45 + CONTENT_HEIGHT);
    }

    @Override
    protected DataComponentType<PowerItemFilter> dataComponentType() {
        return EIODataComponents.POWER_ITEM_FILTER;
    }

    @Override
    protected PowerItemFilter defaultFilter() {
        return PowerItemFilter.DEFAULT;
    }

    public PowerItemFilter.Comparison comparison() {
        return comparisonSyncSlot.get();
    }

    public int percentage() {
        return percentageSyncSlot.get();
    }

    public boolean isSticky() {
        return isStickySyncSlot.get();
    }

    @Override
    public boolean clickMenuButton(Player player, int id) {
        switch (id) {
        case COMPARISON_BUTTON_ID -> modifyFilter(PowerItemFilter::withNextComparison);
        case LEVEL_BUTTON_ID -> modifyFilter(PowerItemFilter::withNextLevel);
        case IS_STICKY_BUTTON_ID -> modifyFilter(filter -> filter.withSticky(!filter.isSticky()));
        default -> {
            return super.clickMenuButton(player, id);
        }
        }

        return true;
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        return ItemStack.EMPTY;
    }
}
