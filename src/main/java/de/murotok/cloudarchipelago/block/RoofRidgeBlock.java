package de.murotok.cloudarchipelago.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Ridge on top of a roof: tiles go down on both sides.
 *
 * Ridges connect to each other like fences: straight lines, corners (L),
 * T-junctions and crossings. NORTH/EAST/SOUTH/WEST say which "arms" are shown.
 * At the end of a hip roof (a roof slope continues beyond the end) the ridge
 * ends with two sloped quarters and hip caps instead of an open end.
 * AXIS is only used for a ridge that stands alone (no neighbours).
 */
public class RoofRidgeBlock extends Block {

    public static final EnumProperty<Direction.Axis> AXIS = BlockStateProperties.HORIZONTAL_AXIS;
    public static final BooleanProperty NORTH = BlockStateProperties.NORTH;
    public static final BooleanProperty EAST = BlockStateProperties.EAST;
    public static final BooleanProperty SOUTH = BlockStateProperties.SOUTH;
    public static final BooleanProperty WEST = BlockStateProperties.WEST;

    // Hitbox: a low base, plus a raised part for every arm (height depends on the roof slope)
    private final VoxelShape base, center, armNorth, armSouth, armEast, armWest;

    /** Ridge for the normal 45 degree roof (peak 8 pixels high). */
    public RoofRidgeBlock(Properties properties) {
        this(properties, 8);
    }

    /** @param peak height of the ridge in pixels (low roof 4, normal 8, steep 16) */
    public RoofRidgeBlock(Properties properties, double peak) {
        super(properties);
        double low = peak / 2;
        base = Block.box(0, 0, 0, 16, low, 16);
        center = Block.box(4, low, 4, 12, peak, 12);
        armNorth = Block.box(4, low, 0, 12, peak, 8);
        armSouth = Block.box(4, low, 8, 12, peak, 16);
        armEast = Block.box(8, low, 4, 16, peak, 12);
        armWest = Block.box(0, low, 4, 8, peak, 12);
        registerDefaultState(defaultBlockState()
                .setValue(AXIS, Direction.Axis.Z)
                .setValue(NORTH, true).setValue(SOUTH, true)
                .setValue(EAST, false).setValue(WEST, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(AXIS, NORTH, EAST, SOUTH, WEST);
    }

    // ------------------------------------------------------------ Placing and connecting

    /** A lone ridge runs left to right, as seen by the player placing it. */
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        Direction.Axis axis = context.getHorizontalDirection().getClockWise().getAxis();
        return connect(defaultBlockState().setValue(AXIS, axis), context.getLevel(), context.getClickedPos());
    }

    /** A neighbour changed: check the connections again. */
    @Override
    protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos,
            Direction direction, BlockPos neighbourPos, BlockState neighbour, RandomSource random) {
        return connect(state, level, pos);
    }

    private BlockState connect(BlockState state, BlockGetter level, BlockPos pos) {
        boolean n = isRidge(level, pos.north());
        boolean e = isRidge(level, pos.east());
        boolean s = isRidge(level, pos.south());
        boolean w = isRidge(level, pos.west());
        int count = (n ? 1 : 0) + (e ? 1 : 0) + (s ? 1 : 0) + (w ? 1 : 0);

        if (count == 0) {
            // Alone: a straight piece along AXIS
            boolean alongZ = state.getValue(AXIS) == Direction.Axis.Z;
            n = s = alongZ;
            e = w = !alongZ;
        } else if (count == 1) {
            // End of a line. Which way does the line end?
            Direction end = n ? Direction.SOUTH : s ? Direction.NORTH : e ? Direction.WEST : Direction.EAST;
            if (!(level.getBlockState(pos.relative(end).below()).getBlock() instanceof RoofBlock)) {
                // Gable roof (no roof slope beyond the end): keep going straight through this block
                if (n || s) {
                    n = s = true;
                } else {
                    e = w = true;
                }
            }
            // Otherwise it is a hip roof: only the one arm stays, and the blockstate adds
            // the two sloped hip quarters on the open side (model sky_roof_ridge_hip).
        }
        return state.setValue(NORTH, n).setValue(EAST, e).setValue(SOUTH, s).setValue(WEST, w);
    }

    private static boolean isRidge(BlockGetter level, BlockPos pos) {
        return level.getBlockState(pos).getBlock() instanceof RoofRidgeBlock;
    }

    // ------------------------------------------------------------ Hitbox

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        VoxelShape shape = Shapes.or(base, center);
        if (state.getValue(NORTH)) shape = Shapes.or(shape, armNorth);
        if (state.getValue(SOUTH)) shape = Shapes.or(shape, armSouth);
        if (state.getValue(EAST)) shape = Shapes.or(shape, armEast);
        if (state.getValue(WEST)) shape = Shapes.or(shape, armWest);
        return shape;
    }

    // ------------------------------------------------------------ Turning structures

    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        BlockState turned = state;
        for (Direction d : Direction.Plane.HORIZONTAL) {
            turned = turned.setValue(property(rotation.rotate(d)), state.getValue(property(d)));
        }
        if (rotation == Rotation.CLOCKWISE_90 || rotation == Rotation.COUNTERCLOCKWISE_90) {
            turned = turned.setValue(AXIS,
                    state.getValue(AXIS) == Direction.Axis.X ? Direction.Axis.Z : Direction.Axis.X);
        }
        return turned;
    }

    @Override
    protected BlockState mirror(BlockState state, Mirror mirror) {
        BlockState mirrored = state;
        for (Direction d : Direction.Plane.HORIZONTAL) {
            mirrored = mirrored.setValue(property(mirror.mirror(d)), state.getValue(property(d)));
        }
        return mirrored;
    }

    private static BooleanProperty property(Direction d) {
        return switch (d) {
            case NORTH -> NORTH;
            case EAST -> EAST;
            case SOUTH -> SOUTH;
            default -> WEST;
        };
    }
}
