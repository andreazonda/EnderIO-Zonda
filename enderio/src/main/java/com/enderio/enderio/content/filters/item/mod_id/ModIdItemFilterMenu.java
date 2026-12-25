package com.enderio.enderio.content.filters.item.mod_id;

import com.enderio.core.common.network.menu.BoolSyncSlot;
import com.enderio.enderio.content.filters.AbstractFilterMenu;
import com.enderio.enderio.content.filters.item.ItemFilterSlot;
import com.enderio.enderio.init.EIODataComponents;
import net.minecraft.core.NonNullList;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

import java.util.function.Consumer;
import java.util.function.IntFunction;

public class ModIdItemFilterMenu extends AbstractFilterMenu<ModIdItemFilter> {

    public static final int IS_DENY_LIST_BUTTON_ID = 1;

    public static final int CONTENT_HEIGHT = ModIdItemFilter.SLOT_COUNT * 18;

    private final BoolSyncSlot isDenyListSyncSlot;

    public ModIdItemFilterMenu(@Nullable MenuType<?> menuType, int containerId, Inventory playerInventory,
            FilterAccess filterAccess) {
        super(menuType, containerId, playerInventory, filterAccess);

        this.isDenyListSyncSlot = addSyncSlot(BoolSyncSlot.readOnly(() -> getFilter().isDenyList()));

        addSlots(slot -> slot < getFilter().examples().size() ? getFilter().examples().get(slot) : ItemStack.EMPTY,
                slot -> stack -> modifyFilter(filter -> filter.withExample(slot, stack)));
    }

    public ModIdItemFilterMenu(@Nullable MenuType<?> menuType, int containerId, Inventory playerInventory) {
        super(menuType, containerId, playerInventory);

        this.isDenyListSyncSlot = addSyncSlot(BoolSyncSlot.standalone());

        var clientItems = NonNullList.withSize(ModIdItemFilter.SLOT_COUNT, ItemStack.EMPTY);
        addSlots(clientItems::get, slot -> stack -> clientItems.set(slot, stack));
    }

    private void addSlots(IntFunction<ItemStack> getter, IntFunction<Consumer<ItemStack>> setter) {
        for (int i = 0; i < ModIdItemFilter.SLOT_COUNT; i++) {
            final int slotIndex = i;
            addSlot(new ItemFilterSlot(() -> getter.apply(slotIndex), setter.apply(slotIndex), i, 14, 27 + 18 * i));
        }

        addPlayerInventorySlots(14, 45 + CONTENT_HEIGHT);
    }

    @Override
    protected DataComponentType<ModIdItemFilter> dataComponentType() {
        return EIODataComponents.MOD_ID_ITEM_FILTER;
    }

    @Override
    protected ModIdItemFilter defaultFilter() {
        return ModIdItemFilter.EMPTY;
    }

    public boolean isDenyList() {
        return isDenyListSyncSlot.get();
    }

    @Override
    public boolean clickMenuButton(Player player, int id) {
        if (id == IS_DENY_LIST_BUTTON_ID) {
            modifyFilter(filter -> filter.withDenyList(!filter.isDenyList()));
            return true;
        }

        return super.clickMenuButton(player, id);
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        return ItemStack.EMPTY;
    }
}
