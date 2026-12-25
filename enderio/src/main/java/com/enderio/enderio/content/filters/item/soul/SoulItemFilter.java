package com.enderio.enderio.content.filters.item.soul;

import com.enderio.enderio.api.EnderIOCapabilities;
import com.enderio.enderio.api.filter.ItemFilter;
import com.enderio.enderio.api.soul.Soul;
import com.enderio.enderio.content.filters.soul.EnderSoulFilter;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.items.IItemHandler;
import org.jetbrains.annotations.Nullable;

/**
 * Lets a soul filter be used as an item filter, which matches items by the soul bound to them.
 * Items without a soul are treated like souls that aren't in the filter.
 */
public record SoulItemFilter(EnderSoulFilter filter) implements ItemFilter {

    @Override
    public ItemStack test(@Nullable IItemHandler target, ItemStack stack) {
        var soulBindable = stack.getCapability(EnderIOCapabilities.SOUL_BINDABLE_ITEM);
        var soul = soulBindable == null ? Soul.EMPTY : soulBindable.getBoundSoul();

        boolean isAllowed = soul.isEmpty() ? filter.isDenyList() : filter.test(soul);
        return isAllowed ? stack : ItemStack.EMPTY;
    }

    @Override
    public boolean isSticky() {
        return filter.isSticky();
    }
}
