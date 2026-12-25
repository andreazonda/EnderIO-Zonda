package com.enderio.enderio.api.filter;

import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.IItemHandlerModifiable;
import org.jetbrains.annotations.ApiStatus;
import org.jetbrains.annotations.Nullable;

import java.util.function.Supplier;

// TODO: Needs better name
@ApiStatus.Experimental
@ApiStatus.AvailableSince(value = "8.0.0")
public interface FilterMenuProvider {
    void openMenu(ServerPlayer player, IItemHandlerModifiable itemHandler, int slot, @Nullable Runnable goBackRunnable);

    /**
     * Open the menu for a filter which is installed somewhere that is connected to an inventory.
     * @param connectedInventory Gets the inventory being filtered, or null if there currently isn't one.
     */
    @ApiStatus.AvailableSince(value = "8.2.16")
    default void openMenu(ServerPlayer player, IItemHandlerModifiable itemHandler, int slot,
            Supplier<@Nullable IItemHandler> connectedInventory, @Nullable Runnable goBackRunnable) {
        openMenu(player, itemHandler, slot, goBackRunnable);
    }
}
