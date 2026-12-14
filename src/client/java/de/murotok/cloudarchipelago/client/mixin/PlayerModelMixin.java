package de.murotok.cloudarchipelago.client.mixin;

import de.murotok.cloudarchipelago.client.glider.GliderRenderData;
import net.fabricmc.fabric.api.client.rendering.v1.FabricRenderState;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** When the player hangs on the Wind Glider, both arms go up to the handlebar. */
@Mixin(PlayerModel.class)
public class PlayerModelMixin {

    /** Arms almost straight up and slightly outwards (radians). */
    @Unique
    private static final float ARM_UP = (float) Math.PI * 0.94F;
    @Unique
    private static final float ARM_OUT = 0.22F;

    @Inject(method = "setupAnim(Lnet/minecraft/client/renderer/entity/state/AvatarRenderState;)V", at = @At("TAIL"))
    private void cloudArchipelago$raiseArms(AvatarRenderState state, CallbackInfo ci) {
        if (!Boolean.TRUE.equals(((FabricRenderState) (Object) state).getData(GliderRenderData.OPEN))) return;
        PlayerModel model = (PlayerModel) (Object) this;
        model.rightArm.xRot = -ARM_UP;
        model.rightArm.yRot = 0.0F;
        model.rightArm.zRot = ARM_OUT;
        model.leftArm.xRot = -ARM_UP;
        model.leftArm.yRot = 0.0F;
        model.leftArm.zRot = -ARM_OUT;
    }
}
