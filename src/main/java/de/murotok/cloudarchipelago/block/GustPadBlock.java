package de.murotok.cloudarchipelago.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.InsideBlockEffectApplier;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Böen-Platte: Wer drauftritt, wird von einem Windstoß hochgeschleudert (etwa 10 Blöcke).
 * Schleichen hält dich unten. Landen auf der Platte macht keinen Fallschaden.
 */
public class GustPadBlock extends Block {

    /** Startgeschwindigkeit nach oben (1.4 ≈ 10 Blöcke hoch). */
    private static final double LAUNCH_SPEED = 1.4;
    /** Nur auslösen, wenn das Wesen nicht schon nach oben fliegt. */
    private static final double MAX_UPWARD_SPEED_TO_TRIGGER = 0.3;

    private static final VoxelShape SHAPE = Block.box(0, 0, 0, 16, 3, 16);

    public GustPadBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    protected void entityInside(BlockState state, Level level, BlockPos pos, Entity entity,
                                InsideBlockEffectApplier effectApplier, boolean isPrecise) {
        if (entity.isShiftKeyDown() || entity.isSpectator()) return;
        Vec3 motion = entity.getDeltaMovement();
        if (motion.y > MAX_UPWARD_SPEED_TO_TRIGGER) return;

        if (entity instanceof Player player) {
            // Spieler steuern ihre Bewegung selbst: nur auf ihrem eigenen Client anstoßen
            if (!level.isClientSide() || !player.isLocalPlayer()) return;
            launch(entity, motion);
            level.playLocalSound(entity, SoundEvents.WIND_CHARGE_BURST, SoundSource.BLOCKS, 0.6f, 1.2f);
            for (int i = 0; i < 12; i++) {
                level.addParticle(ParticleTypes.GUST,
                        pos.getX() + level.getRandom().nextDouble(), pos.getY() + 0.3, pos.getZ() + level.getRandom().nextDouble(),
                        0, 0.2, 0);
            }
            return;
        }

        // Tiere, Monster, Items: das macht der Server
        if (level instanceof ServerLevel serverLevel) {
            launch(entity, motion);
            entity.needsSync = true; // neue Geschwindigkeit an alle Clients schicken
            serverLevel.playSound(null, pos, SoundEvents.WIND_CHARGE_BURST.value(), SoundSource.BLOCKS, 0.4f, 1.3f);
            serverLevel.sendParticles(ParticleTypes.GUST, pos.getX() + 0.5, pos.getY() + 0.3, pos.getZ() + 0.5,
                    3, 0.3, 0.1, 0.3, 0.0);
        }
    }

    private static void launch(Entity entity, Vec3 motion) {
        entity.setDeltaMovement(motion.x, LAUNCH_SPEED, motion.z);
        entity.resetFallDistance();
    }

    @Override
    public void fallOn(Level level, BlockState state, BlockPos pos, Entity entity, double fallDistance) {
        // Der Windstoß fängt dich auf: kein Fallschaden
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        // Kleine Luftwirbel, damit man die Platte als "aktiv" erkennt
        if (random.nextInt(3) == 0) {
            level.addParticle(ParticleTypes.CLOUD,
                    pos.getX() + 0.2 + random.nextDouble() * 0.6, pos.getY() + 0.25, pos.getZ() + 0.2 + random.nextDouble() * 0.6,
                    0, 0.06 + random.nextDouble() * 0.04, 0);
        }
    }
}
