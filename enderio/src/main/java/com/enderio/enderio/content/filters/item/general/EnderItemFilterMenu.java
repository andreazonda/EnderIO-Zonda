package com.enderio.enderio.content.filters.item.general;

import com.enderio.core.annotations.UseOnly;
import com.enderio.core.common.network.menu.BoolSyncSlot;
import com.enderio.core.common.network.menu.EnumSyncSlot;
import com.enderio.enderio.content.filters.AbstractFilterMenu;
import com.enderio.enderio.content.filters.item.ItemFilterSlot;
import com.enderio.enderio.init.EIODataComponents;
import net.minecraft.core.NonNullList;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.ItemStack;
import net.neoforged.fml.LogicalSide;
import org.jetbrains.annotations.Nullable;

public class EnderItemFilterMenu extends AbstractFilterMenu<EnderItemFilter> {

    public static final int IS_INVERTED_BUTTON_ID = 1;
    public static final int SHOULD_COMPARE_COMPONENTS_BUTTON_ID = 2;
    public static final int SHOULD_MATCH_TAGS_BUTTON_ID = 3;
    public static final int IS_STICKY_BUTTON_ID = 4;

    public final EnderItemFilterItem.Type type;

    @Nullable
    private final NonNullList<ItemStack> clientItems;

    private final BoolSyncSlot isInvertedSyncSlot;
    private final BoolSyncSlot shouldCompareComponentsSyncSlot;
    private final BoolSyncSlot shouldMatchTagsSyncSlot;
    private final BoolSyncSlot isStickySyncSlot;

    @Nullable
    private final EnumSyncSlot<DamageFilterMode> damageFilterSyncSlot;

    public EnderItemFilterMenu(@Nullable MenuType<?> menuType, EnderItemFilterItem.Type type, int containerId,
            Inventory playerInventory, FilterAccess filterAccess) {
        super(menuType, containerId, playerInventory, filterAccess);
        this.type = type;
        this.clientItems = null;

        this.isInvertedSyncSlot = addSyncSlot(BoolSyncSlot.readOnly(() -> getFilter().isDenyList()));
        this.shouldCompareComponentsSyncSlot = addSyncSlot(BoolSyncSlot.readOnly(() -> getFilter().shouldCompareComponents()));
        this.shouldMatchTagsSyncSlot = addSyncSlot(BoolSyncSlot.readOnly(() -> getFilter().shouldMatchTags()));
        this.isStickySyncSlot = addSyncSlot(BoolSyncSlot.readOnly(() -> getFilter().isSticky()));

        if (this.type.canFilterByDamage()) {
            this.damageFilterSyncSlot = addUpdatableSyncSlot(EnumSyncSlot.simple(DamageFilterMode.class,
                    () -> getFilterStack().getOrDefault(EIODataComponents.ITEM_FILTER, EnderItemFilter.EMPTY)
                            .damageFilterMode(),
                    (mode) -> modifyFilterStack(stack -> {
                        var filter = stack.getOrDefault(EIODataComponents.ITEM_FILTER, EnderItemFilter.EMPTY);
                        stack.set(EIODataComponents.ITEM_FILTER, filter.withDamageFilterMode(mode));
                        return stack;
                    })));
        } else {
            this.damageFilterSyncSlot = null;
        }

        for (int i = 0; i < this.type.slotCount(); i++) {
            final int slotIndex = i;
            addSlot(new ItemFilterSlot(() -> getItemInFilter(slotIndex), stack -> setItemInFilter(slotIndex, stack), i,
                    14 + (i % 5) * 18, 27 + 20 * (i / 5)));
        }

        addPlayerInventorySlots(14, 45 + type.rowCount() * 18);
    }

    public EnderItemFilterMenu(@Nullable MenuType<?> menuType, EnderItemFilterItem.Type type, int containerId,
            Inventory playerInventory) {
        super(menuType, containerId, playerInventory);
        this.type = type;
        this.clientItems = NonNullList.withSize(this.type.slotCount(), ItemStack.EMPTY);

        this.isInvertedSyncSlot = addSyncSlot(BoolSyncSlot.standalone());
        this.shouldCompareComponentsSyncSlot = addSyncSlot(BoolSyncSlot.standalone());
        this.shouldMatchTagsSyncSlot = addSyncSlot(BoolSyncSlot.standalone());
        this.isStickySyncSlot = addSyncSlot(BoolSyncSlot.standalone());

        if (this.type.canFilterByDamage()) {
            this.damageFilterSyncSlot = addUpdatableSyncSlot(EnumSyncSlot.standalone(DamageFilterMode.class));
        } else {
            this.damageFilterSyncSlot = null;
        }

        for (int i = 0; i < this.type.slotCount(); i++) {
            final int slotIndex = i;
            addSlot(new ItemFilterSlot(() -> clientItems.get(slotIndex), stack -> clientItems.set(slotIndex, stack), i,
                    14 + (i % 9) * 18, 27 + 18 * (i / 9)));
        }

        addPlayerInventorySlots(14, 45 + type.rowCount() * 18);
    }

    @Override
    protected DataComponentType<EnderItemFilter> dataComponentType() {
        return EIODataComponents.ITEM_FILTER;
    }

    @Override
    protected EnderItemFilter defaultFilter() {
        return EnderItemFilter.EMPTY;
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

    public DamageFilterMode damageFilterMode() {
        if (damageFilterSyncSlot == null) {
            return DamageFilterMode.IGNORE;
        }

        return damageFilterSyncSlot.get();
    }

    @UseOnly(LogicalSide.CLIENT)
    public void setDamageFilterMode(DamageFilterMode mode) {
        if (damageFilterSyncSlot != null) {
            damageFilterSyncSlot.set(mode);
            updateSlot(damageFilterSyncSlot);
        }
    }

    @UseOnly(LogicalSide.SERVER)
    private ItemStack getItemInFilter(int slotIndex) {
        var filter = getFilter();
        if (slotIndex >= filter.matches().size()) {
            return ItemStack.EMPTY;
        }

        return filter.matches().get(slotIndex);
    }

    @UseOnly(LogicalSide.SERVER)
    private void setItemInFilter(int slotIndex, ItemStack stack) {
        modifyFilter(filter -> {
            // Copy match list
            var matches = NonNullList.withSize(type.slotCount(), ItemStack.EMPTY);
            for (int i = 0; i < matches.size(); i++) {
                matches.set(i, i < filter.matches().size() ? filter.matches().get(i) : ItemStack.EMPTY);
            }

            // Change the entry
            matches.set(slotIndex, stack);

            // Set the new filter
            return filter.withMatches(matches);
        });
    }

    @Override
    public boolean clickMenuButton(Player player, int id) {
        if (id == IS_INVERTED_BUTTON_ID) {
            modifyFilter(filter -> filter.withDenyList(!filter.isDenyList()));
            return true;
        } else if (id == SHOULD_COMPARE_COMPONENTS_BUTTON_ID && type.canMatchComponents()) {
            modifyFilter(filter -> filter.withCompareComponents(!filter.shouldCompareComponents()));
            return true;
        } else if (id == SHOULD_MATCH_TAGS_BUTTON_ID && type.canMatchTags()) {
            modifyFilter(filter -> filter.withMatchTags(!filter.shouldMatchTags()));
            return true;
        } else if (id == IS_STICKY_BUTTON_ID && type.canBeSticky()) {
            modifyFilter(filter -> filter.withSticky(!filter.isSticky()));
            return true;
        }

        return super.clickMenuButton(player, id);
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        return ItemStack.EMPTY;
    }
}
