package com.enderio.enderio.gametests.conduits;

import com.enderio.enderio.api.conduits.Conduit;
import com.enderio.enderio.api.io.RedstoneControl;
import com.enderio.enderio.content.conduits.ConduitLang;
import com.enderio.enderio.content.conduits.probe.ConduitProbeInformation;
import com.enderio.enderio.content.conduits.type.energy.EnergyConduitConnectionConfig;
import com.enderio.enderio.content.conduits.type.item.ItemConduit;
import com.enderio.enderio.content.conduits.type.redstone.RedstoneConduitConnectionConfig;
import com.enderio.enderio.content.machines.capacitor_bank.CapacitorTier;
import com.enderio.enderio.init.EIOBlocks;
import com.enderio.enderio.init.EIOConduits;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.testframework.DynamicTest;
import net.neoforged.testframework.annotation.ForEachTest;
import net.neoforged.testframework.annotation.TestHolder;

import java.util.Arrays;
import java.util.List;

/**
 * Uses the same layout as {@link ConduitParityTests}.
 */
@ForEachTest(groups = "conduit.probe")
public class ConduitProbeTests {

    @GameTest
    @TestHolder(description = "Probing an item connection lists its targets in order, or its sources.")
    public static void itemTargetsAreListed(final DynamicTest test) {
        ConduitParityTests.registerLayout(test, () -> Blocks.CHEST);

        test.onGameTest(ConduitGameTestHelper.class, helper -> helper.startSequence().thenExecute(() -> {
            var conduit = helper.getConduit(EIOConduits.ITEM);
            ConduitParityTests.connect(helper, conduit, ConduitParityTests.ITEM_EXTRACT, ConduitParityTests.ITEM_INSERT,
                ConduitParityTests.ITEM_INSERT.withPriority(5));

            var source = probe(helper, conduit, 0, Direction.EAST, ItemStack.EMPTY);
            assertHasLine(helper, source, ConduitLang.PROBE_CONNECTED_TO);
            assertHasLine(helper, source, ConduitLang.PROBE_INSERTS_INTO);
            assertHasLine(helper, source, ConduitLang.PROBE_NO_SOURCES);
            helper.assertValueEqual(targetPositions(source), List.of(position(helper, 0, 2), position(helper, 2, 2)), "targets");

            var target = probe(helper, conduit, 2, Direction.WEST, ItemStack.EMPTY);
            assertHasLine(helper, target, ConduitLang.PROBE_RECEIVES_FROM);
            helper.assertValueEqual(targetPositions(target), List.of(position(helper, 2, 0)), "sources");
        }).thenSucceed());
    }

    @GameTest
    @TestHolder(description = "Probing with a sample item only lists the targets that would accept it.")
    public static void itemTargetsAreFilteredBySample(final DynamicTest test) {
        ConduitParityTests.registerLayout(test, () -> Blocks.CHEST);

        test.onGameTest(ConduitGameTestHelper.class, helper -> helper.startSequence().thenExecute(() -> {
            var conduit = helper.getConduit(EIOConduits.ITEM);
            ConduitParityTests.connect(helper, conduit, ConduitParityTests.ITEM_EXTRACT, ConduitParityTests.ITEM_INSERT,
                ConduitParityTests.ITEM_INSERT);
            ConduitParityTests.setSlot(helper, conduit, 2, Direction.WEST, ItemConduit.INSERT_FILTER_SLOT,
                ConduitParityTests.stickyFilter(Items.COBBLESTONE));

            // Claimed by the sticky filter, although the other target is closer.
            var cobblestone = probe(helper, conduit, 0, Direction.EAST, new ItemStack(Items.COBBLESTONE));
            helper.assertValueEqual(targetPositions(cobblestone), List.of(position(helper, 0, 2)), "cobblestone targets");

            var dirt = probe(helper, conduit, 0, Direction.EAST, new ItemStack(Items.DIRT));
            helper.assertValueEqual(targetPositions(dirt), List.of(position(helper, 2, 2)), "dirt targets");

            ConduitParityTests.setSlot(helper, conduit, 0, Direction.EAST, ItemConduit.EXTRACT_FILTER_SLOT,
                ConduitParityTests.stickyFilter(Items.COBBLESTONE));
            var blocked = probe(helper, conduit, 0, Direction.EAST, new ItemStack(Items.DIRT));
            assertHasLine(helper, blocked, ConduitLang.PROBE_NO_TARGETS);
        }).thenSucceed());
    }

    @GameTest
    @TestHolder(description = "Probing a connection that waits for a redstone signal explains why nothing is extracted.")
    public static void redstoneControlIsExplained(final DynamicTest test) {
        ConduitParityTests.registerLayout(test, () -> Blocks.CHEST);

        test.onGameTest(ConduitGameTestHelper.class, helper -> helper.startSequence().thenExecute(() -> {
            var conduit = helper.getConduit(EIOConduits.ITEM);
            ConduitParityTests.connect(helper, conduit,
                ConduitParityTests.ITEM_EXTRACT.withExtractRedstoneControl(RedstoneControl.ACTIVE_WITH_SIGNAL),
                ConduitParityTests.ITEM_INSERT, ConduitParityTests.ITEM_INSERT);

            var source = probe(helper, conduit, 0, Direction.EAST, ItemStack.EMPTY);
            assertHasLine(helper, source, ConduitLang.PROBE_EXTRACTION_PAUSED);
            helper.assertFalse(source.stream().anyMatch(line -> hasKey(line, ConduitLang.PROBE_NO_TARGETS)), "Misleading line about targets");
        }).thenSucceed());
    }

