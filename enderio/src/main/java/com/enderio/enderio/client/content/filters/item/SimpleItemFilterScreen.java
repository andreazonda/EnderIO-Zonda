package com.enderio.enderio.client.content.filters.item;

import com.enderio.core.client.gui.screen.EnderContainerScreen;
import com.enderio.core.client.gui.widgets.IconButton;
import com.enderio.enderio.EnderIO;
import com.enderio.enderio.content.filters.AbstractFilterMenu;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;

/**
 * Base for filter screens which don't show a grid of slots.
 * The background is assembled from the smallest filter background, with an empty area of any height above the inventory.
 */
public abstract class SimpleItemFilterScreen<T extends AbstractFilterMenu<?>> extends EnderContainerScreen<T> {

    private static final ResourceLocation BG = EnderIO.rl("textures/gui/screens/filter_1x9.png");
    private static final ResourceLocation SLOT_BG = EnderIO.rl("textures/gui/conduit.png");
    private static final ResourceLocation BACK_SPRITE = EnderIO.rl("icon/back");

    protected static final int WIDTH = 183;
    protected static final int CONTENT_TOP = 27;
    protected static final int LABEL_COLOR = 4210752;

    // Positions in the background texture.
    private static final int BG_SLOTS_TOP = 26;
    private static final int BG_BLANK_TOP = 46;
    private static final int BG_BLANK_HEIGHT = 12;
    private static final int BG_BOTTOM = 145;

    protected final int contentHeight;

    protected SimpleItemFilterScreen(T menu, Inventory playerInventory, Component title, int contentHeight) {
        super(menu, playerInventory, title);
        this.contentHeight = contentHeight;

        this.shouldRenderLabels = true;

        this.titleLabelX = 28;
        this.titleLabelY = 14;

        this.inventoryLabelX += 6;
        this.inventoryLabelY = 34 + contentHeight;

        this.imageWidth = WIDTH;
        this.imageHeight = CONTENT_TOP + contentHeight + (BG_BOTTOM - BG_BLANK_TOP);
    }

    @Override
    protected void init() {
        super.init();

        addRenderableWidget(new IconButton(getGuiLeft() + 3, getGuiTop() + 3, 16, 16, BACK_SPRITE, null,
                () -> handleButtonPress(AbstractFilterMenu.BACK_BUTTON_ID)));
    }

    /**
     * @param index the position from the right.
     * @return the x coordinate of an option button.
     */
    protected int optionX(int index) {
        return getGuiLeft() + WIDTH - 25 - index * 18;
    }

    protected int optionY() {
        return getGuiTop() + CONTENT_TOP + contentHeight;
    }

    protected void renderSlotLabel(GuiGraphics guiGraphics, Component label, int slotX, int slotY, int maxWidth) {
        var text = label.getString();
        if (font.width(text) > maxWidth) {
            text = font.plainSubstrByWidth(text, maxWidth - font.width(CommonComponents.ELLIPSIS)) + CommonComponents.ELLIPSIS.getString();
        }

        guiGraphics.drawString(font, text, slotX + 21, slotY + 4, LABEL_COLOR, false);
    }

    @Override
    protected void renderBg(GuiGraphics guiGraphics, float partialTick, int mouseX, int mouseY) {
        int x = getGuiLeft();
        int y = getGuiTop();
        guiGraphics.blit(BG, x, y, 0, 0, WIDTH, BG_SLOTS_TOP);
        y += BG_SLOTS_TOP;

        int blankHeight = CONTENT_TOP + contentHeight - BG_SLOTS_TOP;
        while (blankHeight > 0) {
            int height = Math.min(blankHeight, BG_BLANK_HEIGHT);
            guiGraphics.blit(BG, x, y, 0, BG_BLANK_TOP, WIDTH, height);
            y += height;
            blankHeight -= height;
        }

        guiGraphics.blit(BG, x, y, 0, BG_BLANK_TOP, WIDTH, BG_BOTTOM - BG_BLANK_TOP);

        for (var slot : getMenu().slots) {
            if (slot.y < CONTENT_TOP + contentHeight) {
                guiGraphics.blit(SLOT_BG, x + slot.x - 1, getGuiTop() + slot.y - 1, 206, 0, 18, 18);
            }
        }
    }
}
