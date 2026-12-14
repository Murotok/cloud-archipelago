package de.murotok.cloudarchipelago.registry;

import de.murotok.cloudarchipelago.CloudArchipelago;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.Unit;

/** Custom item properties (data components). */
public final class ModComponents {

    /** Present on a Wind Glider while it is open. */
    public static final DataComponentType<Unit> GLIDER_OPEN = Registry.register(
            BuiltInRegistries.DATA_COMPONENT_TYPE, CloudArchipelago.id("glider_open"),
            new DataComponentType.Builder<Unit>()
                    .persistent(Unit.CODEC)
                    .networkSynchronized(StreamCodec.unit(Unit.INSTANCE))
                    .ignoreSwapAnimation() // Opening/folding should not make the item in hand play the swap animation
                    .build());

    public static void initialize() {
        // Loads the class so the components get registered
    }

    private ModComponents() {}
}
