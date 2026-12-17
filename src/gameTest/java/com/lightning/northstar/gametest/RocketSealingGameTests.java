package com.lightning.northstar.gametest;

import com.lightning.northstar.block.tech.oxygen_sealer.MovingOxygenSealer;
import com.lightning.northstar.block.tech.oxygen_sealer.OxygenSealerBlock;
import com.lightning.northstar.block.tech.oxygen_sealer.OxygenSealerMovementBehaviour;
import com.lightning.northstar.config.NorthstarConfigs;
import com.lightning.northstar.content.NorthstarBlocks;
import com.lightning.northstar.contraption.rocket.RocketContraption;
import com.lightning.northstar.contraption.rocket.RocketContraptionEntity;
import com.simibubi.create.content.contraptions.behaviour.MovementContext;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate.StructureBlockInfo;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("northstar")
@PrefixGameTestTemplate(false)
public class RocketSealingGameTests {
    // Run the shipping movement behaviour in Create's actual ContraptionWorld, not in the ground scanner.
    // We supply the assembled local block map directly; this does not simulate a player piloting a rocket.
    @GameTest(template = "sealing_chamber")
    public static void movingProvider(GameTestHelper helper) {
        var level = helper.getLevel();
        var rocket = new RocketContraption();
        rocket.anchor = helper.absolutePos(new BlockPos(2, 2, 2));
        rocket.bounds = new AABB(-2, -1, -2, 3, 4, 3);
        for (var p : BlockPos.betweenClosed(-2, -1, -2, 2, 3, 2)) {
            if (Math.abs(p.getX()) == 2 || Math.abs(p.getZ()) == 2 || p.getY() == -1 || p.getY() == 3) {
                var pos = p.immutable();
                rocket.getBlocks().put(pos, new StructureBlockInfo(pos, Blocks.STONE.defaultBlockState(), null));
            }
        }
        var pos = new BlockPos(-1, -1, 0);
        var actor = new StructureBlockInfo(pos, NorthstarBlocks.OXYGEN_SEALER.get().defaultBlockState()
                .setValue(OxygenSealerBlock.CAPPED, true), new CompoundTag());
        rocket.getBlocks().put(pos, actor);
        var entity = RocketContraptionEntity.create(level, rocket);
        entity.setPos(rocket.anchor.getX(), rocket.anchor.getY(), rocket.anchor.getZ());
        rocket.getStorage().initialize();
        var context = new MovementContext(level, actor, rocket);
        var behaviour = new OxygenSealerMovementBehaviour();
        try {
            var provider = rescan(context, behaviour);
            helper.assertTrue(!provider.sealer.hasLeak() && provider.sealer.getSealedBlockCount() == 27,
                    "Closed moving hull must contain exactly 27 cells");
            helper.assertTrue(!provider.active, "Empty mounted storage must never oxygenate the hull");

            // Divide off the eastern compartment; it has a hole but is not connected to this outlet.
            for (int y = 0; y <= 2; y++) for (int z = -1; z <= 1; z++) {
                var divider = new BlockPos(0, y, z);
                rocket.getBlocks().put(divider, new StructureBlockInfo(divider, Blocks.STONE.defaultBlockState(), null));
            }
            rocket.getBlocks().remove(new BlockPos(2, 1, 0));
            provider = rescan(context, behaviour);
            helper.assertTrue(!provider.sealer.hasLeak() && provider.sealer.getSealedBlockCount() == 9,
                    "Disconnected vented compartment must not leak the intact compartment");

            rocket.getBlocks().remove(new BlockPos(0, 1, 0));
            provider = rescan(context, behaviour);
            helper.assertTrue(provider.sealer.reachedExterior() && provider.sealer.getSealedBlockCount() == 0,
                    "Opening the divider creates a real path through the outer hull");
            rocket.getBlocks().clear();
            rocket.getBlocks().put(pos, actor);
            provider = rescan(context, behaviour);
            helper.assertTrue(provider.sealer.reachedExterior() && !provider.active, "No shell must not supply oxygen");
        } finally {
            behaviour.stopMoving(context);
        }
        helper.assertTrue(context.temporaryData == null, "Disassembly must clear the provider context");
        helper.succeed();
    }

    private static MovingOxygenSealer rescan(MovementContext context, OxygenSealerMovementBehaviour behaviour) {
        // Advance the ordinary cooldown rather than bypassing or editing the server config.
        int ticks = NorthstarConfigs.server().sealerCheckDelay.get() + 100;
        for (int i = 0; i < ticks; i++) behaviour.tick(context);
        return (MovingOxygenSealer) context.temporaryData;
    }
}
