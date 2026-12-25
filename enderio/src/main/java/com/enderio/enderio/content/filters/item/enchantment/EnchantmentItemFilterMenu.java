package com.enderio.enderio.content.filters.item.enchantment;

import com.enderio.core.annotations.UseOnly;
import com.enderio.core.common.network.menu.BoolSyncSlot;
import com.enderio.enderio.content.filters.AbstractFilterMenu;
import com.enderio.enderio.content.filters.item.ItemFilterSlot;
import com.enderio.enderio.init.EIODataComponents;
import net.minecraft.core.NonNullList;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.EnchantedBookItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.EnchantmentInstance;
import net.neoforged.fml.LogicalSide;
import org.jetbrains.annotations.Nullable;

import java.util.Optional;
import java.util.function.Consumer;
import java.util.function.IntFunction;
import java.util.function.Supplier;

public class EnchantmentItemFilterMenu extends AbstractFilterMenu<EnchantmentItemFilter> {

    public static final int IS_DENY_LIST_BUTTON_ID = 1;
    public static final int IS_STICKY_BUTTON_ID = 2;

    public static final int CONTENT_HEIGHT = EnchantmentItemFilterItem.Type.ROW_COUNT * 18;
    public static final int COLUMN_WIDTH = 81;

    public final EnchantmentItemFilterItem.Type type;

    private final BoolSyncSlot isDenyListSyncSlot;
    private final BoolSyncSlot isStickySyncSlot;

    public EnchantmentItemFilterMenu(@Nullable MenuType<?> menuType, EnchantmentItemFilterItem.Type type,
            int containerId, Inventory playerInventory, FilterAccess filterAccess) {
        super(menuType, containerId, playerInventory, filterAccess);
        this.type = type;

        this.isDenyListSyncSlot = addSyncSlot(BoolSyncSlot.readOnly(() -> getFilter().isDenyList()));
        this.isStickySyncSlot = addSyncSlot(BoolSyncSlot.readOnly(() -> getFilter().isSticky()));

        addSlots(this::getBookFor, slot -> stack -> setEnchantment(slot, stack));
    }

    public EnchantmentItemFilterMenu(@Nullable MenuType<?> menuType, EnchantmentItemFilterItem.Type type,
            int containerId, Inventory playerInventory) {
        super(menuType, containerId, playerInventory);
        this.type = type;

        this.isDenyListSyncSlot = addSyncSlot(BoolSyncSlot.standalone());
        this.isStickySyncSlot = addSyncSlot(BoolSyncSlot.standalone());

        var clientItems = NonNullList.withSize(type.slotCount(), ItemStack.EMPTY);
        addSlots(clientItems::get, slot -> stack -> clientItems.set(slot, stack));
    }

    private void addSlots(IntFunction<ItemStack> getter, IntFunction<Consumer<ItemStack>> setter) {
        for (int i = 0; i < type.slotCount(); i++) {
            final int slotIndex = i;
            int row = i % EnchantmentItemFilterItem.Type.ROW_COUNT;
            int column = i / EnchantmentItemFilterItem.Type.ROW_COUNT;
            addSlot(new EnchantmentSlot(() -> getter.apply(slotIndex), setter.apply(slotIndex), i,
                    14 + column * COLUMN_WIDTH, 27 + 18 * row));
        }

        addPlayerInventorySlots(14, 45 + CONTENT_HEIGHT);
    }

    @Override
    protected DataComponentType<EnchantmentItemFilter> dataComponentType() {
        return EIODataComponents.ENCHANTMENT_ITEM_FILTER;
    }

    @Override
    protected EnchantmentItemFilter defaultFilter() {
        return EnchantmentItemFilter.EMPTY;
    }

    public boolean isDenyList() {
        return isDenyListSyncSlot.get();
    }

    public boolean isSticky() {
        return isStickySyncSlot.get();
    }

    @UseOnly(LogicalSide.SERVER)
    private ItemStack getBookFor(int slot) {
        var enchantments = getFilter().enchantments();
        if (slot >= enchantments.size()) {
            return ItemStack.EMPTY;
        }

        return EnchantedBookItem.createForEnchantment(new EnchantmentInstance(enchantments.get(slot), 1));
    }

    @UseOnly(LogicalSide.SERVER)
    private void setEnchantment(int slot, ItemStack stack) {
        if (stack.isEmpty()) {
            modifyFilter(filter -> filter.withoutEnchantment(slot));
        } else {
            modifyFilter(filter -> filter.withEnchantmentsOf(stack, slot, type.slotCount()));
        }
    }

    @Override
    public boolean clickMenuButton(Player player, int id) {
        if (id == IS_DENY_LIST_BUTTON_ID) {
            modifyFilter(filter -> filter.withDenyList(!filter.isDenyList()));
            return true;
        } else if (id == IS_STICKY_BUTTON_ID) {
            modifyFilter(filter -> filter.withSticky(!filter.isSticky()));
            return true;
        }

        return super.clickMenuButton(player, id);
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        return ItemStack.EMPTY;
    }

    /**
     * Displays an enchantment as an enchanted book, and accepts anything that is enchanted.
     */
    public static class EnchantmentSlot extends ItemFilterSlot {
        public EnchantmentSlot(Supplier<ItemStack> getter, Consumer<ItemStack> setter, int slot, int x, int y) {
            super(getter, setter, slot, x, y);
        }

        @Override
        public Optional<ItemStack> getResourceFrom(ItemStack stack) {
            if (!stack.isEmpty() && EnchantmentHelper.getEnchantmentsForCrafting(stack).isEmpty()) {
                return Optional.empty();
            }

            return super.getResourceFrom(stack);
        }
    }
}
