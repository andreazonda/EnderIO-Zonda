package com.enderio.enderio.content.filters.item.power;

import com.enderio.core.annotations.UseOnly;
import com.enderio.core.common.util.TooltipUtil;
import com.enderio.enderio.api.filter.ItemFilter;
import com.enderio.enderio.content.filters.AbstractFilterItem;
import com.enderio.enderio.content.filters.AbstractFilterMenu;
import com.enderio.enderio.content.filters.FiltersLang;
import com.enderio.enderio.init.EIODataComponents;
import com.enderio.enderio.init.EIOMenus;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.neoforged.fml.LogicalSide;
import net.neoforged.neoforge.capabilities.ICapabilityProvider;

import java.util.List;

public class PowerItemFilterItem extends AbstractFilterItem<PowerItemFilter> {

    public static final ICapabilityProvider<ItemStack, Void, ItemFilter> ITEM_FILTER_PROVIDER = (stack, v) -> stack
            .getOrDefault(EIODataComponents.POWER_ITEM_FILTER, PowerItemFilter.DEFAULT);

    public PowerItemFilterItem(Properties properties) {
        super(properties);
    }

    @Override
    protected DataComponentType<PowerItemFilter> dataComponentType() {
        return EIODataComponents.POWER_ITEM_FILTER;
    }

    @Override
    protected PowerItemFilter defaultFilter() {
        return PowerItemFilter.DEFAULT;
    }

    @Override
    protected AbstractContainerMenu createMenu(int containerId, Inventory playerInventory,
            AbstractFilterMenu.FilterAccess filterAccess) {
        return new PowerItemFilterMenu(EIOMenus.POWER_ITEM_FILTER.get(), containerId, playerInventory, filterAccess);
    }

    @UseOnly(LogicalSide.CLIENT)
    public static PowerItemFilterMenu openMenuClient(int containerId, Inventory playerInventory, RegistryFriendlyByteBuf buf) {
        return new PowerItemFilterMenu(EIOMenus.POWER_ITEM_FILTER.get(), containerId, playerInventory);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltipComponents,
            TooltipFlag tooltipFlag) {
        super.appendHoverText(stack, context, tooltipComponents, tooltipFlag);
        var filter = getFilter(stack);

        tooltipComponents
                .add(TooltipUtil.withArgs(FiltersLang.POWER_LEVEL, filter.comparison().symbol(), filter.percentage()));

        if (filter.isSticky()) {
            tooltipComponents.add(FiltersLang.FILTER_STICKY);
        }
    }
}
