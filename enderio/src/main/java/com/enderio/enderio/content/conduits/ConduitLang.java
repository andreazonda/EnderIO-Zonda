package com.enderio.enderio.content.conduits;

import com.enderio.enderio.EnderIO;
import com.enderio.enderio.api.EnderIORegistries;
import com.enderio.enderio.api.conduits.ConduitType;
import net.minecraft.ChatFormatting;
import net.minecraft.Util;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;

import java.util.Objects;

public class ConduitLang {

    // region Common Gui Labels

    // TODO: Common GUI labels should probably be exposed in the API for other screen types to consume.
    public static final MutableComponent CHANNEL = gui("channel");
    public static final MutableComponent REDSTONE_CHANNEL = gui("redstone_channel");
    public static final MutableComponent ROUND_ROBIN_ENABLED = gui("round_robin/enabled");
    public static final MutableComponent ROUND_ROBIN_DISABLED = gui("round_robin/disabled");
    public static final MutableComponent SELF_FEED_ENABLED = gui("self_feed/enabled");
    public static final MutableComponent SELF_FEED_DISABLED = gui("self_feed/disabled");

    public static final MutableComponent INSERT = gui("insert");
    public static final MutableComponent EXTRACT = gui("extract");
    public static final MutableComponent INPUT = gui("input");
    public static final MutableComponent OUTPUT = gui("output");
    public static final MutableComponent PRIORITY = gui("priority");

    public static final MutableComponent ERROR_NO_SCREEN_TYPE = gui("error/no_screen_type");

    // endregion

    // region Fluid Gui Labels

    public static final MutableComponent FLUID_CONDUIT_CHANGE_FLUID1 = gui("fluid/change_fluid1");
    public static final MutableComponent FLUID_CONDUIT_CHANGE_FLUID2 = gui("fluid/change_fluid2");
    public static final MutableComponent FLUID_CONDUIT_CHANGE_FLUID3 = gui("fluid/change_fluid3");

    // endregion

    // region Redstone Gui Labels

    public static final MutableComponent REDSTONE_CONDUIT_SIGNAL_COLOR = gui("redstone/signal_color");
    public static final MutableComponent REDSTONE_CONDUIT_STRONG_SIGNAL = gui("redstone/strong_signal");

    // endregion

    // region Conduit Tooltips

