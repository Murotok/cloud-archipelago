package de.murotok.cloudarchipelago.client.mixin;

import de.murotok.cloudarchipelago.CloudArchipelago;
import de.murotok.cloudarchipelago.client.glider.GliderRenderData;
import de.murotok.cloudarchipelago.registry.ModItems;
import de.murotok.cloudarchipelago.wind.WindGlider;
import net.fabricmc.fabric.api.client.rendering.v1.FabricRenderState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.entity.Avatar;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Merkt sich beim Vorbereiten des Spieler-Renderzustands, ob ein geöffnetes Windsegel gehalten wird. */
@Mixin(AvatarRenderer.class)
public class AvatarRendererMixin {

    /** Ein Segel, das als Schirm-Modell gezeichnet wird (assets/cloud-archipelago/items/wind_glider_canopy.json). */
    @Unique
    private static ItemStack cloudArchipelago$canopyStack;

    @Inject(method = "extractRenderState(Lnet/minecraft/world/entity/Avatar;Lnet/minecraft/client/renderer/entity/state/AvatarRenderState;F)V",
            at = @At("TAIL"))
    private void cloudArchipelago$extractGlider(Avatar avatar, AvatarRenderState state, float partialTick, CallbackInfo ci) {
        FabricRenderState data = (FabricRenderState) (Object) state;
        boolean open = avatar instanceof Player player && WindGlider.holdsOpenGlider(player);
        data.setData(GliderRenderData.OPEN, open);
        if (!open) return;

        if (cloudArchipelago$canopyStack == null) {
            cloudArchipelago$canopyStack = new ItemStack(ModItems.WIND_GLIDER);
            cloudArchipelago$canopyStack.set(DataComponents.ITEM_MODEL, CloudArchipelago.id("wind_glider_canopy"));
        }
        ItemStackRenderState canopy = data.getData(GliderRenderData.CANOPY);
        if (canopy == null) {
            canopy = new ItemStackRenderState();
            data.setData(GliderRenderData.CANOPY, canopy);
        }
        Minecraft.getInstance().getItemModelResolver()
                .updateForLiving(canopy, cloudArchipelago$canopyStack, ItemDisplayContext.FIXED, avatar);
    }
}
