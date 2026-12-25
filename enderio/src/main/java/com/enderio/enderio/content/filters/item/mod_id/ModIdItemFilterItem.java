package com.enderio.enderio.content.filters.item.mod_id;

import com.enderio.core.annotations.UseOnly;
import com.enderio.enderio.api.filter.ItemFilter;
import com.enderio.enderio.content.filters.AbstractFilterItem;
import com.enderio.enderio.content.filters.AbstractFilterMenu;
import com.enderio.enderio.content.filters.FiltersLang;
import com.enderio.enderio.init.EIODataComponents;
import com.enderio.enderio.init.EIOMenus;
import net.minecraft.ChatFormatting;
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

public class ModIdItemFilterItem extends AbstractFilterItem<ModIdItemFilter> {

    public static final ICapabilityProvider<ItemStack, Void, ItemFilter> ITEM_FILTER_PROVIDER = (stack, v) -> stack
            .getOrDefault(EIODataComponents.MOD_ID_ITEM_FILTER, ModIdItemFilter.EMPTY);

    public ModIdItemFilterItem(Properties properties) {
        super(properties);
    }

    @Override
    protected DataComponentType<ModIdItemFilter> dataComponentType() {
        return EIODataComponents.MOD_ID_ITEM_FILTER;
    }

    @Override
    protected ModIdItemFilter defaultFilter() {
        return ModIdItemFilter.EMPTY;
    }

    @Override
    protected AbstractContainerMenu createMenu(int containerId, Inventory playerInventory,
            AbstractFilterMenu.FilterAccess filterAccess) {
        return new ModIdItemFilterMenu(EIOMenus.MOD_ID_ITEM_FILTER.get(), containerId, playerInventory, filterAccess);
    }

    @UseOnly(LogicalSide.CLIENT)
    public static ModIdItemFilterMenu openMenuClient(int containerId, Inventory playerInventory, RegistryFriendlyByteBuf buf) {
        return new ModIdItemFilterMenu(EIOMenus.MOD_ID_ITEM_FILTER.get(), containerId, playerInventory);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltipComponents,
            TooltipFlag tooltipFlag) {
        super.appendHoverText(stack, context, tooltipComponents, tooltipFlag);
        var filter = getFilter(stack);

        tooltipComponents.add(filter.isDenyList() ? FiltersLang.FILTER_DENY_LIST : FiltersLang.FILTER_ALLOW_LIST);

        for (var example : filter.examples()) {
            if (!example.isEmpty()) {
                tooltipComponents.add(Component.literal("- ").append(ModIdItemFilter.getModName(example))
                        .withStyle(ChatFormatting.GRAY));
            }
        }
    }
}
