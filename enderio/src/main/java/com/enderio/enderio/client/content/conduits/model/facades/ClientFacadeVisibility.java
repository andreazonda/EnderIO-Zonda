package com.enderio.enderio.client.content.conduits.model.facades;

import com.enderio.core.annotations.UseOnly;
import com.enderio.enderio.api.conduits.ConduitType;
import com.enderio.enderio.content.conduits.bundle.ConduitBundleBlockEntity;
import com.enderio.enderio.content.conduits.display.ConduitDisplay;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Minecraft;
import net.minecraft.core.SectionPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ChunkPos;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.LogicalSide;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import org.jetbrains.annotations.Nullable;

@EventBusSubscriber(value = Dist.CLIENT)
public class ClientFacadeVisibility {

    private static boolean FACADES_VISIBLE = true;

    // Read by the threads that build chunks.
    @Nullable
    private static volatile ConduitType<?, ?> displayedConduitType = null;

    @UseOnly(LogicalSide.CLIENT)
    public static boolean areFacadesVisible() {
        return FACADES_VISIBLE;
    }

    /**
     * @return the only type of conduit that should be rendered, or null to render all conduits.
     */
    @UseOnly(LogicalSide.CLIENT)
    @Nullable
    public static ConduitType<?, ?> getDisplayedConduitType() {
        return displayedConduitType;
    }

    @SubscribeEvent
    public static void onTick(PlayerTickEvent.Pre event) {
        // Update every tick on the client.

        if (Minecraft.getInstance() == null || Minecraft.getInstance().level == null) {
            return;
        }

        if (event.getEntity() != Minecraft.getInstance().player) {
            return;
        }

        setFacadesVisible(FacadeUtil.areFacadesVisible(event.getEntity()));
        setDisplayedConduitType(event.getEntity(), ConduitDisplay.getDisplayedType(event.getEntity()));
    }

    private static void setDisplayedConduitType(Player player, @Nullable ConduitType<?, ?> type) {
        if (type == displayedConduitType) {
            return;
        }

        displayedConduitType = type;

        // Rebuild every section with conduits in it.
        var minecraft = Minecraft.getInstance();
        int distance = minecraft.options.getEffectiveRenderDistance() + 1;
        ChunkPos.rangeClosed(player.chunkPosition(), distance).forEach(chunkPos -> {
            var chunk = player.level().getChunkSource().getChunkNow(chunkPos.x, chunkPos.z);
            if (chunk == null) {
                return;
            }

            chunk.getBlockEntities().values().stream()
                .filter(blockEntity -> blockEntity instanceof ConduitBundleBlockEntity)
                .map(blockEntity -> SectionPos.of(blockEntity.getBlockPos()))
                .distinct()
                .forEach(section -> minecraft.levelRenderer.setSectionDirty(section.x(), section.y(), section.z()));
        });
    }

    private static void setFacadesVisible(boolean visible) {
        if (visible != FACADES_VISIBLE) {
            RenderSystem.recordRenderCall(() -> {
                var level = Minecraft.getInstance().level;
                if (level != null) {
                    var chunkFacadesForDim = ConduitBundleBlockEntity.CHUNK_FACADES.get(level.dimension());
                    if (chunkFacadesForDim != null) {
                        chunkFacadesForDim.keySet().forEach((section) -> {
                            Minecraft.getInstance().levelRenderer.setSectionDirty(
                                SectionPos.x(section), 
                                SectionPos.y(section),
                                SectionPos.z(section));
                        });
                    }
                }
            });
        }

        FACADES_VISIBLE = visible;
    }
}
