package de.murotok.cloudarchipelago.block;

import de.murotok.cloudarchipelago.wind.WindLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Wind Vane: turns with the wind and shows how strongly it is blowing.
 * A comparator behind it outputs the wind strength as a redstone signal (0, 5, 10 or 15).
 */
public class WindVaneBlock extends Block {

    public static final EnumProperty<Direction> FACING = BlockStateProperties.HORIZONTAL_FACING;
    public static final IntegerProperty WIND = IntegerProperty.create("wind", 0, WindLevel.MAX);

    /** The wind is measured again every this many ticks (randomly in between). */
    private static final int MIN_CHECK_TICKS = 40;
    private static final int MAX_CHECK_TICKS = 100;

    private static final VoxelShape SHAPE = Block.box(5, 0, 5, 11, 16, 11);

    public WindVaneBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(FACING, Direction.NORTH).setValue(WIND, 0));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, WIND);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        BlockState state = defaultBlockState().setValue(FACING, context.getHorizontalDirection());
        return state.setValue(WIND, WindLevel.at(context.getLevel(), context.getClickedPos()));
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean movedByPiston) {
        if (!oldState.is(this)) scheduleCheck(level, pos, level.getRandom());
    }

    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        int wind = WindLevel.at(level, pos);
        Direction facing = state.getValue(FACING);

        // The stronger the wind, the more often the vane turns (not at all when calm)
        if (wind > 0 && random.nextInt(8) < wind) {
            facing = random.nextBoolean() ? facing.getClockWise() : facing.getCounterClockWise();
        }

        BlockState newState = state.setValue(FACING, facing).setValue(WIND, wind);
        if (newState != state) {
            level.setBlock(pos, newState, Block.UPDATE_ALL); // Comparators receive the update too
        }
        scheduleCheck(level, pos, random);
    }

    private void scheduleCheck(Level level, BlockPos pos, RandomSource random) {
        level.scheduleTick(pos, this, MIN_CHECK_TICKS + random.nextInt(MAX_CHECK_TICKS - MIN_CHECK_TICKS + 1));
    }

    @Override
    protected boolean hasAnalogOutputSignal(BlockState state) {
        return true;
    }

    @Override
    protected int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos, Direction direction) {
        return state.getValue(WIND) * 5;
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        int wind = state.getValue(WIND);
        if (wind == 0 || random.nextInt(4 - wind + 1) != 0) return;

        // Draft that blows away from the vane in the arrow's direction
        Direction facing = state.getValue(FACING);
        double speed = 0.04 * wind;
        level.addParticle(ParticleTypes.WHITE_ASH,
                pos.getX() + 0.5, pos.getY() + 0.8 + random.nextDouble() * 0.2, pos.getZ() + 0.5,
                facing.getStepX() * speed, 0.0, facing.getStepZ() * speed);
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
    }

    @Override
    protected BlockState mirror(BlockState state, Mirror mirror) {
        return state.rotate(mirror.getRotation(state.getValue(FACING)));
    }
}
