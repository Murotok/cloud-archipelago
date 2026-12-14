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
 * Zephyr armor as a 3D model (GeckoLib).
 * Model:       assets/cloud-archipelago/geckolib/models/item/armor/zephyr_armor.geo.json
 * Animation:   assets/cloud-archipelago/geckolib/animations/item/armor/zephyr_armor.animation.json
 * Texture:     assets/cloud-archipelago/textures/item/armor/zephyr_armor.png
 */
public class ZephyrArmorItem extends Item implements GeoItem {

    /** The wings on the helmet and back move gently in the wind. */
    private static final RawAnimation IDLE = RawAnimation.begin().thenLoop("animation.zephyr_armor.idle");

    /**
     * The renderer (a GeoRenderProvider) belongs to the client and is set here when the client starts
     * (see CloudArchipelagoClient). The server doesn't need it.
     * Deliberately an Object: the shared code must not know GeckoLib's client classes,
     * otherwise compiling fails.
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
