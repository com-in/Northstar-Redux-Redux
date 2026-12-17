package com.lightning.northstar.world.gen.feature;

import com.mojang.serialization.Codec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Vec3i;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import org.jetbrains.annotations.Nullable;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplateManager;

public class WormNestFeature extends Feature<StructureFeatureConfig> {

    public WormNestFeature(Codec<StructureFeatureConfig> pCodec) {
        super(pCodec);
    }

    @Override
    public boolean place(FeaturePlaceContext<StructureFeatureConfig> pContext) {
        RandomSource randomsource = pContext.random();
        WorldGenLevel worldgenlevel = pContext.level();
        BlockPos blockpos = pContext.origin();
        Rotation rotation = Rotation.getRandom(randomsource);
        StructureFeatureConfig config = pContext.config();

        BoundingBox writeArea = FeatureWriteArea.of(worldgenlevel);
        int i = randomsource.nextInt(config.structures.size());
        int nestcount = randomsource.nextIntBetweenInclusive(2, 7);
        for (int e = 0; e < nestcount; e++) {
            i = randomsource.nextInt(config.structures.size());
            BlockPos newblockpos = scan(Direction.UP, blockpos.offset(randomsource.nextIntBetweenInclusive(-20, 20), 0, randomsource.nextIntBetweenInclusive(-20, 20)), worldgenlevel, 60);
            StructureTemplateManager structuretemplatemanager = worldgenlevel.getLevel().getServer().getStructureManager();
            StructureTemplate structuretemplate = structuretemplatemanager.getOrCreate(config.structures.get(i));

            StructurePlaceSettings structureplacesettings = (new StructurePlaceSettings()).setRotation(rotation).setRandom(randomsource);
            Vec3i vec3i = structuretemplate.getSize(rotation);
            BlockPos blockpos1 = newblockpos.offset(-vec3i.getX() / 2, 0, -vec3i.getZ() / 2);
            BlockPos blockpos2 = structuretemplate.getZeroPositionWithTransform(blockpos1.atY(blockpos1.getY() - config.verticalOffset), Mirror.NONE, rotation);

            BlockPos placement = blockpos2.offset(0, (-structuretemplate.getSize().getY() / 3) + 1, 0);
            if (!fits(writeArea, structuretemplate.getBoundingBox(structureplacesettings, placement)))
                continue;
            if (pContext.level().getHeightmapPos(Heightmap.Types.MOTION_BLOCKING, blockpos2).getY() > blockpos1.getY() + 5) {
                structuretemplate.placeInWorld(worldgenlevel, placement, placement, structureplacesettings, randomsource, 4);
            }
        }

        StructureTemplateManager structuretemplatemanager = worldgenlevel.getLevel().getServer().getStructureManager();
        StructureTemplate structuretemplate = structuretemplatemanager.getOrCreate(config.structures.get(i));

        StructurePlaceSettings structureplacesettings = (new StructurePlaceSettings()).setRotation(rotation).setRandom(randomsource);
        Vec3i vec3i = structuretemplate.getSize(rotation);
        BlockPos blockpos1 = blockpos.offset(-vec3i.getX() / 2, 0, -vec3i.getZ() / 2);
        BlockPos blockpos2 = structuretemplate.getZeroPositionWithTransform(blockpos1.atY(blockpos1.getY() - config.verticalOffset), Mirror.NONE, rotation);

        if (fits(writeArea, structuretemplate.getBoundingBox(structureplacesettings, blockpos2)) && pContext.level().getHeightmapPos(Heightmap.Types.MOTION_BLOCKING, blockpos2).getY() > blockpos1.getY() + 5) {
            structuretemplate.placeInWorld(worldgenlevel, blockpos2, blockpos2, structureplacesettings, randomsource, 4);
        }
        return true;

    }

    private static boolean fits(@Nullable BoundingBox area, BoundingBox piece) {
        return area == null || (area.isInside(piece.minX(), piece.minY(), piece.minZ())
                && area.isInside(piece.maxX(), piece.maxY(), piece.maxZ()));
    }

    protected BlockPos scan(Direction dir, BlockPos pos, WorldGenLevel level, int scanDist) {
        BlockPos.MutableBlockPos mutable = pos.mutable();
        if (level.getBlockState(pos).canBeReplaced() && !level.getBlockState(pos.below()).canBeReplaced()) {
            return pos;
        }
        for (int i = 0; i < scanDist; i++) {
            mutable.move(Direction.UP);
            if (level.getBlockState(mutable).canBeReplaced() && !level.getBlockState(mutable.below()).canBeReplaced()) {
                return new BlockPos(mutable.getX(), mutable.getY(), mutable.getZ());
            }
        }
        mutable = pos.mutable();
        for (int i = 0; i < scanDist; i++) {
            mutable.move(Direction.DOWN);
            if (!level.getBlockState(mutable).canBeReplaced() && level.getBlockState(mutable.above()).canBeReplaced()) {
                return new BlockPos(mutable.getX(), mutable.getY(), mutable.getZ());
            }
        }

        return pos;
    }

}
