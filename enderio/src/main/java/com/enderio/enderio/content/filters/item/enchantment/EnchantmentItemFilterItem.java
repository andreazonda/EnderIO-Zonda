package com.enderio.enderio.content.filters.item.enchantment;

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
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.neoforged.fml.LogicalSide;
import net.neoforged.neoforge.capabilities.ICapabilityProvider;

import java.util.List;
import java.util.function.Supplier;

public class EnchantmentItemFilterItem extends AbstractFilterItem<EnchantmentItemFilter> {

    public static final ICapabilityProvider<ItemStack, Void, ItemFilter> ITEM_FILTER_PROVIDER = (stack, v) -> stack
            .getOrDefault(EIODataComponents.ENCHANTMENT_ITEM_FILTER, EnchantmentItemFilter.EMPTY);

    private final Type type;

    public EnchantmentItemFilterItem(Properties properties, Type type) {
        super(properties);
        this.type = type;
    }

    @Override
    protected DataComponentType<EnchantmentItemFilter> dataComponentType() {
        return EIODataComponents.ENCHANTMENT_ITEM_FILTER;
    }

    @Override
    protected EnchantmentItemFilter defaultFilter() {
        return EnchantmentItemFilter.EMPTY;
    }

    @Override
    protected AbstractContainerMenu createMenu(int containerId, Inventory playerInventory,
            AbstractFilterMenu.FilterAccess filterAccess) {
        return new EnchantmentItemFilterMenu(type.menuType.get().get(), type, containerId, playerInventory, filterAccess);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltipComponents,
            TooltipFlag tooltipFlag) {
        super.appendHoverText(stack, context, tooltipComponents, tooltipFlag);
        var filter = getFilter(stack);

        tooltipComponents.add(filter.isDenyList() ? FiltersLang.FILTER_DENY_LIST : FiltersLang.FILTER_ALLOW_LIST);

        if (filter.isSticky()) {
            tooltipComponents.add(FiltersLang.FILTER_STICKY);
        }

        for (var enchantment : filter.enchantments()) {
            tooltipComponents.add(Component.literal("- ")
                    .append(enchantment.value().description())
                    .withStyle(ChatFormatting.GRAY));
        }
    }

    public enum Type {
        NORMAL(() -> EIOMenus.ENCHANTMENT_ITEM_FILTER, 1), BIG(() -> EIOMenus.BIG_ENCHANTMENT_ITEM_FILTER, 2);

        public static final int ROW_COUNT = 5;

        private final Supplier<Supplier<MenuType<EnchantmentItemFilterMenu>>> menuType;
        private final int columnCount;

        Type(Supplier<Supplier<MenuType<EnchantmentItemFilterMenu>>> menuType, int columnCount) {
            this.menuType = menuType;
            this.columnCount = columnCount;
        }

        public int columnCount() {
            return columnCount;
        }

        public int slotCount() {
            return columnCount * ROW_COUNT;
        }

        @UseOnly(LogicalSide.CLIENT)
        public EnchantmentItemFilterMenu openMenu(int containerId, Inventory playerInventory,
                RegistryFriendlyByteBuf buf) {
            return new EnchantmentItemFilterMenu(menuType.get().get(), this, containerId, playerInventory);
        }
    }
}
