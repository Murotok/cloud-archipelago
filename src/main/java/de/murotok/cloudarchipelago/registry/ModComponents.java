package de.murotok.cloudarchipelago.registry;

import de.murotok.cloudarchipelago.CloudArchipelago;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.Unit;

/** Eigene Item-Eigenschaften (Data Components). */
public final class ModComponents {

    /** Steht auf einem Windsegel, solange es geöffnet ist. */
    public static final DataComponentType<Unit> GLIDER_OPEN = Registry.register(
            BuiltInRegistries.DATA_COMPONENT_TYPE, CloudArchipelago.id("glider_open"),
            new DataComponentType.Builder<Unit>()
                    .persistent(Unit.CODEC)
                    .networkSynchronized(StreamCodec.unit(Unit.INSTANCE))
                    .ignoreSwapAnimation() // Öffnen/Schließen soll das Item in der Hand nicht neu "einwechseln"
                    .build());

    public static void initialize() {
        // Lädt die Klasse, damit die Komponenten angemeldet werden
    }

    private ModComponents() {}
}
