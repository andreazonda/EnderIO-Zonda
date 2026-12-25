package com.enderio.enderio.gametests.conduits;

import com.enderio.enderio.api.EnderIORegistries;
import com.enderio.enderio.api.conduits.Conduit;
import com.enderio.enderio.api.conduits.ConduitType;
import com.enderio.enderio.api.conduits.connection.ConnectionStatus;
import com.enderio.enderio.content.conduits.ConduitBlockItem;
import com.enderio.enderio.content.conduits.bundle.ConduitBundleBlockEntity;
import com.enderio.enderio.content.conduits.display.ConduitDisplay;
import com.enderio.enderio.init.EIOConduitTypes;
import com.enderio.enderio.init.EIOConduits;
import com.enderio.enderio.init.EIOItems;
import com.mojang.authlib.GameProfile;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.BooleanOp;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.testframework.DynamicTest;
import net.neoforged.testframework.annotation.ForEachTest;
import net.neoforged.testframework.annotation.TestHolder;
import net.neoforged.testframework.gametest.StructureTemplateBuilder;
import org.jetbrains.annotations.Nullable;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import java.util.function.Consumer;

@ForEachTest(groups = "conduit.display")
public class ConduitDisplayTests {

    @GameTest
    @TestHolder(description = "A wrench cycles through every type of conduit in both directions, with all conduits in between.")
    public static void wrenchCyclesThroughTypes(final DynamicTest test) {
        runTest(test, helper -> {
            var player = helper.getPlayer();
            var wrench = new ItemStack(EIOItems.YETA_WRENCH.get());
            player.setItemInHand(InteractionHand.MAIN_HAND, wrench);
            helper.assertTrue(ConduitDisplay.getDisplayedType(player) == null, "All conduits should be displayed at first");

            Set<ConduitType<?, ?>> seen = new HashSet<>();
            ConduitDisplay.cycle(player, wrench, true);
            var first = ConduitDisplay.getDisplayedType(player);
            for (var type = first; type != null && seen.add(type); type = ConduitDisplay.getDisplayedType(player)) {
                ConduitDisplay.cycle(player, wrench, true);
            }

            helper.assertTrue(ConduitDisplay.getDisplayedType(player) == null, "Did not return to displaying all conduits");
            helper.assertValueEqual(seen, Set.copyOf(EnderIORegistries.CONDUIT_TYPE.stream().toList()), "displayed types");

            ConduitDisplay.cycle(player, wrench, false);
            ConduitDisplay.cycle(player, wrench, true);
            helper.assertTrue(ConduitDisplay.getDisplayedType(player) == null, "Cycling backwards did not undo cycling forwards");

            player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        });
    }

    @GameTest
    @TestHolder(description = "A player can only target the displayed conduits, but still collides with all of them.")
    public static void hiddenConduitsAreNotTargeted(final DynamicTest test) {
        runTest(test, helper -> {
            var bundle = placeBundle(helper);
            var itemConduit = helper.getConduit(EIOConduits.ITEM);
            var pos = bundle.getBlockPos();

            var player = playerDisplaying(helper, EIOConduitTypes.ITEM.get(), null);
            assertSameShape(helper, bundle.getBlockState().getShape(helper.getLevel(), pos, CollisionContext.of(player)),
                bundle.getShape().getShapeFor(itemConduit), "outline");
            assertSameShape(helper, bundle.getBlockState().getCollisionShape(helper.getLevel(), pos, CollisionContext.of(player)),
                bundle.getShape().getTotalShape(), "collision");

            var fluidPlayer = playerDisplaying(helper, EIOConduitTypes.FLUID.get(), null);
            helper.assertTrue(bundle.getBlockState().getShape(helper.getLevel(), pos, CollisionContext.of(fluidPlayer)).isEmpty(),
                "Bundles without a displayed conduit should not be targeted");
        });
    }

