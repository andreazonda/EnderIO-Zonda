package com.enderio.enderio.content.filters.item.existing;

import com.enderio.core.annotations.UseOnly;
import com.enderio.enderio.api.filter.ItemFilter;
import com.enderio.enderio.content.filters.AbstractFilterItem;
import com.enderio.enderio.content.filters.AbstractFilterMenu;
import com.enderio.enderio.content.filters.FiltersLang;
import com.enderio.enderio.init.EIODataComponents;
import com.enderio.enderio.init.EIOMenus;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.neoforged.fml.LogicalSide;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.ICapabilityProvider;

import java.util.List;

public class ExistingItemFilterItem extends AbstractFilterItem<ExistingItemFilter> {

    public static final ICapabilityProvider<ItemStack, Void, ItemFilter> ITEM_FILTER_PROVIDER = (stack, v) -> stack
            .getOrDefault(EIODataComponents.EXISTING_ITEM_FILTER, ExistingItemFilter.EMPTY);

    public ExistingItemFilterItem(Properties properties) {
        super(properties);
    }

    @Override
    protected DataComponentType<ExistingItemFilter> dataComponentType() {
        return EIODataComponents.EXISTING_ITEM_FILTER;
    }

    @Override
    protected ExistingItemFilter defaultFilter() {
        return ExistingItemFilter.EMPTY;
    }

    @Override
    protected AbstractContainerMenu createMenu(int containerId, Inventory playerInventory,
            AbstractFilterMenu.FilterAccess filterAccess) {
        return new ExistingItemFilterMenu(EIOMenus.EXISTING_ITEM_FILTER.get(), containerId, playerInventory,
                filterAccess);
    }

    @UseOnly(LogicalSide.CLIENT)
    public static ExistingItemFilterMenu openMenuClient(int containerId, Inventory playerInventory,
            RegistryFriendlyByteBuf buf) {
        return new ExistingItemFilterMenu(EIOMenus.EXISTING_ITEM_FILTER.get(), containerId, playerInventory);
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        var player = context.getPlayer();
        if (player == null || !player.isSteppingCarefully()) {
            return super.useOn(context);
        }

        // Always consume on the client. It may not know about the inventory, and passing would make it send a second
        // interaction which opens the filter menu after the snapshot was updated.
        var level = context.getLevel();
        if (level.isClientSide()) {
            return InteractionResult.SUCCESS;
        }

        var inventory = level.getCapability(Capabilities.ItemHandler.BLOCK, context.getClickedPos(),
                context.getClickedFace());
        if (inventory == null) {
            // Not an inventory, behave like every other filter.
            use(level, player, context.getHand());
            return InteractionResult.CONSUME;
        }

        var stack = context.getItemInHand();
        var filter = getFilter(stack);
        var updatedFilter = filter.withMerged(inventory);

        if (updatedFilter.isSnapshotFull()) {
            player.displayClientMessage(FiltersLang.SNAPSHOT_FULL, true);
        } else if (updatedFilter.equals(filter)) {
            player.displayClientMessage(FiltersLang.SNAPSHOT_NOT_UPDATED, true);
        } else {
            player.displayClientMessage(FiltersLang.SNAPSHOT_UPDATED, true);
        }

        stack.set(dataComponentType(), updatedFilter);
        return InteractionResult.CONSUME;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltipComponents,
            TooltipFlag tooltipFlag) {
        super.appendHoverText(stack, context, tooltipComponents, tooltipFlag);
        var filter = getFilter(stack);

        tooltipComponents.add(FiltersLang.SNAPSHOT_USE_HINT);
        tooltipComponents.add(filter.isInverted() ? FiltersLang.FILTER_DENY_LIST : FiltersLang.FILTER_ALLOW_LIST);
        tooltipComponents.add(filter.shouldCompareComponents() ? FiltersLang.FILTER_MATCH_COMPONENTS
                : FiltersLang.FILTER_IGNORE_COMPONENTS);
        tooltipComponents.add(filter.shouldMatchTags() ? FiltersLang.FILTER_MATCH_ITEM_TAGS
                : FiltersLang.FILTER_IGNORE_ITEM_TAGS);

        if (filter.isSticky()) {
            tooltipComponents.add(FiltersLang.FILTER_STICKY);
        }

        tooltipComponents
                .add(filter.hasSnapshot() ? FiltersLang.USING_SNAPSHOT : FiltersLang.USING_CONNECTED_INVENTORY);
    }
}
