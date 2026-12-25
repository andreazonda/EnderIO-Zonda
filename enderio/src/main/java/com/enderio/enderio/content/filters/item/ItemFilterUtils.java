package com.enderio.enderio.content.filters.item;

import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.component.DataComponents;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import java.util.List;
import java.util.Objects;
import java.util.Set;

public class ItemFilterUtils {
    // Ignore damage as it is controlled with the damage filter.
    private static final List<DataComponentType<?>> IGNORED_COMPONENT_TYPES = List.of(DataComponents.DAMAGE);

    // Vanilla tags which had an ore dictionary name for all variants of a block.
    private static final Set<TagKey<Item>> EQUIVALENT_VANILLA_TAGS = Set.of(ItemTags.PLANKS, ItemTags.LOGS,
            ItemTags.WOODEN_SLABS, ItemTags.WOODEN_STAIRS, ItemTags.WOODEN_FENCES, ItemTags.FENCE_GATES,
            ItemTags.WOODEN_DOORS, ItemTags.SAPLINGS, ItemTags.LEAVES, ItemTags.WOOL);

    // Groups of common tags which describe a property of an item, rather than what the item is.
    private static final Set<String> DESCRIPTIVE_COMMON_TAG_GROUPS = Set.of("armors", "dyed", "foods",
            "ore_bearing_ground", "ore_rates", "ores_in_ground", "player_workstations", "tools");

    /**
     * Test a stack against an entry of a filter.
     * @param shouldMatchTags whether to also accept stacks which are equivalent, see {@link #haveEquivalentTag(ItemStack, ItemStack)}.
     */
    public static boolean doItemsMatch(ItemStack referenceStack, ItemStack stack, boolean shouldCompareComponents,
            boolean shouldMatchTags) {
        if (ItemStack.isSameItem(referenceStack, stack)
                && (!shouldCompareComponents || doComponentsMatch(referenceStack, stack))) {
            return true;
        }

        return shouldMatchTags && haveEquivalentTag(referenceStack, stack);
    }

    /**
     * Test whether two stacks can stand in for each other, like items sharing an ore dictionary name in 1.12.2.
     *
     * <p>Only tags that identify one kind of item are considered. These are the common tags for a form of a material,
     * such as {@code c:ingots/iron} but not {@code c:ingots}, and the vanilla tags for the variants of wooden blocks.
     */
    public static boolean haveEquivalentTag(ItemStack referenceStack, ItemStack stack) {
        return referenceStack.getTags().anyMatch(tag -> isEquivalenceTag(tag) && stack.is(tag));
    }

    private static boolean isEquivalenceTag(TagKey<Item> tag) {
        var id = tag.location();
        if (!id.getNamespace().equals("c")) {
            return EQUIVALENT_VANILLA_TAGS.contains(tag);
        }

        int groupEnd = id.getPath().indexOf('/');
        return groupEnd > 0 && !DESCRIPTIVE_COMMON_TAG_GROUPS.contains(id.getPath().substring(0, groupEnd));
    }

    public static boolean doComponentsMatch(ItemStack referenceStack, ItemStack stack) {
        for (var component : referenceStack.getComponents()) {
            if (IGNORED_COMPONENT_TYPES.contains(component.type())) {
                continue;
            }

            if (!Objects.equals(stack.get(component.type()), component.value())) {
                return false;
            }
        }

        // Ensure no additional components are present
        for (var component : stack.getComponents()) {
            if (IGNORED_COMPONENT_TYPES.contains(component.type())) {
                continue;
            }

            if (!Objects.equals(referenceStack.get(component.type()), component.value())) {
                return false;
            }
        }

        return true;
    }
}