    @GameTest
    @TestHolder(description = "Interacting with a part shared by all conduits selects the displayed conduit.")
    public static void sharedPartsSelectTheDisplayedConduit(final DynamicTest test) {
        runTest(test, helper -> {
            var bundle = placeBundle(helper);

            for (var conduit : bundle.getConduits()) {
                var hit = plateHit(bundle);
                var player = playerDisplaying(helper, conduit.value().type(), hit);

                var connection = bundle.getShape().getConnectionFromHit(bundle.getBlockPos(), hit, ConduitDisplay.visibleTo(player));
                helper.assertTrue(connection != null && connection.getSecond().equals(conduit), "Wrong connection selected");

                var picked = bundle.getBlockState().getCloneItemStack(hit, helper.getLevel(), bundle.getBlockPos(), player);
                helper.assertTrue(ItemStack.isSameItemSameComponents(picked, ConduitBlockItem.getStackFor(conduit, 1)), "Wrong conduit picked");
            }
        });
    }

    @GameTest
    @TestHolder(description = "Breaking or wrenching a part shared by all conduits only affects the displayed conduit.")
    public static void onlyTheDisplayedConduitIsRemoved(final DynamicTest test) {
        runTest(test, helper -> {
            for (var type : new ConduitType<?, ?>[] { EIOConduitTypes.ITEM.get(), EIOConduitTypes.REDSTONE.get() }) {
                for (boolean useWrench : new boolean[] { true, false }) {
                    var bundle = placeBundle(helper);
                    var player = playerDisplaying(helper, type, plateHit(bundle));
                    if (useWrench) {
                        player.setShiftKeyDown(true);
                        bundle.onWrenched(new UseOnContext(player, InteractionHand.MAIN_HAND, plateHit(bundle)));
                    } else {
                        bundle.getBlockState().onDestroyedByPlayer(helper.getLevel(), bundle.getBlockPos(), player, true,
                            bundle.getBlockState().getFluidState());
                    }

                    helper.assertValueEqual(bundle.getConduits().size(), 1, "remaining conduits");
                    helper.assertFalse(bundle.getConduits().getFirst().value().type() == type, "The hidden conduit was removed");
                }
            }
        });
    }

    private static void runTest(DynamicTest test, Consumer<ConduitGameTestHelper> action) {
        test.registerGameTestTemplate(() -> StructureTemplateBuilder.withSize(1, 1, 1));
        test.onGameTest(ConduitGameTestHelper.class,
            helper -> helper.startSequence().thenExecute(() -> action.accept(helper)).thenSucceed());
    }

    /**
     * Places an item and redstone conduit that share a connector on the east side.
     */
    private static ConduitBundleBlockEntity placeBundle(ConduitGameTestHelper helper) {
        helper.fillAir(0, 1, 0, 0, 1, 0);
        helper.placeConduit(helper.getConduit(EIOConduits.ITEM), 0, 1, 0);
        var bundle = helper.getConduitBundle(0, 1, 0, false);
        bundle.addConduit(helper.getConduit(EIOConduits.REDSTONE), null, helper.getPlayer());
        for (Holder<Conduit<?, ?>> conduit : bundle.getConduits()) {
            bundle.setConnectionStatus(conduit, Direction.EAST, ConnectionStatus.CONNECTED_BLOCK);
        }
        bundle.updateShape();
        return bundle;
    }

    private static BlockHitResult plateHit(ConduitBundleBlockEntity bundle) {
        BlockPos pos = bundle.getBlockPos();
        return new BlockHitResult(Vec3.atLowerCornerOf(pos).add(15.5 / 16, 3.0 / 16, 3.0 / 16), Direction.WEST, pos, false);
    }

    private static Player playerDisplaying(ConduitGameTestHelper helper, ConduitType<?, ?> type, @Nullable HitResult hit) {
        var player = new FakePlayer(helper.getLevel(), new GameProfile(UUID.randomUUID(), "[EnderIO] display test")) {
            @Override
            public HitResult pick(double distance, float partialTick, boolean includeFluids) {
                return hit == null ? super.pick(distance, partialTick, includeFluids) : hit;
            }
        };

        var wrench = new ItemStack(EIOItems.YETA_WRENCH.get());
        ConduitDisplay.setDisplayedType(wrench, type);
        player.setItemInHand(InteractionHand.MAIN_HAND, wrench);
        return player;
    }

    private static void assertSameShape(ConduitGameTestHelper helper, VoxelShape actual, VoxelShape expected, String name) {
        helper.assertFalse(Shapes.joinIsNotEmpty(actual, expected, BooleanOp.NOT_SAME), "Unexpected " + name + " shape");
    }
}
