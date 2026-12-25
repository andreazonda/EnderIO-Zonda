package com.enderio.enderio.content.filters.item.enchantment;

import com.enderio.enderio.api.filter.ItemFilter;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.Holder;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.neoforged.neoforge.items.IItemHandler;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * A filter that matches items with any of a list of enchantments, regardless of their levels.
 * An empty list matches every enchanted item.
 */
public record EnchantmentItemFilter(List<Holder<Enchantment>> enchantments, boolean isDenyList, boolean isSticky)
        implements ItemFilter {

    private static final int MAX_ENCHANTMENTS = 256;

    public static final EnchantmentItemFilter EMPTY = new EnchantmentItemFilter(List.of(), false, false);

    public static final Codec<EnchantmentItemFilter> CODEC = RecordCodecBuilder.create(instance -> instance
            .group(Enchantment.CODEC.sizeLimitedListOf(MAX_ENCHANTMENTS)
                    .fieldOf("enchantments")
                    .forGetter(EnchantmentItemFilter::enchantments),
                    Codec.BOOL.optionalFieldOf("isDenyList", false).forGetter(EnchantmentItemFilter::isDenyList),
                    Codec.BOOL.optionalFieldOf("isSticky", false).forGetter(EnchantmentItemFilter::isSticky))
            .apply(instance, EnchantmentItemFilter::new));

    public static final StreamCodec<RegistryFriendlyByteBuf, EnchantmentItemFilter> STREAM_CODEC = StreamCodec.composite(
            Enchantment.STREAM_CODEC.apply(ByteBufCodecs.list(MAX_ENCHANTMENTS)), EnchantmentItemFilter::enchantments,
            ByteBufCodecs.BOOL, EnchantmentItemFilter::isDenyList, ByteBufCodecs.BOOL, EnchantmentItemFilter::isSticky,
            EnchantmentItemFilter::new);

    public EnchantmentItemFilter {
        enchantments = List.copyOf(enchantments);
    }

    @Override
    public ItemStack test(@Nullable IItemHandler target, ItemStack stack) {
        var stackEnchantments = EnchantmentHelper.getEnchantmentsForCrafting(stack);
        boolean isMatch = !stackEnchantments.isEmpty() && (enchantments.isEmpty()
                || enchantments.stream().anyMatch(enchantment -> stackEnchantments.getLevel(enchantment) > 0));

        return isMatch != isDenyList ? stack : ItemStack.EMPTY;
    }

    /**
     * Add the enchantments of an item to the filter.
     * @param slot the entry to replace with the first new enchantment, the others are added to the end.
     * @param maxEnchantments the most entries the filter may have, further enchantments are ignored.
     */
    public EnchantmentItemFilter withEnchantmentsOf(ItemStack stack, int slot, int maxEnchantments) {
        var updated = new ArrayList<>(enchantments);
        for (var enchantment : EnchantmentHelper.getEnchantmentsForCrafting(stack).keySet()) {
            if (updated.contains(enchantment)) {
                continue;
            }

            if (slot < enchantments.size() && updated.get(slot).equals(enchantments.get(slot))) {
                updated.set(slot, enchantment);
            } else if (updated.size() < maxEnchantments) {
                updated.add(enchantment);
            }
        }

        return new EnchantmentItemFilter(updated, isDenyList, isSticky);
    }

    public EnchantmentItemFilter withoutEnchantment(int slot) {
        if (slot >= enchantments.size()) {
            return this;
        }

        var updated = new ArrayList<>(enchantments);
        updated.remove(slot);
        return new EnchantmentItemFilter(updated, isDenyList, isSticky);
    }

    public EnchantmentItemFilter withDenyList(boolean isDenyList) {
        return new EnchantmentItemFilter(enchantments, isDenyList, isSticky);
    }

    public EnchantmentItemFilter withSticky(boolean isSticky) {
        return new EnchantmentItemFilter(enchantments, isDenyList, isSticky);
    }
}
