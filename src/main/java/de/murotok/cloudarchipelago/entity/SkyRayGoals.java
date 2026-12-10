package de.murotok.cloudarchipelago.entity;

import de.murotok.cloudarchipelago.wind.Abyss;
import de.murotok.cloudarchipelago.wind.Thermals;
import java.util.EnumSet;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;

/** Die eigenen KI-Ziele des Wolkenrochens. */
final class SkyRayGoals {

    /** Höhe über dem Boden, in der er normalerweise gleitet. */
    static final int MIN_HEIGHT = 8;
    static final int MAX_HEIGHT = 40;

    /** Boden unter (x, z), oder Integer.MIN_VALUE wenn dort nur Leere ist (zwischen den Inseln). */
    static int groundAt(Level level, double x, double z) {
        int top = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Mth.floor(x), Mth.floor(z));
        return top <= level.getMinY() + 1 ? Integer.MIN_VALUE : top;
    }

    /** Eine sinnvolle Flughöhe bei (x, z): über dem Boden, nie im Abgrund. */
    static double cruiseHeight(SkyRay ray, double x, double z, int min, int max) {
        int ground = groundAt(ray.level(), x, z);
        double y;
        if (ground == Integer.MIN_VALUE) {
            // Keine Insel darunter: ungefähr auf der aktuellen Höhe bleiben
            y = ray.getY() + ray.getRandom().nextInt(13) - 6;
        } else {
            y = ground + min + ray.getRandom().nextInt(max - min + 1);
        }
        return Math.max(y, Abyss.ABYSS_Y + 24);
    }

    // ---------------------------------------------------------------- Zurückschlagen

    /** Wie ein Eisengolem: den Angreifer verfolgen und mit Windstößen bekämpfen. */
    static final class RetaliateGoal extends Goal {
        /** Weiter weg als das: Verfolgung abbrechen. */
        private static final double GIVE_UP_DISTANCE = 40.0;
        /** So lange ohne Treffer: aufgeben (30 Sekunden). */
        private static final int GIVE_UP_TICKS = 600;
        private final SkyRay ray;
        private int ticksWithoutHit;

        RetaliateGoal(SkyRay ray) {
            this.ray = ray;
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            LivingEntity target = ray.getTarget();
            return target != null && target.isAlive() && ray.distanceTo(target) < GIVE_UP_DISTANCE;
        }

        @Override
        public boolean canContinueToUse() {
            return canUse() && ticksWithoutHit < GIVE_UP_TICKS;
        }

        @Override
        public void start() {
            ticksWithoutHit = 0;
            if (ray.isResting()) ray.setResting(false);
        }

        @Override
        public void stop() {
            ray.setTarget(null);
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void tick() {
            LivingEntity target = ray.getTarget();
            if (target == null) return;
            ticksWithoutHit++;
            ray.getLookControl().setLookAt(target, 30.0F, 30.0F);

            // Leicht über dem Ziel anfliegen, damit der Stoß nach außen und oben geht
            ray.getMoveControl().setWantedPosition(target.getX(), target.getY() + 1.5, target.getZ(), 1.8);

            double reach = SkyRay.GUST_RANGE + ray.getBbWidth() / 2;
            if (ray.canGust() && ray.distanceTo(target) < reach && ray.hasLineOfSight(target)
                    && ray.level() instanceof net.minecraft.server.level.ServerLevel level) {
                ray.gust(level, target);
                ticksWithoutHit = 0;
            }
        }
    }

    // ---------------------------------------------------------------- Ausruhen

    /** Nachts landen manche Rochen auf einer Insel und liegen dort flach. */
    static final class RestGoal extends Goal {
        private final SkyRay ray;
        private double groundY;

        RestGoal(SkyRay ray) {
            this.ray = ray;
            setFlags(EnumSet.of(Flag.MOVE, Flag.JUMP));
        }

        @Override
        public boolean canUse() {
            if (!ray.level().isDarkOutside() || ray.getTarget() != null || ray.isInLove()) return false;
            if (ray.getRandom().nextInt(600) != 0) return false;
            int ground = groundAt(ray.level(), ray.getX(), ray.getZ());
            if (ground == Integer.MIN_VALUE || ground <= Abyss.ABYSS_Y || ray.getY() - ground > 48) return false;
            groundY = ground;
            return true;
        }

        @Override
        public boolean canContinueToUse() {
            return ray.level().isDarkOutside() && ray.getTarget() == null;
        }

        @Override
        public void start() {
            ray.getMoveControl().setWantedPosition(ray.getX(), groundY + 0.5, ray.getZ(), 0.6);
        }

        @Override
        public void tick() {
            if (!ray.isResting()) {
                if (ray.getY() - groundY < 2.0) {
                    ray.getNavigation().stop();
                    ray.setResting(true);
                } else {
                    ray.getMoveControl().setWantedPosition(ray.getX(), groundY + 0.5, ray.getZ(), 0.6);
                }
            }
        }

        @Override
        public void stop() {
            if (ray.isResting()) {
                ray.setResting(false);
                ray.setDeltaMovement(ray.getDeltaMovement().add(0, 0.3, 0)); // abheben
            }
        }
    }

    // ---------------------------------------------------------------- In Thermiken kreisen

    static final class RideThermalGoal extends Goal {
        private final SkyRay ray;
        private Thermals.Thermal thermal;
        private int cellX, cellZ;
        private double topY;
        private double angle;
        private int ticks;

        RideThermalGoal(SkyRay ray) {
            this.ray = ray;
            setFlags(EnumSet.of(Flag.MOVE));
        }

        @Override
        public boolean canUse() {
            if (!ray.level().dimension().equals(Thermals.ARCHIPELAGO) || ray.isBaby()) return false;
            if (ray.getRandom().nextInt(80) != 0) return false;

            int baseX = Math.floorDiv(ray.getBlockX(), Thermals.CELL_SIZE);
            int baseZ = Math.floorDiv(ray.getBlockZ(), Thermals.CELL_SIZE);
            double best = Double.MAX_VALUE;
            thermal = null;
            for (int dx = -1; dx <= 1; dx++) {
                for (int dz = -1; dz <= 1; dz++) {
                    Thermals.Thermal t = Thermals.getThermal(ray.level(), baseX + dx, baseZ + dz, ray.getY());
                    if (t == null) continue;
                    double d = Mth.square(t.x() - ray.getX()) + Mth.square(t.z() - ray.getZ());
                    if (d < best && d < 48 * 48) {
                        best = d;
                        thermal = t;
                        cellX = baseX + dx;
                        cellZ = baseZ + dz;
                    }
                }
            }
            if (thermal == null) return false;

            int ground = groundAt(ray.level(), thermal.x(), thermal.z());
            topY = ground == Integer.MIN_VALUE ? ray.getY() + 30 : Math.max(ground, ray.getY()) + MAX_HEIGHT;
            return ray.getY() < topY - 4;
        }

        @Override
        public boolean canContinueToUse() {
            if (ticks > 1200 || ray.getY() >= topY) return false;
            if (ticks % 20 == 0) {
                thermal = Thermals.getThermal(ray.level(), cellX, cellZ, ray.getY());
            }
            return thermal != null;
        }

        @Override
        public void start() {
            ticks = 0;
            angle = Math.atan2(ray.getZ() - thermal.z(), ray.getX() - thermal.x());
        }

        @Override
        public void tick() {
            ticks++;
            double radius = Math.max(3.0, thermal.radius() * 0.7);
            double distance = Math.hypot(ray.getX() - thermal.x(), ray.getZ() - thermal.z());
            boolean inside = distance < thermal.radius() + 2;
            ray.setSoaring(inside);

            // Punkt ein Stück weiter auf dem Kreis anpeilen, etwas höher als jetzt
            if (inside) angle += 0.35 / radius * 3;
            double tx = thermal.x() + Math.cos(angle) * radius;
            double tz = thermal.z() + Math.sin(angle) * radius;
            double ty = inside ? ray.getY() + 4 : ray.getY();
            ray.getMoveControl().setWantedPosition(tx, Math.min(ty, topY), tz, 1.0);
        }

        @Override
        public void stop() {
            ray.setSoaring(false);
            thermal = null;
        }
    }

    // ---------------------------------------------------------------- Umhergleiten

    static final class WanderGlideGoal extends Goal {
        private final SkyRay ray;
        private int ticks;

        WanderGlideGoal(SkyRay ray) {
            this.ray = ray;
            setFlags(EnumSet.of(Flag.MOVE));
        }

        @Override
        public boolean canUse() {
            return !ray.isResting() && ray.getNavigation().isDone();
        }

        @Override
        public boolean canContinueToUse() {
            return ticks < 400 && ray.getMoveControl().hasWanted();
        }

        @Override
        public void start() {
            ticks = 0;
            float yaw = ray.getYRot() + (ray.getRandom().nextFloat() - 0.5F) * 140.0F; // meist grob geradeaus weiter
            double distance = 16 + ray.getRandom().nextInt(25);
            Vec3 dir = Vec3.directionFromRotation(0, yaw);
            double x = ray.getX() + dir.x * distance;
            double z = ray.getZ() + dir.z * distance;
            double y = cruiseHeight(ray, x, z, MIN_HEIGHT, MAX_HEIGHT);
            ray.getMoveControl().setWantedPosition(x, y, z, 1.0);
        }

        @Override
        public void tick() {
            ticks++;
        }
    }

    private SkyRayGoals() {}
}
