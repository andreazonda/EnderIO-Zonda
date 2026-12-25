package com.enderio.enderio.client.content.filters.item;

import com.enderio.core.client.gui.screen.EnderContainerScreen;
import com.enderio.core.client.gui.widgets.IconButton;
import com.enderio.core.client.gui.widgets.ToggleIconButton;
import com.enderio.enderio.EnderIO;
import com.enderio.enderio.content.filters.AbstractFilterMenu;
import com.enderio.enderio.content.filters.FiltersLang;
import com.enderio.enderio.content.filters.item.existing.ExistingItemFilterMenu;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;

public class ExistingItemFilterScreen extends EnderContainerScreen<ExistingItemFilterMenu> {

    private static final int BG_HEIGHT = 181;

    private static final int WIDTH = 183;
    private static final int HEIGHT = BG_HEIGHT + ExistingItemFilterMenu.BUTTON_ROW_HEIGHT;

    private static final int SLOTS_BOTTOM = 27 + ExistingItemFilterMenu.ROW_COUNT * 18;

    private static final ResourceLocation BG = EnderIO.rl("textures/gui/screens/filter_3x9.png");

    private static final ResourceLocation BACK_SPRITE = EnderIO.rl("icon/back");

    private static final ResourceLocation ICON_MATCH_COMPONENTS = EnderIO.rl("icon/match_components");
    private static final ResourceLocation ICON_IGNORE_COMPONENTS = EnderIO.rl("icon/ignore_components");

    private static final ResourceLocation ICON_ALLOW_LIST = EnderIO.rl("icon/allow_list");
    private static final ResourceLocation ICON_DENY_LIST = EnderIO.rl("icon/deny_list");

    private Button snapshotButton;
    private Button mergeButton;
    private Button clearButton;
    private Button previousPageButton;
    private Button nextPageButton;

    public ExistingItemFilterScreen(ExistingItemFilterMenu menu, Inventory playerInventory, Component title) {
        super(menu, playerInventory, title);

        this.shouldRenderLabels = true;

        this.titleLabelX = 28;
        this.titleLabelY = 14;

        this.inventoryLabelX += 6;
        this.inventoryLabelY = SLOTS_BOTTOM + ExistingItemFilterMenu.BUTTON_ROW_HEIGHT + 7;

        this.imageWidth = WIDTH;
        this.imageHeight = HEIGHT;
    }

