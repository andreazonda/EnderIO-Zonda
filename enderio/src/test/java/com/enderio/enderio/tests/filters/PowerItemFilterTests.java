package com.enderio.enderio.tests.filters;

import com.enderio.enderio.content.filters.item.power.PowerItemFilter;
import com.enderio.enderio.content.filters.item.power.PowerItemFilter.Comparison;
import com.enderio.enderio.init.EIODataComponents;
import com.enderio.enderio.init.EIOItems;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.testframework.junit.EphemeralTestServerProvider;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

@ExtendWith(EphemeralTestServerProvider.class)
public class PowerItemFilterTests {

    @Test
    public void testDefaultOnlyAllowsFullItems(MinecraftServer server) {
        assertAllowed(true, PowerItemFilter.DEFAULT, charged(1, 1));
        assertAllowed(false, PowerItemFilter.DEFAULT, charged(1, 2));
        assertAllowed(false, PowerItemFilter.DEFAULT, charged(0, 1));
    }

    @Test
    public void testComparisons(MinecraftServer server) {
        // Expected results at 25%, 50% and 75% when comparing to 50%.
        assertComparison(Comparison.LESS, true, false, false);
        assertComparison(Comparison.LESS_OR_EQUAL, true, true, false);
        assertComparison(Comparison.EQUAL, false, true, false);
        assertComparison(Comparison.MORE_OR_EQUAL, false, true, true);
        assertComparison(Comparison.MORE, false, false, true);
    }

    @Test
    public void testItemsWithoutEnergyNeverPass(MinecraftServer server) {
        for (var comparison : Comparison.values()) {
            for (int level = 0; level <= PowerItemFilter.MAX_LEVEL; level++) {
                assertAllowed(false, new PowerItemFilter(comparison, level, false), new ItemStack(Items.DIRT));
            }
        }
    }

    private static void assertComparison(Comparison comparison, boolean quarter, boolean half, boolean threeQuarters) {
        var filter = new PowerItemFilter(comparison, 2, false);
        assertAllowed(quarter, filter, charged(1, 4));
        assertAllowed(half, filter, charged(2, 4));
        assertAllowed(threeQuarters, filter, charged(3, 4));
    }

    private static void assertAllowed(boolean expected, PowerItemFilter filter, ItemStack stack) {
        Assertions.assertEquals(expected, !filter.test(stack, null).isEmpty(), filter + " with " + stack.getComponentsPatch());
    }

    private static ItemStack charged(int numerator, int denominator) {
        var stack = new ItemStack(EIOItems.TRAVEL_STAFF.get());
        int capacity = stack.getCapability(Capabilities.EnergyStorage.ITEM).getMaxEnergyStored();
        stack.set(EIODataComponents.ENERGY, (int) ((long) capacity * numerator / denominator));
        return stack;
    }
}
