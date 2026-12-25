package com.enderio.enderio.content.tools;

import com.enderio.core.common.util.TooltipUtil;
import com.enderio.enderio.api.EnderIOCapabilities;
import com.enderio.enderio.api.io.SideConfig;
import com.enderio.enderio.content.conduits.ConduitLang;
import com.enderio.enderio.content.conduits.display.ConduitDisplay;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;

public class YetaWrenchItem extends Item {

    public YetaWrenchItem(Properties properties) {
        super(properties.stacksTo(1));
    }

    @Override
    public InteractionResult onItemUseFirst(ItemStack stack, UseOnContext context) {
        Level level = context.getLevel();
        BlockPos pos = context.getClickedPos();

        // Check for side config capability
        SideConfig sideConfig = level.getCapability(EnderIOCapabilities.SIDE_CONFIG, pos, context.getClickedFace());
        if (sideConfig != null) {
            sideConfig.cycleMode();
            return InteractionResult.sidedSuccess(level.isClientSide());
        }

        return super.onItemUseFirst(stack, context);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltipComponents, TooltipFlag tooltipFlag) {
        super.appendHoverText(stack, context, tooltipComponents, tooltipFlag);

        tooltipComponents.add(TooltipUtil.styledWithArgs(ConduitLang.DISPLAY_TOOLTIP,
            ConduitDisplay.getName(ConduitDisplay.getDisplayedType(stack))));
        tooltipComponents.add(ConduitLang.DISPLAY_HINT);
    }
}
