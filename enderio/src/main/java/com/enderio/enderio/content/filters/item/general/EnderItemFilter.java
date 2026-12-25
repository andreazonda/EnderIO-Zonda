package com.enderio.enderio.content.filters.item.general;

import com.enderio.core.common.serialization.OrderedListCodec;
import com.enderio.core.common.util.EqualityUtil;
import com.enderio.enderio.api.filter.ItemFilter;
import com.enderio.enderio.content.filters.item.ItemFilterUtils;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.NonNullList;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.inventory.tooltip.TooltipComponent;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.items.IItemHandler;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Objects;

public record EnderItemFilter(NonNullList<ItemStack> matches, boolean isDenyList, boolean shouldCompareComponents,
        DamageFilterMode damageFilterMode, boolean shouldMatchTags, boolean isSticky)
        implements ItemFilter, TooltipComponent {

    public static final EnderItemFilter EMPTY = new EnderItemFilter(0);

    // TODO: 1.22: Change field names
    public static final Codec<EnderItemFilter> CODEC = RecordCodecBuilder.create(componentInstance -> componentInstance
            .group(OrderedListCodec.create(256, ItemStack.OPTIONAL_CODEC, ItemStack.EMPTY)
                    .fieldOf("items")
                    .forGetter(EnderItemFilter::matches),
                    Codec.BOOL.optionalFieldOf("isInvert", false).forGetter(EnderItemFilter::isDenyList),
                    Codec.BOOL.optionalFieldOf("isNbt", false).forGetter(EnderItemFilter::shouldCompareComponents),
                    DamageFilterMode.CODEC.optionalFieldOf("damageMode", DamageFilterMode.IGNORE)
                            .forGetter(EnderItemFilter::damageFilterMode),
                    Codec.BOOL.optionalFieldOf("shouldMatchTags", false).forGetter(EnderItemFilter::shouldMatchTags),
                    Codec.BOOL.optionalFieldOf("isSticky", false).forGetter(EnderItemFilter::isSticky))
            .apply(componentInstance, EnderItemFilter::new));

    public static final StreamCodec<RegistryFriendlyByteBuf, EnderItemFilter> STREAM_CODEC = StreamCodec.composite(
            ItemStack.OPTIONAL_STREAM_CODEC.apply(ByteBufCodecs.list(256)), EnderItemFilter::matches,
            ByteBufCodecs.BOOL, EnderItemFilter::isDenyList, ByteBufCodecs.BOOL,
            EnderItemFilter::shouldCompareComponents, DamageFilterMode.STREAM_CODEC, EnderItemFilter::damageFilterMode,
            ByteBufCodecs.BOOL, EnderItemFilter::shouldMatchTags, ByteBufCodecs.BOOL, EnderItemFilter::isSticky,
            EnderItemFilter::new);

    public EnderItemFilter(int size) {
        this(size, false, false, DamageFilterMode.IGNORE);
    }

    public EnderItemFilter(int size, boolean isDenyList, boolean shouldCompareComponents,
            DamageFilterMode damageFilterMode) {
        this(NonNullList.withSize(size, ItemStack.EMPTY), isDenyList, shouldCompareComponents, damageFilterMode, false,
                false);
    }

    public EnderItemFilter(List<ItemStack> matches, boolean isDenyList, boolean shouldCompareComponents,
            DamageFilterMode damageFilterMode) {
        this(matches, isDenyList, shouldCompareComponents, damageFilterMode, false, false);
    }

    public EnderItemFilter(List<ItemStack> matches, boolean isDenyList, boolean shouldCompareComponents,
            DamageFilterMode damageFilterMode, boolean shouldMatchTags, boolean isSticky) {
        this(NonNullList.withSize(matches.size(), ItemStack.EMPTY), isDenyList, shouldCompareComponents,
                damageFilterMode, shouldMatchTags, isSticky);

        for (int i = 0; i < matches.size(); i++) {
            this.matches.set(i, matches.get(i));
        }
    }

    @Override
    public ItemStack test(@Nullable IItemHandler target, ItemStack itemStack) {
        if (!damageFilterMode.test(itemStack)) {
            return ItemStack.EMPTY;
        }

        for (var match : matches) {
            if (match.isEmpty()) {
                continue;
            }

            if (ItemFilterUtils.doItemsMatch(match, itemStack, shouldCompareComponents, shouldMatchTags)) {
                return isDenyList ? ItemStack.EMPTY : itemStack;
            }
        }

        return isDenyList ? itemStack : ItemStack.EMPTY;
    }

    public EnderItemFilter withMatches(List<ItemStack> matches) {
        return new EnderItemFilter(matches, isDenyList, shouldCompareComponents, damageFilterMode, shouldMatchTags,
                isSticky);
    }

    public EnderItemFilter withDenyList(boolean isDenyList) {
        return new EnderItemFilter(matches, isDenyList, shouldCompareComponents, damageFilterMode, shouldMatchTags,
                isSticky);
    }

    public EnderItemFilter withCompareComponents(boolean shouldCompareComponents) {
        return new EnderItemFilter(matches, isDenyList, shouldCompareComponents, damageFilterMode, shouldMatchTags,
                isSticky);
    }

    public EnderItemFilter withDamageFilterMode(DamageFilterMode damageFilterMode) {
        return new EnderItemFilter(matches, isDenyList, shouldCompareComponents, damageFilterMode, shouldMatchTags,
                isSticky);
    }

    public EnderItemFilter withMatchTags(boolean shouldMatchTags) {
        return new EnderItemFilter(matches, isDenyList, shouldCompareComponents, damageFilterMode, shouldMatchTags,
                isSticky);
    }

    public EnderItemFilter withSticky(boolean isSticky) {
        return new EnderItemFilter(matches, isDenyList, shouldCompareComponents, damageFilterMode, shouldMatchTags,
                isSticky);
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }

        if (o == null || getClass() != o.getClass()) {
            return false;
        }

        EnderItemFilter other = (EnderItemFilter) o;
        return isDenyList == other.isDenyList &&
            shouldCompareComponents == other.shouldCompareComponents &&
            damageFilterMode == other.damageFilterMode &&
            shouldMatchTags == other.shouldMatchTags &&
            isSticky == other.isSticky &&
            EqualityUtil.areListsEqual(matches, other.matches, ItemStack::matches);
    }

    @Override
    public int hashCode() {
        return Objects.hash(EqualityUtil.hashListContents(matches, ItemStack::hashItemAndComponents), isDenyList, shouldCompareComponents, damageFilterMode, shouldMatchTags, isSticky);
    }
}
