package com.enderio.enderio.client.content.filters.item;

import com.enderio.enderio.content.filters.item.enchantment.EnchantmentItemFilterMenu;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import org.jetbrains.annotations.Nullable;

public class EnchantmentItemFilterScreen extends SimpleItemFilterScreen<EnchantmentItemFilterMenu> {

    public EnchantmentItemFilterScreen(EnchantmentItemFilterMenu menu, Inventory playerInventory, Component title) {
        super(menu, playerInventory, title, EnchantmentItemFilterMenu.CONTENT_HEIGHT);
    }

    @Override
    protected void init() {
        super.init();

        addRenderableWidget(ItemFilterButtons.denyList(optionX(0), optionY(), getMenu()::isDenyList,
                () -> handleButtonPress(EnchantmentItemFilterMenu.IS_DENY_LIST_BUTTON_ID)));
        addRenderableWidget(ItemFilterButtons.sticky(optionX(1), optionY(), getMenu()::isSticky,
                () -> handleButtonPress(EnchantmentItemFilterMenu.IS_STICKY_BUTTON_ID)));
    }

    @Override
    protected void renderLabels(GuiGraphics guiGraphics, int mouseX, int mouseY) {
        int labelWidth = getMenu().type.columnCount() == 1 ? 140 : EnchantmentItemFilterMenu.COLUMN_WIDTH - 22;

        for (var slot : getMenu().slots) {
            if (slot instanceof EnchantmentItemFilterMenu.EnchantmentSlot && slot.hasItem()) {
                var name = getEnchantmentName(slot.getItem());
                if (name != null) {
                    renderSlotLabel(guiGraphics, name, slot.x, slot.y, labelWidth);
                }
            }
        }

        super.renderLabels(guiGraphics, mouseX, mouseY);
    }

    @Override
    protected boolean renderCustomTooltip(GuiGraphics guiGraphics, int x, int y) {
        // The item is only a placeholder, and its enchantment level is meaningless.
        if (getMenu().getCarried().isEmpty() && hoveredSlot instanceof EnchantmentItemFilterMenu.EnchantmentSlot
                && hoveredSlot.hasItem()) {
            var name = getEnchantmentName(hoveredSlot.getItem());
            if (name != null) {
                guiGraphics.renderTooltip(font, name, x, y);
                return true;
            }
        }

        return super.renderCustomTooltip(guiGraphics, x, y);
    }

    @Nullable
    private static Component getEnchantmentName(ItemStack stack) {
        return EnchantmentHelper.getEnchantmentsForCrafting(stack)
                .keySet()
                .stream()
                .findFirst()
                .map(enchantment -> enchantment.value().description())
                .orElse(null);
    }
}
