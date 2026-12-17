package com.lightning.northstar.world.gen.feature;

import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.LevelSimulatedReader;
import net.minecraft.world.level.chunk.status.ChunkPyramid;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import org.jetbrains.annotations.Nullable;

public final class FeatureWriteArea {
    private FeatureWriteArea() {}

    /** The FEATURES step is bounded around the chunk being decorated, not a randomly offset placement. */
    @Nullable
    public static BoundingBox of(LevelSimulatedReader level) {
        if (!(level instanceof WorldGenRegion region))
            return null;
        ChunkPos center = region.getCenter();
        int margin = 16 * ChunkPyramid.GENERATION_PYRAMID.getStepTo(ChunkStatus.FEATURES).blockStateWriteRadius();
        return new BoundingBox(center.getMinBlockX() - margin, region.getMinBuildHeight(), center.getMinBlockZ() - margin,
                center.getMaxBlockX() + margin, region.getMaxBuildHeight() - 1, center.getMaxBlockZ() + margin);
    }
}
