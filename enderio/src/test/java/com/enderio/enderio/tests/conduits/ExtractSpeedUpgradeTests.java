package com.enderio.enderio.tests.conduits;

import com.enderio.enderio.content.conduits.upgrade.ExtractSpeedUpgradeItem;
import com.enderio.enderio.init.EIOItems;
import net.minecraft.world.item.ItemStack;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

public class ExtractSpeedUpgradeTests {

    @Test
    public void testNoUpgradeKeepsTheConduitSpeed() {
        Assertions.assertEquals(32, ExtractSpeedUpgradeItem.getItemsPerCycle(ItemStack.EMPTY, 32, 20));
        Assertions.assertEquals(200, ExtractSpeedUpgradeItem.getFluidPerTick(ItemStack.EMPTY, 200));
    }

    @Test
    public void testEachUpgradeAddsFourItemsEveryTenTicks() {
        Assertions.assertEquals(40, ExtractSpeedUpgradeItem.getItemsPerCycle(upgrades(1), 32, 20));
        Assertions.assertEquals(152, ExtractSpeedUpgradeItem.getItemsPerCycle(upgrades(15), 32, 20));
        Assertions.assertEquals(68, ExtractSpeedUpgradeItem.getItemsPerCycle(upgrades(1), 64, 10));
        Assertions.assertEquals(124, ExtractSpeedUpgradeItem.getItemsPerCycle(upgrades(15), 64, 10));
    }

    @Test
    public void testDowngradeLimitsTheItemsPerCycle() {
        Assertions.assertEquals(1, ExtractSpeedUpgradeItem.getItemsPerCycle(downgrades(1), 32, 20));
        Assertions.assertEquals(3, ExtractSpeedUpgradeItem.getItemsPerCycle(downgrades(3), 64, 10));
        // Never speeds up a slower conduit.
        Assertions.assertEquals(2, ExtractSpeedUpgradeItem.getItemsPerCycle(downgrades(3), 2, 20));
    }

    @Test
    public void testFluidSpeeds() {
        Assertions.assertEquals(400, ExtractSpeedUpgradeItem.getFluidPerTick(upgrades(1), 200));
        Assertions.assertEquals(3200, ExtractSpeedUpgradeItem.getFluidPerTick(upgrades(15), 200));
        Assertions.assertEquals(11000, ExtractSpeedUpgradeItem.getFluidPerTick(upgrades(15), 8000));
        Assertions.assertEquals(50, ExtractSpeedUpgradeItem.getFluidPerTick(downgrades(1), 200));
        Assertions.assertEquals(150, ExtractSpeedUpgradeItem.getFluidPerTick(downgrades(3), 200));
    }

    @Test
    public void testStackSizeLimitsTheNumberOfUpgrades() {
        Assertions.assertEquals(15, upgrades(1).getMaxStackSize());
        Assertions.assertEquals(3, downgrades(1).getMaxStackSize());
    }

    private static ItemStack upgrades(int count) {
        return new ItemStack(EIOItems.EXTRACT_SPEED_UPGRADE.get(), count);
    }

    private static ItemStack downgrades(int count) {
        return new ItemStack(EIOItems.EXTRACT_SPEED_DOWNGRADE.get(), count);
    }
}
