package com.enderio.enderio.tests.filters;

import com.enderio.enderio.content.filters.item.enchantment.EnchantmentItemFilter;
import com.mojang.serialization.JsonOps;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.item.EnchantedBookItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentInstance;
import net.minecraft.world.item.enchantment.Enchantments;
import net.neoforged.testframework.junit.EphemeralTestServerProvider;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import java.util.List;

@ExtendWith(EphemeralTestServerProvider.class)
public class EnchantmentItemFilterTests {

    @Test
    public void testMatchesAnyLevelOnToolsAndBooks(MinecraftServer server) {
        var filter = new EnchantmentItemFilter(List.of(get(server, Enchantments.SHARPNESS)), false, false);

        assertAllowed(true, filter, sword(server, Enchantments.SHARPNESS, 1));
        assertAllowed(true, filter, sword(server, Enchantments.SHARPNESS, 5));
        assertAllowed(true, filter, book(server, Enchantments.SHARPNESS));
        assertAllowed(false, filter, sword(server, Enchantments.UNBREAKING, 1));
        assertAllowed(false, filter, new ItemStack(Items.IRON_SWORD));
    }

    @Test
    public void testDenyList(MinecraftServer server) {
        var filter = new EnchantmentItemFilter(List.of(get(server, Enchantments.SHARPNESS)), true, false);

        assertAllowed(false, filter, sword(server, Enchantments.SHARPNESS, 1));
        assertAllowed(true, filter, sword(server, Enchantments.UNBREAKING, 1));
        assertAllowed(true, filter, new ItemStack(Items.IRON_SWORD));
    }

    @Test
    public void testEmptyFilterMatchesEverythingEnchanted(MinecraftServer server) {
        assertAllowed(true, EnchantmentItemFilter.EMPTY, sword(server, Enchantments.UNBREAKING, 1));
        assertAllowed(false, EnchantmentItemFilter.EMPTY, new ItemStack(Items.IRON_SWORD));

        assertAllowed(false, EnchantmentItemFilter.EMPTY.withDenyList(true), sword(server, Enchantments.UNBREAKING, 1));
        assertAllowed(true, EnchantmentItemFilter.EMPTY.withDenyList(true), new ItemStack(Items.IRON_SWORD));
    }

    @Test
    public void testAddingAnItemAddsEachNewEnchantment(MinecraftServer server) {
        var stack = sword(server, Enchantments.SHARPNESS, 1);
        stack.enchant(get(server, Enchantments.UNBREAKING), 1);

        var filter = new EnchantmentItemFilter(List.of(get(server, Enchantments.SHARPNESS)), false, false)
            .withEnchantmentsOf(stack, 1, 5);
        Assertions.assertEquals(List.of(get(server, Enchantments.SHARPNESS), get(server, Enchantments.UNBREAKING)), filter.enchantments());
    }

    @Test
    public void testAddingToAnExistingEntryReplacesIt(MinecraftServer server) {
        var filter = new EnchantmentItemFilter(List.of(get(server, Enchantments.SHARPNESS)), false, false)
            .withEnchantmentsOf(book(server, Enchantments.UNBREAKING), 0, 5);
        Assertions.assertEquals(List.of(get(server, Enchantments.UNBREAKING)), filter.enchantments());
    }

    @Test
    public void testNeverExceedsTheSlotCount(MinecraftServer server) {
        var filter = new EnchantmentItemFilter(List.of(get(server, Enchantments.SHARPNESS)), false, false)
            .withEnchantmentsOf(book(server, Enchantments.UNBREAKING), 1, 1);
        Assertions.assertEquals(List.of(get(server, Enchantments.SHARPNESS)), filter.enchantments());
    }

    @Test
    public void testRemovingAnEntry(MinecraftServer server) {
        var filter = new EnchantmentItemFilter(List.of(get(server, Enchantments.SHARPNESS), get(server, Enchantments.UNBREAKING)), true, true);
        Assertions.assertEquals(new EnchantmentItemFilter(List.of(get(server, Enchantments.UNBREAKING)), true, true), filter.withoutEnchantment(0));
        Assertions.assertEquals(filter, filter.withoutEnchantment(2));
    }

    @Test
    public void testCodecRoundTrip(MinecraftServer server) {
        var ops = server.registryAccess().createSerializationContext(JsonOps.INSTANCE);
        var filter = new EnchantmentItemFilter(List.of(get(server, Enchantments.SHARPNESS)), true, true);

        var encoded = EnchantmentItemFilter.CODEC.encodeStart(ops, filter).getOrThrow();
        Assertions.assertEquals(filter, EnchantmentItemFilter.CODEC.parse(ops, encoded).getOrThrow());
    }

    private static void assertAllowed(boolean expected, EnchantmentItemFilter filter, ItemStack stack) {
        Assertions.assertEquals(expected, !filter.test(stack, null).isEmpty(), filter + " with " + stack.getComponentsPatch());
    }

    private static Holder<Enchantment> get(MinecraftServer server, ResourceKey<Enchantment> key) {
        return server.registryAccess().registryOrThrow(Registries.ENCHANTMENT).getHolderOrThrow(key);
    }

    private static ItemStack sword(MinecraftServer server, ResourceKey<Enchantment> enchantment, int level) {
        var stack = new ItemStack(Items.IRON_SWORD);
        stack.enchant(get(server, enchantment), level);
        return stack;
    }

    private static ItemStack book(MinecraftServer server, ResourceKey<Enchantment> enchantment) {
        return EnchantedBookItem.createForEnchantment(new EnchantmentInstance(get(server, enchantment), 1));
    }
}
