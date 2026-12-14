package de.murotok.cloudarchipelago.block;

import de.murotok.cloudarchipelago.registry.ModItems;
import de.murotok.cloudarchipelago.wind.Thermals;
import de.murotok.cloudarchipelago.wind.WindVortex;
import net.minecraft.core.BlockPos;
import net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import de.murotok.cloudarchipelago.advancement.ModAdvancements;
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

/**
 * The counterpart to the Updraft Altar: with an Anchor Stone on it, a downdraft funnel forms
 * BELOW the altar. Whoever jumps in is sucked down and lands in the Overworld.
 */
public class DowndraftAltarBlock extends Block {

    public static final BooleanProperty HAS_ANCHOR = BooleanProperty.create("has_anchor");

    // How deep the suction reaches below the altar
    private static final int DOWNDRAFT_DEPTH = 48;
    // From this depth below the altar you go to the Overworld
    private static final int TELEPORT_DEPTH = 32;
    // How strongly the suction pulls downwards per tick
    private static final double PULL_PER_TICK = 0.2;
    private static final double MAX_FALL_SPEED = 2.0;

    private static final VoxelShape SHAPE = Shapes.or(
            Block.box(1, 0, 1, 15, 2, 15),
            Block.box(3, 2, 3, 13, 12, 13),
            Block.box(1, 12, 1, 15, 16, 15)
    );

    public DowndraftAltarBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(HAS_ANCHOR, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(HAS_ANCHOR);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    // Right-click WITH an item: place the Anchor Stone
    @Override
    protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
                                          Player player, InteractionHand hand, BlockHitResult hit) {
        if (stack.isEmpty()) {
            return InteractionResult.TRY_WITH_EMPTY_HAND;
        }
        if (state.getValue(HAS_ANCHOR) || !stack.is(ModItems.ANCHOR_STONE)) {
            return InteractionResult.PASS;
        }

        if (!level.isClientSide()) {
            stack.consume(1, player);
            level.setBlockAndUpdate(pos, state.setValue(HAS_ANCHOR, true));
            level.playSound(null, pos, SoundEvents.BEACON_ACTIVATE, SoundSource.BLOCKS, 1.0F, 0.6F);
            level.scheduleTick(pos, this, 1);
        }
        return InteractionResult.SUCCESS;
    }

    // Right-click with an EMPTY hand: take the Anchor Stone
    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos,
                                               Player player, BlockHitResult hit) {
        if (!state.getValue(HAS_ANCHOR)) {
            return InteractionResult.PASS;
        }

        if (!level.isClientSide()) {
            ItemStack anchor = new ItemStack(ModItems.ANCHOR_STONE);
            if (!player.getInventory().add(anchor)) {
                popResource(level, pos.above(), anchor);
            }
            level.setBlockAndUpdate(pos, state.setValue(HAS_ANCHOR, false));
            level.playSound(null, pos, SoundEvents.BEACON_DEACTIVATE, SoundSource.BLOCKS, 1.0F, 0.6F);
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (!state.getValue(HAS_ANCHOR)) {
            return;
        }

        double cx = pos.getX() + 0.5;
        double cz = pos.getZ() + 0.5;
        double altarY = pos.getY();

        double maxR = WindVortex.radiusAt(DOWNDRAFT_DEPTH, true) + 0.5;
        AABB area = new AABB(cx - maxR, altarY - DOWNDRAFT_DEPTH, cz - maxR, cx + maxR, altarY + 1, cz + maxR);

        for (ServerPlayer player : level.getEntitiesOfClass(ServerPlayer.class, area)) {
            if (player.isSpectator()) continue;
            if (player.onGround()) continue; // Anyone still standing on the platform is not pulled

            // How deep is the player below the altar? Are they inside the funnel?
            double depth = altarY - player.getY();
            double dx = player.getX() - cx;
            double dz = player.getZ() - cz;
            double dist = Math.sqrt(dx * dx + dz * dz);
            if (dist > WindVortex.radiusAt(depth, true) + 0.5) continue;

            if (player.getAbilities().flying) {
                player.getAbilities().flying = false;
                player.onUpdateAbilities();
            }

            Vec3 motion = player.getDeltaMovement();
            double newY = Math.max(motion.y - PULL_PER_TICK, -MAX_FALL_SPEED);

            // Swirl along (the opposite way to the updraft) and pull slightly towards the center
            double spinX = 0, spinZ = 0;
            if (dist > 0.1) {
                spinX = (dz / dist) * 0.12 - (dx / dist) * 0.04;
                spinZ = (-dx / dist) * 0.12 - (dz / dist) * 0.04;
            }
            player.setDeltaMovement(motion.x * 0.7 + spinX, newY, motion.z * 0.7 + spinZ);
            player.connection.send(new ClientboundSetEntityMotionPacket(player.getId(), player.getDeltaMovement()));
            player.resetFallDistance();

            boolean deepEnough = depth > TELEPORT_DEPTH;
            boolean inArchipelago = level.dimension().equals(Thermals.ARCHIPELAGO);
            if (deepEnough && inArchipelago) {
                sendToOverworld(level, player);
            }
        }

        WindVortex.spawn(level, pos, DOWNDRAFT_DEPTH, true);
        level.scheduleTick(pos, this, 1);
    }

    private static void sendToOverworld(ServerLevel from, ServerPlayer player) {
        ServerLevel overworld = from.getServer().overworld();
        int x = player.getBlockX();
        int z = player.getBlockZ();

        // Load/generate the target chunk first, otherwise Minecraft doesn't know the ground height there yet
        int surface = topBlockY(overworld, x, z);

        // Arrive 40 blocks above the ground and float down gently ("falling through the clouds")
        Vec3 destination = new Vec3(x + 0.5, surface + 40, z + 0.5);

        player.teleport(new TeleportTransition(
                overworld, destination, Vec3.ZERO,
                player.getYRot(), player.getXRot(),
                TeleportTransition.DO_NOTHING));
        player.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 15 * 20));
        ModAdvancements.award(player, ModAdvancements.HOMEWARD_BOUND);
    }

    /** Height of the topmost solid block at (x, z). Loads the chunk for that if needed. */
    public static int topBlockY(ServerLevel level, int x, int z) {
        return level.getChunk(x >> 4, z >> 4)
                .getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x & 15, z & 15);
    }
}
