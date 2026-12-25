package com.enderio.enderio.client.content.filters.item;

import com.enderio.core.client.gui.widgets.ToggleIconButton;
import com.enderio.enderio.EnderIO;
import com.enderio.enderio.content.filters.FiltersLang;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

import java.util.function.Supplier;

/**
 * The option buttons shared by item filter screens.
 */
public class ItemFilterButtons {

    private static final int SIZE = 16;

    private static final ResourceLocation ICON_ALLOW_LIST = EnderIO.rl("icon/allow_list");
    private static final ResourceLocation ICON_DENY_LIST = EnderIO.rl("icon/deny_list");
    private static final ResourceLocation ICON_MATCH_TAGS = EnderIO.rl("icon/match_item_tags");
    private static final ResourceLocation ICON_IGNORE_TAGS = EnderIO.rl("icon/ignore_item_tags");
    private static final ResourceLocation ICON_STICKY = EnderIO.rl("icon/sticky");
    private static final ResourceLocation ICON_NOT_STICKY = EnderIO.rl("icon/not_sticky");

    public static ToggleIconButton denyList(int x, int y, Supplier<Boolean> isDenyList, Runnable onPress) {
        return toggle(x, y, ICON_DENY_LIST, ICON_ALLOW_LIST, FiltersLang.FILTER_DENY_LIST,
                FiltersLang.FILTER_ALLOW_LIST, isDenyList, onPress);
    }

    public static ToggleIconButton matchTags(int x, int y, Supplier<Boolean> shouldMatchTags, Runnable onPress) {
        return toggle(x, y, ICON_MATCH_TAGS, ICON_IGNORE_TAGS, FiltersLang.FILTER_MATCH_ITEM_TAGS,
                FiltersLang.FILTER_IGNORE_ITEM_TAGS, shouldMatchTags, onPress);
    }

    public static ToggleIconButton sticky(int x, int y, Supplier<Boolean> isSticky, Runnable onPress) {
        return toggle(x, y, ICON_STICKY, ICON_NOT_STICKY, describe(FiltersLang.FILTER_STICKY),
                describe(FiltersLang.FILTER_NOT_STICKY), isSticky, onPress);
    }

    private static Component describe(Component title) {
        return Component.empty().append(title).append("\n").append(FiltersLang.FILTER_STICKY_DESCRIPTION);
    }

    private static ToggleIconButton toggle(int x, int y, ResourceLocation enabledIcon, ResourceLocation disabledIcon,
            Component enabledTooltip, Component disabledTooltip, Supplier<Boolean> getter, Runnable onPress) {
        return ToggleIconButton.of(x, y, SIZE, SIZE, enabledIcon, disabledIcon, enabledTooltip, disabledTooltip,
                getter, ignored -> onPress.run());
    }
}
