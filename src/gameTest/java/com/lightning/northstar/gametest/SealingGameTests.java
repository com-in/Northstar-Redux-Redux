package com.lightning.northstar.gametest;

import com.lightning.northstar.content.NorthstarTags.NorthstarEntityTags;
import com.lightning.northstar.world.sealer.ProgressiveBlockSealer;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import com.lightning.northstar.world.sealer.SealingMode;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("northstar")
@PrefixGameTestTemplate(false)
public class SealingGameTests {
    @GameTest(template = "sealing_chamber")
    public static void progressiveSeal(GameTestHelper helper) {
        var level = helper.getLevel();
        BlockPos min = helper.absolutePos(new BlockPos(1, 1, 1));
        BlockPos origin = min.offset(2, 0, 2);
        var sealer = new ProgressiveBlockSealer(SealingMode.OXYGEN);
        // A 5x5x5 shell with exactly 27 reachable cells. Use a one-cell tick budget.
        for (var pos : BlockPos.betweenClosed(min, min.offset(4, 4, 4))) {
            int x = pos.getX() - min.getX(), y = pos.getY() - min.getY(), z = pos.getZ() - min.getZ();
            level.setBlock(pos, (x == 0 || y == 0 || z == 0 || x == 4 || y == 4 || z == 4
                    ? Blocks.STONE : Blocks.AIR).defaultBlockState(), 2);
        }
        scan(helper, sealer, origin, 27);
        helper.assertTrue(!sealer.hasLeak() && sealer.getSealedBlockCount() == 27, "Exact-capacity chamber must seal");
        scan(helper, sealer, origin, 26);
        helper.assertTrue(sealer.hasLeak() && !sealer.reachedExterior(), "Exceeded capacity is not proof of a breach");
        sealer.setExteriorBounds(new AABB(min.getX(), min.getY(), min.getZ(), min.getX()+5, min.getY()+5, min.getZ()+5));
        // The GameTest server uses a flat world: explicitly clear the exterior side too.
        level.setBlock(min.offset(2, 2, -1), Blocks.AIR.defaultBlockState(), 2);
        level.setBlock(min.offset(2, 2, 0), Blocks.AIR.defaultBlockState(), 2);
        scan(helper, sealer, origin, 500);
        helper.assertTrue(sealer.hasLeak() && sealer.reachedExterior() && sealer.getSealedBlockCount() == 0, "Gap must clear seal; leak=" + sealer.hasLeak() + ", exterior=" + sealer.reachedExterior() + ", cells=" + sealer.getSealedBlockCount());
        level.setBlock(origin.above(), Blocks.STONE.defaultBlockState(), 2);
        scan(helper, sealer, origin, 500);
        helper.assertTrue(sealer.isOutletBlocked() && !sealer.hasLeak() && sealer.getSealedBlockCount() == 0, "Blocked outlet must not carry stale leak or seal");
        level.setBlock(origin.above(), Blocks.AIR.defaultBlockState(), 2);
        level.setBlock(min.offset(2, 2, 0), Blocks.STONE.defaultBlockState(), 2);
        scan(helper, sealer, origin, 27);
        helper.assertTrue(!sealer.isOutletBlocked() && !sealer.hasLeak() && sealer.getSealedBlockCount() == 27, "Repair must restore the seal");
        // These are the actual loaded data-pack tags, rather than a parallel list in the test.
        for (var tag : new NorthstarEntityTags[] {
                NorthstarEntityTags.CAN_SURVIVE_COLD,
                NorthstarEntityTags.DOESNT_REQUIRE_OXYGEN}) {
            helper.assertTrue(EntityType.ZOMBIFIED_PIGLIN.is(tag.tag), "Undead missing from " + tag);
            helper.assertTrue(!EntityType.PIGLIN.is(tag.tag), "Ordinary piglin incorrectly immune");
        }
        helper.succeed();
    }

    @GameTest(template = "sealing_chamber")
    public static void paneFaces(GameTestHelper helper) {
        var level = helper.getLevel();
        var pos = helper.absolutePos(new BlockPos(2, 2, 2));
        var pane = Blocks.GLASS_PANE.defaultBlockState();
        level.setBlock(pos, pane, 2);
        for (var d : Direction.values())
            helper.assertTrue(!ProgressiveBlockSealer.isFaceOccluded(level, pos, d, true, SealingMode.OXYGEN),
                    "Isolated pane blocks " + d);
        level.setBlock(pos, pane.setValue(BlockStateProperties.NORTH, true).setValue(BlockStateProperties.SOUTH, true), 2);
        for (var d : Direction.values())
            helper.assertTrue(ProgressiveBlockSealer.isFaceOccluded(level, pos, d, true, SealingMode.OXYGEN) == (d.getAxis() == Direction.Axis.X),
                    "Straight pane wrong on " + d);
        helper.succeed();
    }

