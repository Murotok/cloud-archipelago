package de.murotok.cloudarchipelago.block;

import de.murotok.cloudarchipelago.registry.ModItems;
import de.murotok.cloudarchipelago.wind.Thermals;
import de.murotok.cloudarchipelago.wind.WindVortex;
import net.minecraft.core.BlockPos;
import net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.portal.TeleportTransition;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

public class UpdraftAltarBlock extends Block {

    public static final BooleanProperty HAS_FEATHER = BooleanProperty.create("has_feather");

    // How high the updraft reaches (in blocks above the altar)
    private static final int UPDRAFT_HEIGHT = 48;
    // From this height above the altar you go to the Archipelago
    private static final int TELEPORT_HEIGHT = 40;
    // How strongly the wind pushes upwards per tick
    private static final double LIFT_PER_TICK = 0.25;
    private static final double MAX_RISE_SPEED = 1.5;

    // The altar's shape: base plate + column + top plate (in 1/16 block units)
    private static final VoxelShape SHAPE = Shapes.or(
            Block.box(1, 0, 1, 15, 2, 15),    // base plate
            Block.box(3, 2, 3, 13, 12, 13),   // column
            Block.box(1, 12, 1, 15, 16, 15)   // top plate
    );

    public UpdraftAltarBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(HAS_FEATHER, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(HAS_FEATHER);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    // Right-click WITH an item: place the feather
    @Override
    protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
                                          Player player, InteractionHand hand, BlockHitResult hit) {
        if (stack.isEmpty()) {
            return InteractionResult.TRY_WITH_EMPTY_HAND;
        }
        if (state.getValue(HAS_FEATHER) || !stack.is(ModItems.WIND_FEATHER)) {
            return InteractionResult.PASS;
        }

        if (!level.isClientSide()) {
            stack.consume(1, player);
            level.setBlockAndUpdate(pos, state.setValue(HAS_FEATHER, true));
            level.playSound(null, pos, SoundEvents.BEACON_ACTIVATE, SoundSource.BLOCKS, 1.0F, 1.2F);
            level.scheduleTick(pos, this, 1); // schedule the first "wake-up call" for the next tick
        }
        return InteractionResult.SUCCESS;
    }

    // Right-click with an EMPTY hand: take the feather
    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos,
                                               Player player, BlockHitResult hit) {
        if (!state.getValue(HAS_FEATHER)) {
            return InteractionResult.PASS;
        }

        if (!level.isClientSide()) {
            ItemStack feather = new ItemStack(ModItems.WIND_FEATHER);
            if (!player.getInventory().add(feather)) {
                popResource(level, pos.above(), feather);
            }
            level.setBlockAndUpdate(pos, state.setValue(HAS_FEATHER, false));
            level.playSound(null, pos, SoundEvents.BEACON_DEACTIVATE, SoundSource.BLOCKS, 1.0F, 1.2F);
        }
        return InteractionResult.SUCCESS;
    }

    // The "wake-up call": runs on the server as long as the feather is on the altar
    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (!state.getValue(HAS_FEATHER)) {
            return; // Feather gone -> no new wake-up call -> wind off
        }

        double cx = pos.getX() + 0.5;
        double cz = pos.getZ() + 0.5;
        double bottom = pos.getY() + 1.0;

        // Search area: as wide as the funnel at the top
        double maxR = WindVortex.radiusAt(UPDRAFT_HEIGHT) + 0.5;
        AABB area = new AABB(cx - maxR, bottom, cz - maxR, cx + maxR, bottom + UPDRAFT_HEIGHT, cz + maxR);

        for (ServerPlayer player : level.getEntitiesOfClass(ServerPlayer.class, area)) {
            if (player.isSpectator()) continue;

            // Is the player really INSIDE the funnel? (the radius depends on the height)
            double h = player.getY() - bottom;
            double dx = player.getX() - cx;
            double dz = player.getZ() - cz;
            double dist = Math.sqrt(dx * dx + dz * dz);
            if (dist > WindVortex.radiusAt(h) + 0.5) continue;

            // Turn off creative flight so the wind also works there
            if (player.getAbilities().flying) {
                player.getAbilities().flying = false;
                player.onUpdateAbilities();
            }

            Vec3 motion = player.getDeltaMovement();
            double newY = Math.min(motion.y + LIFT_PER_TICK, MAX_RISE_SPEED);

            // Swirl along: push slightly sideways (tangentially) and pull a little towards the center
            double spinX = 0, spinZ = 0;
            if (dist > 0.1) {
                spinX = (-dz / dist) * 0.12 - (dx / dist) * 0.04;
                spinZ = (dx / dist) * 0.12 - (dz / dist) * 0.04;
            }
            player.setDeltaMovement(motion.x * 0.7 + spinX, newY, motion.z * 0.7 + spinZ);
            // send the new velocity directly to the player's client
            player.connection.send(new ClientboundSetEntityMotionPacket(player.getId(), player.getDeltaMovement()));
            player.resetFallDistance(); // no fall damage from the wind

            boolean highEnough = h > TELEPORT_HEIGHT;
            boolean alreadyThere = level.dimension().equals(Thermals.ARCHIPELAGO);
            if (highEnough && !alreadyThere) {
                sendToArchipelago(level, player);
            }
        }

        WindVortex.spawn(level, pos, UPDRAFT_HEIGHT);
        level.scheduleTick(pos, this, 1); // schedule the next wake-up call
    }

    private static void sendToArchipelago(ServerLevel from, ServerPlayer player) {
        ServerLevel target = from.getServer().getLevel(Thermals.ARCHIPELAGO);
        if (target == null) return;

        BlockPos island = findIsland(target, player.getBlockX(), player.getBlockZ());

        Vec3 destination;
        int slowFallSeconds;
        if (island != null) {
            // Arrive 30 blocks above the island and float down gently
            destination = new Vec3(island.getX() + 0.5, island.getY() + 30, island.getZ() + 0.5);
            slowFallSeconds = 20;
        } else {
            // No island found: arrive high up, with plenty of time to steer
            destination = new Vec3(player.getBlockX() + 0.5, 200, player.getBlockZ() + 0.5);
            slowFallSeconds = 60;
        }

        player.teleport(new TeleportTransition(
                target, destination, Vec3.ZERO,
                player.getYRot(), player.getXRot(),
                TeleportTransition.DO_NOTHING));
        player.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, slowFallSeconds * 20));
    }

    // Searches in rings around (x, z) for an island, every 16 blocks, up to 64 blocks away
    private static BlockPos findIsland(ServerLevel level, int x, int z) {
        for (int r = 0; r <= 64; r += 16) {
            for (int dx = -r; dx <= r; dx += 16) {
                for (int dz = -r; dz <= r; dz += 16) {
                    if (Math.max(Math.abs(dx), Math.abs(dz)) != r) continue; // only the edge of the ring
                    int height = DowndraftAltarBlock.topBlockY(level, x + dx, z + dz);
                    if (height > 10) {
                        return new BlockPos(x + dx, height, z + dz);
                    }
                }
            }
        }
        return null;
    }
}
