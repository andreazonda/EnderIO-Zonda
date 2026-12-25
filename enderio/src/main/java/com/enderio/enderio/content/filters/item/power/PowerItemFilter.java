package com.enderio.enderio.content.filters.item.power;

import com.enderio.enderio.api.filter.ItemFilter;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.ByIdMap;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.items.IItemHandler;
import org.jetbrains.annotations.Nullable;

import java.util.function.IntFunction;

/**
 * A filter that compares the energy stored in an item to a percentage of its capacity.
 * Items that can't store energy never pass.
 *
 * @param level the percentage to compare to, in steps of 25%.
 */
public record PowerItemFilter(Comparison comparison, int level, boolean isSticky) implements ItemFilter {

    public static final int MAX_LEVEL = 4;

    public static final PowerItemFilter DEFAULT = new PowerItemFilter(Comparison.EQUAL, MAX_LEVEL, false);

    public static final Codec<PowerItemFilter> CODEC = RecordCodecBuilder.create(instance -> instance
            .group(Comparison.CODEC.fieldOf("comparison").forGetter(PowerItemFilter::comparison),
                    Codec.intRange(0, MAX_LEVEL).fieldOf("level").forGetter(PowerItemFilter::level),
                    Codec.BOOL.optionalFieldOf("isSticky", false).forGetter(PowerItemFilter::isSticky))
            .apply(instance, PowerItemFilter::new));

    public static final StreamCodec<ByteBuf, PowerItemFilter> STREAM_CODEC = StreamCodec.composite(
            Comparison.STREAM_CODEC, PowerItemFilter::comparison, ByteBufCodecs.VAR_INT, PowerItemFilter::level,
            ByteBufCodecs.BOOL, PowerItemFilter::isSticky, PowerItemFilter::new);

    @Override
    public ItemStack test(@Nullable IItemHandler target, ItemStack stack) {
        var energyStorage = stack.getCapability(Capabilities.EnergyStorage.ITEM);
        if (energyStorage == null) {
            return ItemStack.EMPTY;
        }

        int reference = (int) ((long) energyStorage.getMaxEnergyStored() * level / MAX_LEVEL);
        return comparison.test(energyStorage.getEnergyStored(), reference) ? stack : ItemStack.EMPTY;
    }

    public int percentage() {
        return level * 100 / MAX_LEVEL;
    }

    public PowerItemFilter withNextComparison() {
        var values = Comparison.values();
        return new PowerItemFilter(values[(comparison.ordinal() + 1) % values.length], level, isSticky);
    }

    public PowerItemFilter withNextLevel() {
        return new PowerItemFilter(comparison, (level + 1) % (MAX_LEVEL + 1), isSticky);
    }

    public PowerItemFilter withSticky(boolean isSticky) {
        return new PowerItemFilter(comparison, level, isSticky);
    }

    public enum Comparison implements StringRepresentable {
        LESS("less", "<"), LESS_OR_EQUAL("less_or_equal", "\u2264"), EQUAL("equal", "="),
        MORE_OR_EQUAL("more_or_equal", "\u2265"), MORE("more", ">");

        public static final Codec<Comparison> CODEC = StringRepresentable.fromEnum(Comparison::values);
        private static final IntFunction<Comparison> BY_ID = ByIdMap.continuous(Comparison::ordinal, values(),
                ByIdMap.OutOfBoundsStrategy.ZERO);
        public static final StreamCodec<ByteBuf, Comparison> STREAM_CODEC = ByteBufCodecs.idMapper(BY_ID,
                Comparison::ordinal);

        private final String name;
        private final String symbol;

        Comparison(String name, String symbol) {
            this.name = name;
            this.symbol = symbol;
        }

        public boolean test(int stored, int reference) {
            return switch (this) {
            case LESS -> stored < reference;
            case LESS_OR_EQUAL -> stored <= reference;
            case EQUAL -> stored == reference;
            case MORE_OR_EQUAL -> stored >= reference;
            case MORE -> stored > reference;
            };
        }

        public String symbol() {
            return symbol;
        }

        @Override
        public String getSerializedName() {
            return name;
        }
    }
}