    public static final MutableComponent GRAPH_TICK_RATE_TOOLTIP = tooltip("graph_tick_rate");
    public static final MutableComponent ENERGY_RATE_TOOLTIP = tooltip("energy/rate");
    public static final MutableComponent FLUID_RAW_RATE_TOOLTIP = tooltip("fluid/raw_rate");
    public static final MutableComponent FLUID_EFFECTIVE_RATE_TOOLTIP = tooltip("fluid/effective_rate");
    public static final MutableComponent ITEM_RAW_RATE_TOOLTIP = tooltip("item/raw_rate");
    public static final MutableComponent ITEM_EFFECTIVE_RATE_TOOLTIP = tooltip("item/effective_rate");
    public static final MutableComponent ITEM_FILTER_SLOT_TOOLTIP = tooltip("slot/item_filter");
    public static final MutableComponent REDSTONE_FILTER_SLOT_TOOLTIP = tooltip("slot/redstone_filter");
    public static final MutableComponent FLUID_FILTER_SLOT_TOOLTIP = tooltip("slot/fluid_filter");
    public static final MutableComponent UPGRADE_SLOT_TOOLTIP = tooltip("slot/upgrade");
    public static final MutableComponent UPGRADE_USE_HINT = tooltip("upgrade/use_hint").withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC);
    public static final MutableComponent SPEED_UPGRADE_ITEMS_TOOLTIP = tooltip("upgrade/speed_items");
    public static final MutableComponent SPEED_UPGRADE_FLUID_TOOLTIP = tooltip("upgrade/speed_fluid");
    public static final MutableComponent SPEED_DOWNGRADE_ITEMS_TOOLTIP = tooltip("upgrade/downgrade_items");
    public static final MutableComponent SPEED_DOWNGRADE_FLUID_TOOLTIP = tooltip("upgrade/downgrade_fluid");

    // endregion

    // region Facade Tooltips

    public static final MutableComponent TRANSPARENT_FACADE_TOOLTIP = tooltip("facade/transparent");
    public static final MutableComponent BLAST_RESIST_FACADE_TOOLTIP = tooltip("facade/blast_resist");

    // endregion

    // region Probe

    public static final MutableComponent CONDUIT_PROBE_MODE_TOOLTIP = tooltip("probe/mode");
    public static final MutableComponent CONDUIT_PROBE_STATE_PROBE = tooltip("probe/probe");
    public static final MutableComponent CONDUIT_PROBE_STATE_COPY_PASTE = tooltip("probe/copy_paste");
    public static final MutableComponent CONDUIT_PROBE_CONTAINS_COPIED = tooltip("probe/mode/contains_copied");
    public static final MutableComponent CONDUIT_PROBE_MESSAGE_SWITCHED_MODE = message("probe/switched_mode");
    public static final MutableComponent CONDUIT_PROBE_MESSAGE_COPIED = message("probe/copied");
    public static final MutableComponent CONDUIT_PROBE_MESSAGE_PASTED = message("probe/pasted");

    // endregion

    // region Probe Messages

    public static final MutableComponent PROBE_CONNECTED_TO = message("probe/connected_to");
    public static final MutableComponent PROBE_NO_CONNECTIONS = message("probe/no_connections");
    public static final MutableComponent PROBE_NETWORK = message("probe/network");
    public static final MutableComponent PROBE_NETWORK_PARTIALLY_LOADED = message("probe/network_partially_loaded");
    public static final MutableComponent PROBE_INSERTS_INTO = message("probe/inserts_into");
    public static final MutableComponent PROBE_SAMPLE_INSERTS_INTO = message("probe/sample_inserts_into");
    public static final MutableComponent PROBE_NO_TARGETS = message("probe/no_targets");
    public static final MutableComponent PROBE_EXTRACTION_PAUSED = message("probe/extraction_paused");
    public static final MutableComponent PROBE_RECEIVES_FROM = message("probe/receives_from");
    public static final MutableComponent PROBE_SAMPLE_RECEIVES_FROM = message("probe/sample_receives_from");
    public static final MutableComponent PROBE_NO_SOURCES = message("probe/no_sources");
    public static final MutableComponent PROBE_TARGET = message("probe/target");
    public static final MutableComponent PROBE_ENERGY_STORED = message("probe/energy_stored");
    public static final MutableComponent PROBE_REDSTONE_CHANNEL = message("probe/redstone_channel");
    public static final MutableComponent PROBE_REDSTONE_READS = message("probe/redstone_reads");
    public static final MutableComponent PROBE_REDSTONE_STRONG = message("probe/redstone_strong");
    public static final MutableComponent PROBE_REDSTONE_WEAK = message("probe/redstone_weak");

    // endregion

    // region Conduit Display

    public static final MutableComponent DISPLAY_ALL = message("display/all");
    public static final MutableComponent DISPLAY_MESSAGE = message("display/changed");
    public static final MutableComponent DISPLAY_TOOLTIP = tooltip("display");
    public static final MutableComponent DISPLAY_HINT = tooltip("display/hint").withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC);

    public static Component typeName(ConduitType<?, ?> type) {
        var id = Objects.requireNonNull(EnderIORegistries.CONDUIT_TYPE.getKey(type));
        return Component.translatableWithFallback(Util.makeDescriptionId("conduit_type", id), id.getPath());
    }

    // endregion

    private static MutableComponent gui(String path) {
        return create("gui", path);
    }

    private static MutableComponent tooltip(String path) {
        return create("tooltip", path);
    }

    private static MutableComponent message(String path) {
        return create("message", path);
    }

    private static MutableComponent create(String type, String path) {
        return Component.translatable(Util.makeDescriptionId(type, EnderIO.rl("conduit/" + path)));
    }
}