    @GameTest(template = "sealing_chamber", timeoutTicks = 600)
    public static void planetChunkSmoke(GameTestHelper helper) {
        for (String path : new String[]{"moon", "mars", "mercury", "venus"}) {
            var key = ResourceKey.create(Registries.DIMENSION, ResourceLocation.fromNamespaceAndPath("northstar", path));
            var level = helper.getLevel().getServer().getLevel(key);
            helper.assertTrue(level != null, "Dimension missing: " + path);
            long start = System.nanoTime();
            for (int x = 308; x <= 310; x++)
                for (int z = -184; z <= -182; z++)
                    helper.assertTrue(level.getChunk(x, z) != null, "Could not generate " + path + " chunk");
            com.mojang.logging.LogUtils.getLogger().info("Northstar GameTest: {} 3x3 chunk sample took {} ms", path,
                    (System.nanoTime() - start) / 1_000_000L);
        }
        helper.succeed();
    }

    @GameTest(template = "sealing_chamber")
    public static void partialBlocks(GameTestHelper helper) {
        var level = helper.getLevel();
        var pos = helper.absolutePos(new BlockPos(2, 3, 2));
        var slab = Blocks.STONE_SLAB.defaultBlockState();
        level.setBlock(pos, slab, 2);
        helper.assertTrue(faces(helper, pos).equals(java.util.EnumSet.of(Direction.DOWN)), "Bottom slab must only seal its bottom face");
        level.setBlock(pos, slab.setValue(BlockStateProperties.SLAB_TYPE, net.minecraft.world.level.block.state.properties.SlabType.TOP), 2);
        helper.assertTrue(faces(helper, pos).equals(java.util.EnumSet.of(Direction.UP)), "Top slab must only seal its top face");
        level.setBlock(pos, Blocks.OAK_FENCE.defaultBlockState(), 2);
        helper.assertTrue(faces(helper, pos).isEmpty(), "An isolated fence is not a wall");
        level.setBlock(pos, Blocks.STONE_STAIRS.defaultBlockState(), 2);
        var stairFaces = faces(helper, pos);
        helper.assertTrue(stairFaces.size() == 2 && stairFaces.contains(Direction.DOWN), "Bottom stair must seal a bottom and one vertical face");

        var door = Blocks.SPRUCE_DOOR.defaultBlockState();
        level.setBlock(pos, door, 2);
        var closed = faces(helper, pos);
        level.setBlock(pos, door.setValue(BlockStateProperties.OPEN, true), 2);
        var opened = faces(helper, pos);
        helper.assertTrue(closed.size() == 1 && opened.size() == 1 && !closed.equals(opened), "Solid spruce door must move its sealing face when opened");
        var trap = Blocks.SPRUCE_TRAPDOOR.defaultBlockState();
        level.setBlock(pos, trap, 2);
        helper.assertTrue(faces(helper, pos).equals(java.util.EnumSet.of(Direction.DOWN)), "Closed solid bottom trapdoor must seal downward");
        level.setBlock(pos, trap.setValue(BlockStateProperties.OPEN, true), 2);
        var vertical = faces(helper, pos);
        helper.assertTrue(vertical.size() == 1 && !vertical.contains(Direction.DOWN) && !vertical.contains(Direction.UP), "Open trapdoor has one vertical face");
        level.setBlock(pos, Blocks.OAK_DOOR.defaultBlockState(), 2);
        helper.assertTrue(faces(helper, pos).isEmpty(), "Default datapack bypass for windowed oak door must win");

        var copycat = net.minecraft.core.registries.BuiltInRegistries.BLOCK.getOptional(ResourceLocation.fromNamespaceAndPath("copycats", "copycat_slab"));
        if (copycat.isPresent()) {
            level.setBlock(pos, copycat.get().defaultBlockState(), 2);
            helper.assertTrue(faces(helper, pos).isEmpty(), "Unfilled Copycats+ slab must not seal");
        }
        helper.succeed();
    }

    private static java.util.EnumSet<Direction> faces(GameTestHelper helper, BlockPos pos) {
        var faces = java.util.EnumSet.noneOf(Direction.class);
        for (var d : Direction.values())
            if (ProgressiveBlockSealer.isFaceOccluded(helper.getLevel(), pos, d, true, SealingMode.OXYGEN)) faces.add(d);
        return faces;
    }

    private static void scan(GameTestHelper helper, ProgressiveBlockSealer sealer, BlockPos origin, int cap) {
        if (!sealer.beginSeal(helper.getLevel(), origin, Direction.UP)) return;
        for (int i = 0; i <= cap + 2; i++)
            if (sealer.updateSeal(helper.getLevel(), cap, 1)) return;
        helper.fail("Seal search did not terminate within its bounded budget");
    }
}