    @GameTest
    @TestHolder(description = "Probing a fluid connection lists the targets for the fluid in the sample.")
    public static void fluidTargetsAreListed(final DynamicTest test) {
        ConduitParityTests.registerLayout(test, EIOBlocks.FLUID_TANK);

        test.onGameTest(ConduitGameTestHelper.class, helper -> helper.startSequence().thenExecute(() -> {
            var conduit = helper.getConduit(EIOConduits.FLUID);
            ConduitParityTests.connect(helper, conduit, ConduitParityTests.FLUID_EXTRACT, ConduitParityTests.FLUID_INSERT,
                ConduitParityTests.FLUID_INSERT);
            helper.fillContainer(2, 1, 2, Fluids.LAVA, 1000);

            var all = probe(helper, conduit, 0, Direction.EAST, ItemStack.EMPTY);
            helper.assertValueEqual(targetPositions(all), List.of(position(helper, 2, 2), position(helper, 0, 2)), "all targets");

            var water = probe(helper, conduit, 0, Direction.EAST, new ItemStack(Items.WATER_BUCKET));
            helper.assertValueEqual(targetPositions(water), List.of(position(helper, 0, 2)), "water targets");
        }).thenSucceed());
    }

    @GameTest
    @TestHolder(description = "Probing an energy conduit shows the energy stored in everything connected to it.")
    public static void energyStorageIsShown(final DynamicTest test) {
        ConduitParityTests.registerLayout(test, EIOBlocks.CAPACITOR_BANKS.get(CapacitorTier.BASIC));

        test.onGameTest(ConduitGameTestHelper.class, helper -> helper.startSequence().thenExecute(() -> {
            var conduit = helper.getConduit(EIOConduits.ENERGY);
            var config = EnergyConduitConnectionConfig.DEFAULT;
            ConduitParityTests.connect(helper, conduit, config, config, config);

            long stored = 0;
            long capacity = 0;
            for (var pos : new int[][] { { 2, 0 }, { 0, 2 }, { 2, 2 } }) {
                var storage = helper.getLevel()
                    .getCapability(Capabilities.EnergyStorage.BLOCK, helper.absolutePos(new BlockPos(pos[0], 1, pos[1])), Direction.UP);
                storage.receiveEnergy(100, false);
                stored += storage.getEnergyStored();
                capacity += storage.getMaxEnergyStored();
            }

            helper.assertTrue(stored > 0, "The capacitor banks did not accept energy");
            var line = assertHasLine(helper, probe(helper, conduit, 1, null, ItemStack.EMPTY), ConduitLang.PROBE_ENERGY_STORED);
            helper.assertValueEqual(Arrays.asList(line.getArgs()), List.of(String.format("%,d", stored), String.format("%,d", capacity)), "energy");
        }).thenSucceed());
    }

    @GameTest
    @TestHolder(description = "Probing a redstone conduit shows the active channels and what the connection does.")
    public static void redstoneSignalsAreShown(final DynamicTest test) {
        ConduitParityTests.registerLayout(test, () -> Blocks.REDSTONE_BLOCK);

        test.onGameTest(ConduitGameTestHelper.class, helper -> {
            var conduit = helper.getConduit(EIOConduits.REDSTONE);
            helper.startSequence().thenExecute(() -> {
                var input = new RedstoneConduitConnectionConfig(false, DyeColor.GREEN, true, DyeColor.RED, false);
                var output = new RedstoneConduitConnectionConfig(true, DyeColor.RED, false, DyeColor.BLUE, true);
                ConduitParityTests.connect(helper, conduit, input, output, output);
            }).thenExecuteAfter(10, () -> {
                var source = probe(helper, conduit, 0, Direction.EAST, ItemStack.EMPTY);
                helper.assertValueEqual(assertHasLine(helper, source, ConduitLang.PROBE_REDSTONE_READS).getArgs()[0], 15, "read signal");

                var target = probe(helper, conduit, 2, Direction.WEST, ItemStack.EMPTY);
                helper.assertValueEqual(assertHasLine(helper, target, ConduitLang.PROBE_REDSTONE_STRONG).getArgs()[0], 15, "strong signal");
                helper.assertValueEqual(assertHasLine(helper, target, ConduitLang.PROBE_REDSTONE_CHANNEL).getArgs()[1], 15, "channel signal");
            }).thenSucceed();
        });
    }

    private static List<Component> probe(ConduitGameTestHelper helper, Holder<Conduit<?, ?>> conduit, int z, Direction side, ItemStack sample) {
        return ConduitProbeInformation.collect(helper.getLevel(), helper.getConduitBundle(1, 1, z, false), conduit, side, sample);
    }

    private static String position(ConduitGameTestHelper helper, int x, int z) {
        return helper.absolutePos(new BlockPos(x, 1, z)).toShortString();
    }

    private static List<String> targetPositions(List<Component> lines) {
        return lines.stream()
            .filter(line -> hasKey(line, ConduitLang.PROBE_TARGET))
            .map(line -> (String) ((TranslatableContents) line.getContents()).getArgs()[1])
            .toList();
    }

    private static TranslatableContents assertHasLine(ConduitGameTestHelper helper, List<Component> lines, MutableComponent expected) {
        var line = lines.stream().filter(l -> hasKey(l, expected)).findFirst();
        helper.assertTrue(line.isPresent(), "Missing line " + expected + " in " + lines);
        return (TranslatableContents) line.get().getContents();
    }

    private static boolean hasKey(Component line, MutableComponent expected) {
        return line.getContents() instanceof TranslatableContents contents
            && contents.getKey().equals(((TranslatableContents) expected.getContents()).getKey());
    }
}
