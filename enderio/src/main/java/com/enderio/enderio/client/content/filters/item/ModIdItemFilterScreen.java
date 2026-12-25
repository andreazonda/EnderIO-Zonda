package com.enderio.enderio.client.content.filters.item;

import com.enderio.enderio.content.filters.item.ItemFilterSlot;
import com.enderio.enderio.content.filters.item.mod_id.ModIdItemFilter;
import com.enderio.enderio.content.filters.item.mod_id.ModIdItemFilterMenu;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

public class ModIdItemFilterScreen extends SimpleItemFilterScreen<ModIdItemFilterMenu> {

    public ModIdItemFilterScreen(ModIdItemFilterMenu menu, Inventory playerInventory, Component title) {
        super(menu, playerInventory, title, ModIdItemFilterMenu.CONTENT_HEIGHT);
    }

    @Override
    protected void init() {
        super.init();

        addRenderableWidget(ItemFilterButtons.denyList(optionX(0), optionY(), getMenu()::isDenyList,
                () -> handleButtonPress(ModIdItemFilterMenu.IS_DENY_LIST_BUTTON_ID)));
    }

    @Override
    protected void renderLabels(GuiGraphics guiGraphics, int mouseX, int mouseY) {
        for (var slot : getMenu().slots) {
            if (slot instanceof ItemFilterSlot && slot.hasItem()) {
                renderSlotLabel(guiGraphics, Component.literal(ModIdItemFilter.getModName(slot.getItem())), slot.x,
                        slot.y, 140);
            }
        }

        super.renderLabels(guiGraphics, mouseX, mouseY);
    }
}
