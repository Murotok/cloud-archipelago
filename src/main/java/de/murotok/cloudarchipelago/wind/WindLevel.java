package de.murotok.cloudarchipelago.wind;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;

/**
 * Wind strength at a position, in four levels: 0 = calm, 1 = light, 2 = strong, 3 = storm.
 * Shown by the Wind Vane and output as a redstone signal.
 */
public final class WindLevel {

    public static final int MAX = 3;
    /** From this height on, the wind in the Overworld blows one level stronger. */
    private static final int HIGH_ALTITUDE = 120;

    public static int at(Level level, BlockPos pos) {
        // No wind under a roof, in caves or in the Nether
        if (level.getHeight(Heightmap.Types.MOTION_BLOCKING, pos.getX(), pos.getZ()) > pos.getY() + 1) {
            return 0;
        }

        if (level.dimension().equals(Thermals.ARCHIPELAGO)) {
            double strength = Thermals.biomeWindStrength(level, pos);
            int wind;
            if (strength < 0.05) wind = 0;        // calm
            else if (strength < 0.75) wind = 1;   // e.g. Blossom Meadow, Mist Moor
            else if (strength < 1.2) wind = 2;    // e.g. Gusty Ridge, Frost Peaks
            else wind = 3;                        // Gale Pocket, Amber Terraces, Stormy Crags
            // An active thermal nearby adds one level
            if (wind > 0 && Thermals.liftAt(level, pos.getX() + 0.5, pos.getY() + 1, pos.getZ() + 0.5) > 0) wind++;
            return Math.min(MAX, wind);
        }

        int wind = 1;
        if (level.isRaining()) wind++;
        if (level.isThundering()) wind++;
        if (pos.getY() >= HIGH_ALTITUDE) wind++;
        return Math.min(MAX, wind);
    }

    private WindLevel() {}
}
