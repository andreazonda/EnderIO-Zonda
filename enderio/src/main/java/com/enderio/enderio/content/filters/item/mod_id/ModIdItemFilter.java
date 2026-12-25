package com.enderio.enderio.content.filters.item.mod_id;

import com.enderio.core.common.serialization.OrderedListCodec;
import com.enderio.core.common.util.EqualityUtil;
import com.enderio.enderio.api.filter.ItemFilter;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.NonNullList;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.items.IItemHandler;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Objects;

public record ModIdItemFilter(NonNullList<ItemStack> examples, boolean isDenyList) implements ItemFilter {
    public static final int SLOT_COUNT = 3;

    public static final ModIdItemFilter EMPTY = new ModIdItemFilter(List.of(), false);

    public static final Codec<ModIdItemFilter> CODEC = RecordCodecBuilder.create(componentInstance -> componentInstance
            .group(OrderedListCodec.create(256, ItemStack.OPTIONAL_CODEC, ItemStack.EMPTY)
                    .fieldOf("examples")
                    .forGetter(ModIdItemFilter::examples),
                    Codec.BOOL.fieldOf("isDenyList").forGetter(ModIdItemFilter::isDenyList))
            .apply(componentInstance, ModIdItemFilter::new));

    public static final StreamCodec<RegistryFriendlyByteBuf, ModIdItemFilter> STREAM_CODEC = StreamCodec.composite(
            ItemStack.OPTIONAL_STREAM_CODEC.apply(ByteBufCodecs.list(256)), ModIdItemFilter::examples,
            ByteBufCodecs.BOOL, ModIdItemFilter::isDenyList, ModIdItemFilter::new);

    public ModIdItemFilter(List<ItemStack> examples, boolean isDenyList) {
        this(NonNullList.withSize(examples.size(), ItemStack.EMPTY), isDenyList);

        for (int i = 0; i < examples.size(); i++) {
            this.examples.set(i, examples.get(i));
        }
    }

    @Override
    public ItemStack test(@Nullable IItemHandler target, ItemStack stack) {
        var testKey = BuiltInRegistries.ITEM.getKey(stack.getItem());

        for (var example : examples) {
            if (example.isEmpty()) {
                continue;
            }

            var exampleKey = BuiltInRegistries.ITEM.getKey(example.getItem());
            if (testKey.getNamespace().equals(exampleKey.getNamespace())) {
                return isDenyList ? ItemStack.EMPTY : stack;
            }
        }

        return isDenyList ? stack : ItemStack.EMPTY;
    }

    /**
     * @return the display name of the mod that adds the given item.
     */
    public static String getModName(ItemStack example) {
        String modId = BuiltInRegistries.ITEM.getKey(example.getItem()).getNamespace();
        return ModList.get()
                .getModContainerById(modId)
                .map(mod -> mod.getModInfo().getDisplayName())
                .orElse(modId);
    }

    public ModIdItemFilter withExample(int slot, ItemStack example) {
        var examples = NonNullList.withSize(SLOT_COUNT, ItemStack.EMPTY);
        for (int i = 0; i < examples.size(); i++) {
            examples.set(i, i < this.examples.size() ? this.examples.get(i) : ItemStack.EMPTY);
        }

        examples.set(slot, example);
        return new ModIdItemFilter(examples, isDenyList);
    }

    public ModIdItemFilter withDenyList(boolean isDenyList) {
        return new ModIdItemFilter(examples, isDenyList);
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }

        if (o == null || getClass() != o.getClass()) {
            return false;
        }

        ModIdItemFilter other = (ModIdItemFilter) o;
        return isDenyList == other.isDenyList &&
            EqualityUtil.areListsEqual(examples, other.examples, ItemStack::matches);
    }

    @Override
    public int hashCode() {
        return Objects.hash(EqualityUtil.hashListContents(examples, ItemStack::hashItemAndComponents), isDenyList);
    }
}
