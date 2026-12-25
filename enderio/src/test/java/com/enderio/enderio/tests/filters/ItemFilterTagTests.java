package com.enderio.enderio.tests.filters;

import com.enderio.enderio.api.filter.ItemFilterContext;
import com.enderio.enderio.api.filter.ItemFilterDirection;
import com.enderio.enderio.content.filters.item.ItemFilterUtils;
import com.enderio.enderio.content.filters.item.existing.ExistingItemFilter;
import com.enderio.enderio.content.filters.item.general.DamageFilterMode;
import com.enderio.enderio.content.filters.item.general.EnderItemFilter;
import com.enderio.enderio.content.filters.item.limited.LimitedItemFilter;
import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import net.minecraft.core.NonNullList;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.items.ItemStackHandler;
import net.neoforged.testframework.junit.EphemeralTestServerProvider;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import java.util.List;

@ExtendWith(EphemeralTestServerProvider.class)
public class ItemFilterTagTests {

    @Test
    public void testSameMaterialAndFormIsEquivalent(MinecraftServer server) {
        // c:ores/iron
        assertEquivalent(true, Items.IRON_ORE, Items.DEEPSLATE_IRON_ORE);
    }

    @Test
    public void testDifferentMaterialsAreNotEquivalent(MinecraftServer server) {
        // Both are c:ingots, which says nothing about the material.
        assertEquivalent(false, Items.IRON_INGOT, Items.GOLD_INGOT);
        assertEquivalent(false, Items.IRON_ORE, Items.GOLD_ORE);
    }

    @Test
    public void testDescriptiveTagsAreNotEquivalent(MinecraftServer server) {
        // c:dyed/red
        assertEquivalent(false, Items.RED_WOOL, Items.RED_BED);
        // c:ores_in_ground/stone and c:ore_rates/singular
        assertEquivalent(false, Items.COAL_ORE, Items.DIAMOND_ORE);
        // c:tools/melee_weapon
        assertEquivalent(false, Items.IRON_SWORD, Items.DIAMOND_AXE);
    }

    @Test
    public void testWoodVariantsAreEquivalent(MinecraftServer server) {
        assertEquivalent(true, Items.OAK_PLANKS, Items.BIRCH_PLANKS);
        assertEquivalent(true, Items.OAK_LOG, Items.BIRCH_LOG);
        assertEquivalent(false, Items.OAK_LOG, Items.OAK_PLANKS);
    }

    @Test
    public void testGeneralFilterOnlyMatchesTagsWhenEnabled(MinecraftServer server) {
        var filter = new EnderItemFilter(List.of(new ItemStack(Items.IRON_ORE)), false, false, DamageFilterMode.IGNORE);

        Assertions.assertTrue(filter.test(null, new ItemStack(Items.DEEPSLATE_IRON_ORE)).isEmpty());
        Assertions.assertFalse(filter.withMatchTags(true).test(null, new ItemStack(Items.DEEPSLATE_IRON_ORE)).isEmpty());
        Assertions.assertTrue(filter.withMatchTags(true).test(null, new ItemStack(Items.GOLD_ORE)).isEmpty());
        Assertions.assertTrue(filter.withMatchTags(true).withDenyList(true).test(null, new ItemStack(Items.DEEPSLATE_IRON_ORE)).isEmpty());
    }

    @Test
    public void testLimitedFilterCountsEquivalentItems(MinecraftServer server) {
        var filter = new LimitedItemFilter(List.of(new ItemStack(Items.IRON_ORE, 10)), false, DamageFilterMode.IGNORE).withMatchTags(true);
        var target = new ItemStackHandler(NonNullList.of(ItemStack.EMPTY, new ItemStack(Items.IRON_ORE, 4), new ItemStack(Items.DEEPSLATE_IRON_ORE, 3)));

        var allowed = filter.test(new ItemStack(Items.DEEPSLATE_IRON_ORE, 64), new ItemFilterContext(target, ItemFilterDirection.INSERT));
        Assertions.assertEquals(3, allowed.getCount());
    }

    @Test
    public void testExistingFilterMatchesTagsButStillStoresEachItem(MinecraftServer server) {
        var inventory = new ItemStackHandler(NonNullList.of(ItemStack.EMPTY, new ItemStack(Items.IRON_ORE), new ItemStack(Items.DEEPSLATE_IRON_ORE)));
        var filter = ExistingItemFilter.EMPTY.withMatchTags(true);

        Assertions.assertFalse(filter.test(new ItemStackHandler(NonNullList.of(ItemStack.EMPTY, new ItemStack(Items.IRON_ORE))),
            new ItemStack(Items.DEEPSLATE_IRON_ORE)).isEmpty());
        Assertions.assertEquals(2, filter.withSnapshotOf(inventory).snapshot().size());
    }

    @Test
    public void testFiltersSavedByOlderVersionsStillLoad(MinecraftServer server) {
        var ops = server.registryAccess().createSerializationContext(JsonOps.INSTANCE);

        var general = EnderItemFilter.CODEC.parse(ops, JsonParser.parseString("{\"items\": [], \"isInvert\": true}")).getOrThrow();
        Assertions.assertTrue(general.isDenyList());
        Assertions.assertFalse(general.isSticky());
        Assertions.assertFalse(general.shouldMatchTags());
    }

    private static void assertEquivalent(boolean expected, Item first, Item second) {
        Assertions.assertEquals(expected, ItemFilterUtils.haveEquivalentTag(new ItemStack(first), new ItemStack(second)),
            first + " and " + second);
        Assertions.assertEquals(expected, ItemFilterUtils.haveEquivalentTag(new ItemStack(second), new ItemStack(first)),
            second + " and " + first);
    }
}
