package de.murotok.cloudarchipelago.block;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.level.block.state.properties.StairsShape;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Roof block with overlapping tiles (like Macaw's Roofs).
 *
 * Internally it is a stair block: Minecraft already handles facing, inner and
 * outer corners and connecting to neighbours. Only the model (JSON) and the
 * hitbox are different: the hitbox follows the slope of the roof.
 */
public class RoofBlock extends StairBlock {

    /** How the roof slopes inside one block (all values in pixels, 0-16). */
    public enum Profile {
        /** 45 degrees: 1 block up per 1 block. */
        NORMAL(0, 0, 4, 4),
        /** Low roof, lower half: 1 block up per 2 blocks. */
        LOW(0, 0, 2, 4),
        /** Low roof, upper half (place it behind LOW). */
        LOW_UPPER(0, 8, 2, 4),
        /** Steep roof, lower part: 2 blocks up per 1 block. */
        STEEP(0, 0, 4, 2),
        /** Steep roof, upper part (place it on top of STEEP). */
        STEEP_UPPER(8, 0, 4, 2);

        final int front, baseY, rise, run;

        Profile(int front, int baseY, int rise, int run) {
            this.front = front;
            this.baseY = baseY;
            this.rise = rise;
            this.run = run;
        }
    }

    private static final int STEPS = 4;
    private final VoxelShape[] shapes = new VoxelShape[4 * StairsShape.values().length];

    public RoofBlock(BlockState baseState, Profile profile, Properties properties) {
        super(baseState, properties);
        for (Direction facing : Direction.Plane.HORIZONTAL) {
            for (StairsShape shape : StairsShape.values()) {
                shapes[index(facing, shape)] = buildShape(profile, facing, shape);
            }
        }
    }

    // ------------------------------------------------------------ Hitbox

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return shapes[index(state.getValue(FACING), state.getValue(SHAPE))];
    }

    /** Roofs are always placed the right way up (never upside down). */
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        BlockState state = super.getStateForPlacement(context);
        return state == null ? null : state.setValue(HALF, Half.BOTTOM);
    }

    private static int index(Direction facing, StairsShape shape) {
        return facing.get2DDataValue() * StairsShape.values().length + shape.ordinal();
    }

    /**
     * Builds the hitbox. The boxes are made for "facing east" (high side east,
     * corners towards south) and then turned the same way the blockstate turns
     * the model.
     */
    private static VoxelShape buildShape(Profile p, Direction facing, StairsShape shape) {
        boolean inner = shape == StairsShape.INNER_LEFT || shape == StairsShape.INNER_RIGHT;
        boolean outer = shape == StairsShape.OUTER_LEFT || shape == StairsShape.OUTER_RIGHT;
        boolean left = shape == StairsShape.INNER_LEFT || shape == StairsShape.OUTER_LEFT;

        List<double[]> boxes = new ArrayList<>();
        for (int i = 0; i < STEPS; i++) {
            double xf = p.front + p.run * i;
            double top = p.baseY + p.rise * (i + 1);
            double bottom = i == 0 ? 0 : p.baseY + p.rise * i;
            if (outer) {
                boxes.add(new double[] { xf, bottom, xf, 16, top, 16 });
            } else {
                boxes.add(new double[] { xf, bottom, 0, 16, top, 16 });
                if (inner && xf > 0) {
                    boxes.add(new double[] { 0, bottom, xf, xf, top, 16 });
                }
            }
        }

        int yRot = switch (facing) {
            case SOUTH -> 90;
            case WEST -> 180;
            case NORTH -> 270;
            default -> 0;
        };
        if (left) {
            yRot = (yRot + 270) % 360;
        }

        VoxelShape result = Shapes.empty();
        for (double[] b : boxes) {
            for (int r = 0; r < yRot / 90; r++) {
                b = rotate90(b);
            }
            result = Shapes.or(result, Block.box(b[0], b[1], b[2], b[3], b[4], b[5]));
        }
        return result;
    }

    /** Turns a box 90 degrees clockwise (seen from above): east becomes south. */
    private static double[] rotate90(double[] b) {
        return new double[] { 16 - b[5], b[1], b[0], 16 - b[2], b[4], b[3] };
    }
}
