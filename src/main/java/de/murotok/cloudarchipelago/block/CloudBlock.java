package de.murotok.cloudarchipelago.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.HalfTransparentBlock;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Wolkenblock: halb durchsichtig und weich. Man kann darauf stehen,
 * und egal aus welcher Höhe man fällt, die Wolke fängt einen ohne Schaden auf.
 */
public class CloudBlock extends HalfTransparentBlock {

    public CloudBlock(Properties properties) {
        super(properties);
    }

    @Override
    public void fallOn(Level level, BlockState state, BlockPos pos, Entity entity, double fallDistance) {
        // Kein super-Aufruf: der würde Fallschaden machen
        if (level.isClientSide() && fallDistance > 3) {
            // Ein Wolkenpuff beim Aufkommen, größer bei tieferem Fall
            int puffs = (int) Math.min(24, 4 + fallDistance);
            for (int i = 0; i < puffs; i++) {
                level.addParticle(ParticleTypes.CLOUD,
                        entity.getX() + (level.getRandom().nextDouble() - 0.5) * 1.5,
                        pos.getY() + 1.05,
                        entity.getZ() + (level.getRandom().nextDouble() - 0.5) * 1.5,
                        (level.getRandom().nextDouble() - 0.5) * 0.15, 0.02, (level.getRandom().nextDouble() - 0.5) * 0.15);
            }
        }
    }
}