    @Override
    protected void init() {
        super.init();

        addRenderableWidget(new IconButton(getGuiLeft() + 3, getGuiTop() + 3, 16, 16, BACK_SPRITE, null,
                () -> handleButtonPress(AbstractFilterMenu.BACK_BUTTON_ID)));

        // Snapshot controls
        int buttonY = getGuiTop() + SLOTS_BOTTOM + 3;
        snapshotButton = addMenuButton(14, buttonY, 60, 16, FiltersLang.SNAPSHOT, FiltersLang.SNAPSHOT_DESCRIPTION,
                ExistingItemFilterMenu.SNAPSHOT_BUTTON_ID);
        mergeButton = addMenuButton(77, buttonY, 48, 16, FiltersLang.SNAPSHOT_MERGE,
                FiltersLang.SNAPSHOT_MERGE_DESCRIPTION, ExistingItemFilterMenu.MERGE_BUTTON_ID);
        clearButton = addMenuButton(128, buttonY, 47, 16, FiltersLang.SNAPSHOT_CLEAR,
                FiltersLang.SNAPSHOT_CLEAR_DESCRIPTION, ExistingItemFilterMenu.CLEAR_BUTTON_ID);

        // Paging
        previousPageButton = addMenuButton(151, getGuiTop() + 12, 12, 12, Component.literal("<"),
                FiltersLang.PREVIOUS_PAGE, ExistingItemFilterMenu.PREVIOUS_PAGE_BUTTON_ID);
        nextPageButton = addMenuButton(163, getGuiTop() + 12, 12, 12, Component.literal(">"), FiltersLang.NEXT_PAGE,
                ExistingItemFilterMenu.NEXT_PAGE_BUTTON_ID);

        // Filter options
        int xPos = getGuiLeft() + WIDTH - 25;
        int yPos = getGuiTop() + SLOTS_BOTTOM + ExistingItemFilterMenu.BUTTON_ROW_HEIGHT;

        addRenderableWidget(new ToggleIconButton(xPos, yPos, 16, 16,
                (b) -> b ? ICON_MATCH_COMPONENTS : ICON_IGNORE_COMPONENTS,
                (b) -> b ? FiltersLang.FILTER_MATCH_COMPONENTS : FiltersLang.FILTER_IGNORE_COMPONENTS,
                getMenu()::shouldCompareComponents,
                (b) -> handleButtonPress(ExistingItemFilterMenu.SHOULD_COMPARE_COMPONENTS_BUTTON_ID)));

        xPos -= 18;

        addRenderableWidget(new ToggleIconButton(xPos, yPos, 16, 16, (b) -> b ? ICON_DENY_LIST : ICON_ALLOW_LIST,
                (b) -> b ? FiltersLang.FILTER_DENY_LIST : FiltersLang.FILTER_ALLOW_LIST, getMenu()::isInverted,
                (b) -> handleButtonPress(ExistingItemFilterMenu.IS_INVERTED_BUTTON_ID)));

        xPos -= 18;

        addRenderableWidget(ItemFilterButtons.matchTags(xPos, yPos, getMenu()::shouldMatchTags,
                () -> handleButtonPress(ExistingItemFilterMenu.SHOULD_MATCH_TAGS_BUTTON_ID)));

        xPos -= 18;

        addRenderableWidget(ItemFilterButtons.sticky(xPos, yPos, getMenu()::isSticky,
                () -> handleButtonPress(ExistingItemFilterMenu.IS_STICKY_BUTTON_ID)));

        updateButtons();
    }

    private Button addMenuButton(int x, int y, int width, int height, Component message, Component tooltip, int id) {
        return addRenderableWidget(Button.builder(message, b -> handleButtonPress(id))
                .bounds(getGuiLeft() + x, y, width, height)
                .tooltip(Tooltip.create(tooltip))
                .build());
    }

    @Override
    protected void containerTick() {
        super.containerTick();
        updateButtons();
    }

    private void updateButtons() {
        snapshotButton.active = getMenu().canTakeSnapshot();
        mergeButton.active = getMenu().canTakeSnapshot() && getMenu().hasSnapshot();
        clearButton.active = getMenu().hasSnapshot();

        previousPageButton.visible = getMenu().pageCount() > 1;
        previousPageButton.active = getMenu().page() > 0;
        nextPageButton.visible = getMenu().pageCount() > 1;
        nextPageButton.active = getMenu().page() < getMenu().pageCount() - 1;
    }

    @Override
    protected void renderBg(GuiGraphics guiGraphics, float v, int i, int i1) {
        // Repeat the empty strip below the slots to make room for the snapshot buttons.
        int stripTop = SLOTS_BOTTOM + 3;
        int stripHeight = ExistingItemFilterMenu.BUTTON_ROW_HEIGHT / 2;

        guiGraphics.blit(BG, getGuiLeft(), getGuiTop(), 0, 0, WIDTH, stripTop);
        guiGraphics.blit(BG, getGuiLeft(), getGuiTop() + stripTop, 0, stripTop, WIDTH, stripHeight);
        guiGraphics.blit(BG, getGuiLeft(), getGuiTop() + stripTop + stripHeight, 0, stripTop, WIDTH, stripHeight);
        guiGraphics.blit(BG, getGuiLeft(), getGuiTop() + stripTop + stripHeight * 2, 0, stripTop, WIDTH,
                BG_HEIGHT - stripTop);
    }
}
