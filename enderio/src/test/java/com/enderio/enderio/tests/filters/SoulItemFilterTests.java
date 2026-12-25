package com.enderio.enderio.tests.filters;

import com.enderio.enderio.api.EnderIOCapabilities;
import com.enderio.enderio.api.soul.Soul;
import com.enderio.enderio.content.filters.soul.EnderSoulFilter;
import com.enderio.enderio.content.tools.vials.SoulVialItem;
import com.enderio.enderio.init.EIODataComponents;
import com.enderio.enderio.init.EIOItems;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.testframework.junit.EphemeralTestServerProvider;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import java.util.List;

@ExtendWith(EphemeralTestServerProvider.class)
public class SoulItemFilterTests {

    @Test
    public void testAllowListMatchesItemsWithTheSoul(MinecraftServer server) {
        var filter = filterOf(false);

        assertAllowed(true, filter, SoulVialItem.forSoul(Soul.of(EntityType.COW)));
        assertAllowed(false, filter, SoulVialItem.forSoul(Soul.of(EntityType.PIG)));
        assertAllowed(false, filter, new ItemStack(EIOItems.SOUL_VIAL.get()));
        assertAllowed(false, filter, new ItemStack(Items.DIRT));
    }

    @Test
    public void testDenyListAllowsEverythingElse(MinecraftServer server) {
        var filter = filterOf(true);

        assertAllowed(false, filter, SoulVialItem.forSoul(Soul.of(EntityType.COW)));
        assertAllowed(true, filter, SoulVialItem.forSoul(Soul.of(EntityType.PIG)));
        assertAllowed(true, filter, new ItemStack(Items.DIRT));
    }

    private static ItemStack filterOf(boolean isDenyList) {
        var stack = new ItemStack(EIOItems.BIG_SOUL_FILTER.get());
        stack.set(EIODataComponents.SOUL_FILTER, new EnderSoulFilter(List.of(Soul.EMPTY, Soul.of(EntityType.COW)), isDenyList, false));
        return stack;
    }

    private static void assertAllowed(boolean expected, ItemStack filterStack, ItemStack stack) {
        var filter = filterStack.getCapability(EnderIOCapabilities.ITEM_FILTER);
        Assertions.assertNotNull(filter);
        Assertions.assertEquals(expected, !filter.test(stack, null).isEmpty(), stack + " " + stack.getComponentsPatch());
    }
}
