package de.murotok.cloudarchipelago.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Thermal Stone: warm air rises above exposed blocks.
 * The particles show the column, the lift itself is calculated by Thermals.ventLiftAt.
 */
public class ThermalStoneBlock extends Block {

    public ThermalStoneBlock(Properties properties) {
        super(properties);
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (!level.getBlockState(pos.above()).isAir()) return;

        // Heat shimmer right above the stone
        if (random.nextInt(3) == 0) {
            level.addParticle(ParticleTypes.WHITE_ASH,
                    pos.getX() + random.nextDouble(), pos.getY() + 1.1, pos.getZ() + random.nextDouble(),
                    0, 0.05, 0);
        }
        // Rising cloud wisps, also higher up in the column
        if (random.nextInt(4) == 0) {
            level.addAlwaysVisibleParticle(ParticleTypes.CLOUD,
                    pos.getX() + random.nextDouble(), pos.getY() + 1 + random.nextDouble() * 20, pos.getZ() + random.nextDouble(),
                    0, 0.25, 0);
        }
    }
}
