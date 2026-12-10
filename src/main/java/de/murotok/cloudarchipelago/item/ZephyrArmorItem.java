package de.murotok.cloudarchipelago.item;

import com.geckolib.animatable.GeoItem;
import com.geckolib.animatable.instance.AnimatableInstanceCache;
import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.animation.AnimationController;
import com.geckolib.animation.RawAnimation;
import com.geckolib.util.GeckoLibUtil;
import java.util.function.Consumer;
import net.minecraft.world.item.Item;

/**
 * Zephyr-Rüstung als 3D-Modell (GeckoLib).
 * Modell:      assets/cloud-archipelago/geckolib/models/item/armor/zephyr_armor.geo.json
 * Animation:   assets/cloud-archipelago/geckolib/animations/item/armor/zephyr_armor.animation.json
 * Textur:      assets/cloud-archipelago/textures/item/armor/zephyr_armor.png
 */
public class ZephyrArmorItem extends Item implements GeoItem {

    /** Die Flügel an Helm und Rücken bewegen sich leicht im Wind. */
    private static final RawAnimation IDLE = RawAnimation.begin().thenLoop("animation.zephyr_armor.idle");

    /**
     * Der Renderer (ein GeoRenderProvider) gehört zum Client und wird beim Client-Start hier eingetragen
     * (siehe CloudArchipelagoClient). Der Server braucht ihn nicht.
     * Absichtlich als Object: Der gemeinsame Code darf keine Client-Klassen von GeckoLib kennen,
     * sonst schlägt das Kompilieren fehl.
     */
    public static Object clientRenderProvider;

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);

    public ZephyrArmorItem(Properties properties) {
        super(properties);
    }

    @Override
    @SuppressWarnings({"rawtypes", "unchecked"})
    public void createGeoRenderer(Consumer consumer) {
        if (clientRenderProvider != null) consumer.accept(clientRenderProvider);
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<ZephyrArmorItem>("idle", 0, test -> test.setAndContinue(IDLE)));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return cache;
    }
}
