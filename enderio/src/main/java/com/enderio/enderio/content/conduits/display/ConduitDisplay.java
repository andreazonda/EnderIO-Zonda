package com.enderio.enderio.content.conduits.display;

import com.enderio.core.common.util.TooltipUtil;
import com.enderio.enderio.api.EnderIORegistries;
import com.enderio.enderio.api.conduits.Conduit;
import com.enderio.enderio.api.conduits.ConduitType;
import com.enderio.enderio.content.conduits.ConduitLang;
import com.enderio.enderio.foundation.network.packets.ServerboundSetDisplayedConduitTypePacket;
import com.enderio.enderio.init.EIODataComponents;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.function.Predicate;

/**
 * Handles which type of conduit is shown to a player holding a Yeta Wrench.
 * All other conduits are hidden and can't be interacted with.
 */
public final class ConduitDisplay {

    private ConduitDisplay() {
    }

    /**
     * @return the only type of conduit the player can see, or null if all conduits are visible.
     */
    @Nullable
    public static ConduitType<?, ?> getDisplayedType(@Nullable Player player) {
        if (player == null) {
            return null;
        }

        var type = getDisplayedType(player.getMainHandItem());
        return type != null ? type : getDisplayedType(player.getOffhandItem());
    }

    /**
     * @return the type of conduit selected by a wrench, or null if it shows all conduits.
     */
    @Nullable
    public static ConduitType<?, ?> getDisplayedType(ItemStack wrench) {
        // The type may no longer exist if a mod was removed.
        var id = wrench.get(EIODataComponents.DISPLAYED_CONDUIT_TYPE);
        return id == null ? null : EnderIORegistries.CONDUIT_TYPE.get(id);
    }

    public static Predicate<Holder<Conduit<?, ?>>> visibleTo(@Nullable Player player) {
        var type = getDisplayedType(player);
        return conduit -> type == null || conduit.value().type() == type;
    }

    /**
     * Select the next or previous type of conduit to display. All conduits are displayed between the last and first type.
     */
    public static void cycle(Player player, ItemStack wrench, boolean forwards) {
        List<ConduitType<?, ?>> types = new ArrayList<>(EnderIORegistries.CONDUIT_TYPE.stream()
                .sorted(Comparator.comparing(EnderIORegistries.CONDUIT_TYPE::getKey))
                .toList());
        types.add(null);

        int index = types.indexOf(getDisplayedType(wrench)) + (forwards ? 1 : -1);
        var type = types.get(Math.floorMod(index, types.size()));

        setDisplayedType(wrench, type);
        if (player.level().isClientSide()) {
            PacketDistributor.sendToServer(new ServerboundSetDisplayedConduitTypePacket(
                    Optional.ofNullable(wrench.get(EIODataComponents.DISPLAYED_CONDUIT_TYPE))));
        }

        player.displayClientMessage(TooltipUtil.withArgs(ConduitLang.DISPLAY_MESSAGE, getName(type)), true);
    }

    public static Component getName(@Nullable ConduitType<?, ?> type) {
        return type == null ? ConduitLang.DISPLAY_ALL : ConduitLang.typeName(type);
    }

    public static void setDisplayedType(ItemStack wrench, @Nullable ConduitType<?, ?> type) {
        if (type == null) {
            wrench.remove(EIODataComponents.DISPLAYED_CONDUIT_TYPE);
        } else {
            wrench.set(EIODataComponents.DISPLAYED_CONDUIT_TYPE, EnderIORegistries.CONDUIT_TYPE.getKey(type));
        }
    }
}
