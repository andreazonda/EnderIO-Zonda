package com.enderio.enderio.content.filters;

import com.enderio.enderio.EnderIO;
import net.minecraft.ChatFormatting;
import net.minecraft.Util;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;

public class FiltersLang {

    public static final MutableComponent CONFIGURED = tooltip("configured");
    public static final MutableComponent UNCONFIGURED_HINT = tooltip("unconfigured_hint").withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC);
    public static final MutableComponent FILTER_CONFIG_NOT_ALLOWED_COMPONENT_MATCH = tooltip("not_allowed_component_match").withStyle(ChatFormatting.RED);

    public static final Component FILTER_ALLOW_LIST = gui("allow_list");
    public static final Component FILTER_DENY_LIST = gui("deny_list");

    public static final Component FILTER_MATCH_COMPONENTS = gui("match_components");
    public static final Component FILTER_IGNORE_COMPONENTS = gui("ignore_components");
    public static final Component FILTER_MATCH_TAGS = gui("match_tags");
    public static final Component FILTER_IGNORE_TAGS = gui("ignore_tags");
    public static final Component FILTER_MATCH_ITEM_TAGS = gui("match_item_tags");
    public static final Component FILTER_IGNORE_ITEM_TAGS = gui("ignore_item_tags");
    public static final Component FILTER_STICKY = gui("sticky");
    public static final Component FILTER_NOT_STICKY = gui("not_sticky");
    public static final MutableComponent FILTER_STICKY_DESCRIPTION = gui("sticky_description").withStyle(ChatFormatting.GRAY);
    public static final Component DAMAGE_FILTER_MODE = gui("damage_filter");

    public static final MutableComponent POWER_LEVEL = tooltip("power_level");
    public static final Component POWER_STORED = gui("power_stored");
    public static final Component POWER_COMPARISON_DESCRIPTION = gui("power_comparison_description");
    public static final Component POWER_LEVEL_DESCRIPTION = gui("power_level_description");

    public static final MutableComponent SNAPSHOT_USE_HINT = tooltip("snapshot_use_hint").withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC);
    public static final Component USING_SNAPSHOT = tooltip("using_snapshot");
    public static final Component USING_CONNECTED_INVENTORY = tooltip("using_connected_inventory");

    public static final Component SNAPSHOT = gui("snapshot");
    public static final Component SNAPSHOT_DESCRIPTION = gui("snapshot_description");
    public static final Component SNAPSHOT_MERGE = gui("snapshot_merge");
    public static final Component SNAPSHOT_MERGE_DESCRIPTION = gui("snapshot_merge_description");
    public static final Component SNAPSHOT_CLEAR = gui("snapshot_clear");
    public static final Component SNAPSHOT_CLEAR_DESCRIPTION = gui("snapshot_clear_description");
    public static final Component SNAPSHOT_UPDATED = gui("snapshot_updated");
    public static final Component SNAPSHOT_NOT_UPDATED = gui("snapshot_not_updated");
    public static final Component SNAPSHOT_FULL = gui("snapshot_full");
    public static final Component PREVIOUS_PAGE = gui("previous_page");
    public static final Component NEXT_PAGE = gui("next_page");

    // TODO: Consider making these common keys
    public static final MutableComponent GUI_FILTER = gui("filter");
    public static final MutableComponent GUI_CONFIRM = gui("confirm");

    private static MutableComponent gui(String path) {
        return create("gui", path);
    }

    private static MutableComponent tooltip(String path) {
        return create("tooltip", path);
    }

    private static MutableComponent create(String type, String path) {
        return Component.translatable(Util.makeDescriptionId(type, EnderIO.rl("filter/" + path)));
    }
}
