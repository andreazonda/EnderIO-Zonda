package com.enderio.enderio.client.content.filters.item;

import com.enderio.enderio.content.filters.FiltersLang;
import com.enderio.enderio.content.filters.item.power.PowerItemFilterMenu;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

public class PowerItemFilterScreen extends SimpleItemFilterScreen<PowerItemFilterMenu> {

    private Button comparisonButton;
    private Button levelButton;

    public PowerItemFilterScreen(PowerItemFilterMenu menu, Inventory playerInventory, Component title) {
        super(menu, playerInventory, title, PowerItemFilterMenu.CONTENT_HEIGHT);
    }

    @Override
    protected void init() {
        super.init();

        comparisonButton = addRenderableWidget(Button
                .builder(Component.empty(), b -> handleButtonPress(PowerItemFilterMenu.COMPARISON_BUTTON_ID))
                .bounds(getGuiLeft() + 104, getGuiTop() + CONTENT_TOP, 20, 18)
                .tooltip(Tooltip.create(FiltersLang.POWER_COMPARISON_DESCRIPTION))
                .build());
        levelButton = addRenderableWidget(Button
                .builder(Component.empty(), b -> handleButtonPress(PowerItemFilterMenu.LEVEL_BUTTON_ID))
                .bounds(getGuiLeft() + 127, getGuiTop() + CONTENT_TOP, 48, 18)
                .tooltip(Tooltip.create(FiltersLang.POWER_LEVEL_DESCRIPTION))
                .build());

        addRenderableWidget(ItemFilterButtons.sticky(optionX(0), optionY(), getMenu()::isSticky,
                () -> handleButtonPress(PowerItemFilterMenu.IS_STICKY_BUTTON_ID)));

        updateButtons();
    }

    @Override
    protected void containerTick() {
        super.containerTick();
        updateButtons();
    }

    private void updateButtons() {
        comparisonButton.setMessage(Component.literal(getMenu().comparison().symbol()));
        levelButton.setMessage(Component.literal(getMenu().percentage() + "%"));
    }

    @Override
    protected void renderLabels(GuiGraphics guiGraphics, int mouseX, int mouseY) {
        guiGraphics.drawString(font, FiltersLang.POWER_STORED, 14, CONTENT_TOP + 5, LABEL_COLOR, false);
        super.renderLabels(guiGraphics, mouseX, mouseY);
    }
}
