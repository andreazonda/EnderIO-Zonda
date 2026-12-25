package com.enderio.enderio.content.conduits.upgrade;

import com.enderio.core.common.util.TooltipUtil;
import com.enderio.enderio.content.conduits.ConduitLang;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

import java.util.List;

/**
 * Changes how quickly a conduit connection extracts from the block it is connected to.
 * The effect grows with the number of upgrades in the stack, by the same amounts as in 1.12.2.
 */
public class ExtractSpeedUpgradeItem extends Item {

    // Each upgrade adds 4 items every 10 ticks, or 200 mB every tick.
    private static final int ITEMS_PER_UPGRADE = 4;
    private static final int ITEMS_PER_UPGRADE_TICKS = 10;
    private static final int FLUID_PER_UPGRADE = 200;

    private final Type type;

    public ExtractSpeedUpgradeItem(Properties properties, Type type) {
        super(properties.stacksTo(type.maxUpgrades));
        this.type = type;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltipComponents,
            TooltipFlag tooltipFlag) {
        super.appendHoverText(stack, context, tooltipComponents, tooltipFlag);

        tooltipComponents.add(ConduitLang.UPGRADE_USE_HINT);
        switch (type) {
        case UPGRADE -> {
            tooltipComponents.add(TooltipUtil.styledWithArgs(ConduitLang.SPEED_UPGRADE_ITEMS_TOOLTIP,
                    ITEMS_PER_UPGRADE * stack.getCount() * 20 / ITEMS_PER_UPGRADE_TICKS));
            tooltipComponents.add(TooltipUtil.styledWithArgs(ConduitLang.SPEED_UPGRADE_FLUID_TOOLTIP,
                    FLUID_PER_UPGRADE * stack.getCount()));
        }
        case DOWNGRADE -> {
            tooltipComponents.add(TooltipUtil.styledWithArgs(ConduitLang.SPEED_DOWNGRADE_ITEMS_TOOLTIP, stack.getCount()));
            tooltipComponents.add(TooltipUtil.styledWithArgs(ConduitLang.SPEED_DOWNGRADE_FLUID_TOOLTIP,
                    stack.getCount() * 100 / (type.maxUpgrades + 1)));
        }
        }
    }

    public static boolean isUpgrade(ItemStack stack) {
        return stack.getItem() instanceof ExtractSpeedUpgradeItem;
    }

    /**
     * @param upgrade the contents of the upgrade slot.
     * @param itemsPerCycle the number of items extracted each cycle without an upgrade.
     * @param ticksPerCycle the length of a cycle.
     * @return the number of items to extract each cycle.
     */
    public static int getItemsPerCycle(ItemStack upgrade, int itemsPerCycle, int ticksPerCycle) {
        if (!(upgrade.getItem() instanceof ExtractSpeedUpgradeItem item)) {
            return itemsPerCycle;
        }

        return switch (item.type) {
        case UPGRADE -> itemsPerCycle + ITEMS_PER_UPGRADE * upgrade.getCount() * ticksPerCycle / ITEMS_PER_UPGRADE_TICKS;
        case DOWNGRADE -> Math.min(itemsPerCycle, upgrade.getCount());
        };
    }

    /**
     * @param upgrade the contents of the upgrade slot.
     * @param fluidPerTick the amount of fluid extracted each tick without an upgrade.
     * @return the amount of fluid to extract each tick.
     */
    public static int getFluidPerTick(ItemStack upgrade, int fluidPerTick) {
        if (!(upgrade.getItem() instanceof ExtractSpeedUpgradeItem item)) {
            return fluidPerTick;
        }

        return switch (item.type) {
        case UPGRADE -> fluidPerTick + FLUID_PER_UPGRADE * upgrade.getCount();
        case DOWNGRADE -> fluidPerTick * upgrade.getCount() / (item.type.maxUpgrades + 1);
        };
    }

    public enum Type {
        UPGRADE(15), DOWNGRADE(3);

        private final int maxUpgrades;

        Type(int maxUpgrades) {
            this.maxUpgrades = maxUpgrades;
        }
    }
}
