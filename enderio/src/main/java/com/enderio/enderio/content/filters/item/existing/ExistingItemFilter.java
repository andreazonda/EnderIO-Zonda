package com.enderio.enderio.content.filters.item.existing;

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

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * A filter that matches the items which exist in an inventory.
 *
 * <p>With a snapshot, stacks are compared to the items that were in the inventory when the snapshot was taken.
 * Without one, they are compared to the current contents of the target inventory.
 */
public record ExistingItemFilter(boolean hasSnapshot, NonNullList<ItemStack> snapshot, boolean shouldCompareComponents,
        boolean isInverted, boolean shouldMatchTags, boolean isSticky) implements ItemFilter, TooltipComponent {

    /**
     * The most items a snapshot can hold. Both codecs reject anything larger.
     */
    public static final int MAX_SNAPSHOT_SIZE = 256;

    public static final ExistingItemFilter EMPTY = new ExistingItemFilter(false, List.of(), false, false);

    public static final Codec<ExistingItemFilter> CODEC = RecordCodecBuilder
            .create(componentInstance -> componentInstance
                    .group(Codec.BOOL.fieldOf("hasSnapshot").forGetter(ExistingItemFilter::hasSnapshot),
                            OrderedListCodec.create(MAX_SNAPSHOT_SIZE, ItemStack.OPTIONAL_CODEC, ItemStack.EMPTY)
                                    .fieldOf("snapshot")
                                    .forGetter(ExistingItemFilter::snapshot),
                            Codec.BOOL.fieldOf("shouldCompareComponents")
                                    .forGetter(ExistingItemFilter::shouldCompareComponents),
                            Codec.BOOL.fieldOf("isDenyList").forGetter(ExistingItemFilter::isInverted),
                            Codec.BOOL.optionalFieldOf("shouldMatchTags", false)
                                    .forGetter(ExistingItemFilter::shouldMatchTags),
                            Codec.BOOL.optionalFieldOf("isSticky", false).forGetter(ExistingItemFilter::isSticky))
                    .apply(componentInstance, ExistingItemFilter::new));

    public static final StreamCodec<RegistryFriendlyByteBuf, ExistingItemFilter> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.BOOL, ExistingItemFilter::hasSnapshot,
            ItemStack.OPTIONAL_STREAM_CODEC.apply(ByteBufCodecs.list(MAX_SNAPSHOT_SIZE)), ExistingItemFilter::snapshot,
            ByteBufCodecs.BOOL, ExistingItemFilter::shouldCompareComponents, ByteBufCodecs.BOOL,
            ExistingItemFilter::isInverted, ByteBufCodecs.BOOL, ExistingItemFilter::shouldMatchTags,
            ByteBufCodecs.BOOL, ExistingItemFilter::isSticky, ExistingItemFilter::new);

    public ExistingItemFilter(boolean hasSnapshot, List<ItemStack> snapshot, boolean shouldCompareComponents,
            boolean isInverted) {
        this(hasSnapshot, snapshot, shouldCompareComponents, isInverted, false, false);
    }

    public ExistingItemFilter(boolean hasSnapshot, List<ItemStack> snapshot, boolean shouldCompareComponents,
            boolean isInverted, boolean shouldMatchTags, boolean isSticky) {
        this(hasSnapshot, NonNullList.withSize(snapshot.size(), ItemStack.EMPTY), shouldCompareComponents, isInverted,
                shouldMatchTags, isSticky);

        for (int i = 0; i < snapshot.size(); i++) {
            this.snapshot.set(i, snapshot.get(i));
        }
    }

    @Override
    public ItemStack test(@Nullable IItemHandler target, ItemStack stack) {
        boolean exists;
        if (hasSnapshot) {
            exists = containsMatch(snapshot, stack);
        } else {
            exists = target != null && containsMatch(target, stack);
        }

        return exists != isInverted ? stack : ItemStack.EMPTY;
    }

    private List<ItemStack> collectNewItems(List<ItemStack> existing, IItemHandler inventory) {
        var items = new ArrayList<>(existing);
        for (int i = 0; i < inventory.getSlots() && items.size() < MAX_SNAPSHOT_SIZE; i++) {
            var stack = inventory.getStackInSlot(i);
            // Never skip items which only share a tag, or they would be lost when tag matching is turned off.
            if (!stack.isEmpty() && items.stream().noneMatch(item -> isSameEntry(item, stack))) {
                items.add(stack.copyWithCount(1));
            }
        }

        return items;
    }

    private boolean containsMatch(List<ItemStack> items, ItemStack stack) {
        for (var item : items) {
            if (matches(item, stack)) {
                return true;
            }
        }

        return false;
    }

    private boolean containsMatch(IItemHandler inventory, ItemStack stack) {
        for (int i = 0; i < inventory.getSlots(); i++) {
            if (matches(inventory.getStackInSlot(i), stack)) {
                return true;
            }
        }

        return false;
    }

    private boolean matches(ItemStack existing, ItemStack stack) {
        if (existing.isEmpty()) {
            return false;
        }

        return isSameEntry(existing, stack)
                || (shouldMatchTags && ItemFilterUtils.haveEquivalentTag(existing, stack));
    }

    private boolean isSameEntry(ItemStack existing, ItemStack stack) {
        return shouldCompareComponents ? ItemStack.isSameItemSameComponents(existing, stack)
                : ItemStack.isSameItem(existing, stack);
    }

    /**
     * Replace the snapshot with the current contents of an inventory.
     */
    public ExistingItemFilter withSnapshotOf(IItemHandler inventory) {
        return withSnapshot(true, collectNewItems(List.of(), inventory));
    }

    /**
     * Add the current contents of an inventory to the snapshot, creating one if necessary.
     * @return the updated filter, or this filter if the inventory has nothing new.
     */
    public ExistingItemFilter withMerged(IItemHandler inventory) {
        var merged = collectNewItems(snapshot, inventory);
        if (merged.size() == snapshot.size()) {
            return this;
        }

        return withSnapshot(true, merged);
    }

    /**
     * Go back to filtering with the current contents of the target inventory.
     */
    public ExistingItemFilter withoutSnapshot() {
        return withSnapshot(false, List.of());
    }

    private ExistingItemFilter withSnapshot(boolean hasSnapshot, List<ItemStack> snapshot) {
        return new ExistingItemFilter(hasSnapshot, snapshot, shouldCompareComponents, isInverted, shouldMatchTags,
                isSticky);
    }

    public boolean isSnapshotFull() {
        return snapshot.size() >= MAX_SNAPSHOT_SIZE;
    }

    public ExistingItemFilter withInverted(boolean isInverted) {
        return new ExistingItemFilter(hasSnapshot, snapshot, shouldCompareComponents, isInverted, shouldMatchTags,
                isSticky);
    }

    public ExistingItemFilter withCompareComponents(boolean shouldCompareComponents) {
        return new ExistingItemFilter(hasSnapshot, snapshot, shouldCompareComponents, isInverted, shouldMatchTags,
                isSticky);
    }

    public ExistingItemFilter withMatchTags(boolean shouldMatchTags) {
        return new ExistingItemFilter(hasSnapshot, snapshot, shouldCompareComponents, isInverted, shouldMatchTags,
                isSticky);
    }

    public ExistingItemFilter withSticky(boolean isSticky) {
        return new ExistingItemFilter(hasSnapshot, snapshot, shouldCompareComponents, isInverted, shouldMatchTags,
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

        ExistingItemFilter other = (ExistingItemFilter) o;
        return hasSnapshot == other.hasSnapshot &&
            shouldCompareComponents == other.shouldCompareComponents &&
            isInverted == other.isInverted &&
            shouldMatchTags == other.shouldMatchTags &&
            isSticky == other.isSticky &&
            EqualityUtil.areListsEqual(snapshot, other.snapshot, ItemStack::matches);
    }

    @Override
    public int hashCode() {
        return Objects.hash(hasSnapshot, EqualityUtil.hashListContents(snapshot, ItemStack::hashItemAndComponents), shouldCompareComponents, isInverted, shouldMatchTags, isSticky);
    }
}
