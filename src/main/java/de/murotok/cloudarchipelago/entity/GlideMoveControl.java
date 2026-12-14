package de.murotok.cloudarchipelago.entity;

import net.minecraft.util.Mth;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.control.MoveControl;
import net.minecraft.world.phys.Vec3;

/**
 * Glide control: the ray always flies forwards and turns only slowly,
 * so it flies wide arcs instead of hovering in place.
 */
public class GlideMoveControl extends MoveControl<SkyRay> {

    /** Normal turn per tick in degrees (at full speed: turn radius ≈ 5 blocks). */
    private static final float TURN = 4.0F;
    /** Close to the target it turns tighter so it actually reaches it. */
    private static final float TURN_CLOSE = 14.0F;
    private static final double CLOSE = 6.0;
    /** Maximum climb and sink speed. */
    private static final double MAX_VERTICAL = 0.15;
    /** How fast it reaches the target speed (0..1). */
    private static final double ACCEL = 0.12;

    public GlideMoveControl(SkyRay mob) {
        super(mob);
    }

    @Override
    public void tick() {
        if (mob.isResting() || !mob.isNoGravity()) {
            super.tick();
            return;
        }
        Vec3 motion = mob.getDeltaMovement();
        if (this.operation != Operation.MOVE_TO) {
            // No target: slowly glide to a stop
            mob.setDeltaMovement(motion.scale(0.97));
            return;
        }

        double dx = wantedX - mob.getX();
        double dy = wantedY - mob.getY();
        double dz = wantedZ - mob.getZ();
        double horizontal = Math.sqrt(dx * dx + dz * dz);
        double distance = Math.sqrt(horizontal * horizontal + dy * dy);
        if (distance < 1.0) {
            this.operation = Operation.WAIT;
            return;
        }

        // Turn left/right, but only a little per tick
        float targetYaw = (float) (Mth.atan2(dz, dx) * Mth.RAD_TO_DEG) - 90.0F;
        float maxTurn = distance < CLOSE ? TURN_CLOSE : TURN;
        float yaw = rotlerp(mob.getYRot(), targetYaw, maxTurn);
        mob.setYRot(yaw);
        mob.yBodyRot = yaw;
        mob.yHeadRot = yaw;

        double speed = mob.getAttributeValue(Attributes.FLYING_SPEED) * this.speedModifier;
        if (distance < CLOSE) speed *= Math.clamp(distance / CLOSE, 0.35, 1.0);

        float rad = yaw * Mth.DEG_TO_RAD;
        double vx = -Mth.sin(rad) * speed;
        double vz = Mth.cos(rad) * speed;
        double vy = Math.clamp(dy * 0.05, -MAX_VERTICAL, MAX_VERTICAL);

        Vec3 target = new Vec3(vx, vy, vz);
        mob.setDeltaMovement(motion.add(target.subtract(motion).scale(ACCEL)));
        mob.setXRot((float) (-vy / Math.max(speed, 0.05) * 25.0)); // Nose slightly up while climbing
    }
}
