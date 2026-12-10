package de.murotok.cloudarchipelago.entity;

import de.murotok.cloudarchipelago.advancement.ModAdvancements;
import de.murotok.cloudarchipelago.registry.ArchipelagoBlocks;
import de.murotok.cloudarchipelago.registry.ModEntities;
import de.murotok.cloudarchipelago.registry.ModItems;
import de.murotok.cloudarchipelago.wind.Abyss;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.BreedGoal;
import net.minecraft.world.entity.ai.goal.FollowParentGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.TemptGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.navigation.FlyingPathNavigation;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;
import com.geckolib.animatable.GeoEntity;
import com.geckolib.animatable.instance.AnimatableInstanceCache;
import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.animation.AnimationController;
import com.geckolib.animation.RawAnimation;
import com.geckolib.animation.object.PlayState;
import com.geckolib.animation.state.AnimationTest;
import com.geckolib.util.GeckoLibUtil;

/**
 * Wolkenrochen: ein großer, friedlicher Rochen, der durch die Luft des Archipels gleitet,
 * in Thermiken kreist, Windfedern verliert und mit Wolkenbeeren gezüchtet wird.
 * Wie ein Eisengolem: Wer ihn angreift, wird verfolgt und mit Windstößen bekämpft.
 */
public class SkyRay extends Animal implements GeoEntity {

    // ---- Werte ----
    public static final double MAX_HEALTH = 20.0;
    public static final double FLYING_SPEED = 0.35;
    /** Rückstoß des Windstoßes: so stark nach hinten und nach oben. */
    private static final double GUST_PUSH = 1.6;
    private static final double GUST_LIFT = 0.5;
    /** Nur wer näher ist als das, bekommt den Windstoß ab (plus halbe Körperbreite). */
    public static final double GUST_RANGE = 3.5;
    /** Schaden des Windstoßes (4 = 2 Herzen). */
    public static final double GUST_DAMAGE = 4.0;
    private static final int GUST_COOLDOWN = 40;       // 2 Sekunden
    /** Alle 10 bis 20 Minuten verliert er von selbst eine Windfeder. */
    private static final int MIN_FEATHER_TICKS = 12000;
    private static final int MAX_FEATHER_TICKS = 24000;

    // ---- Animationen (Namen wie in sky_ray.animation.json) ----
    private static final RawAnimation GLIDE = RawAnimation.begin().thenLoop("animation.sky_ray.glide");
    private static final RawAnimation FLAP = RawAnimation.begin().thenLoop("animation.sky_ray.flap");
    private static final RawAnimation SOAR = RawAnimation.begin().thenLoop("animation.sky_ray.soar");
    private static final RawAnimation REST = RawAnimation.begin().thenLoop("animation.sky_ray.rest");
    private static final RawAnimation BANK_LEFT = RawAnimation.begin().thenPlayAndHold("animation.sky_ray.bank_left");
    private static final RawAnimation BANK_RIGHT = RawAnimation.begin().thenPlayAndHold("animation.sky_ray.bank_right");
    private static final RawAnimation GUST = RawAnimation.begin().thenPlay("animation.sky_ray.gust");
    private static final RawAnimation HURT = RawAnimation.begin().thenPlay("animation.sky_ray.hurt");

    private final AnimatableInstanceCache geoCache = GeckoLibUtil.createInstanceCache(this);

    // ---- Synchronisierte Zustände (für die Animationen auf dem Client) ----
    private static final EntityDataAccessor<Byte> DATA_FLAGS = SynchedEntityData.defineId(SkyRay.class, EntityDataSerializers.BYTE);
    private static final int FLAG_RESTING = 1;
    private static final int FLAG_SOARING = 2;

    private int gustCooldown;
    private int featherTime;

    public SkyRay(EntityType<? extends SkyRay> type, Level level) {
        super(type, level);
        this.moveControl = new GlideMoveControl(this);
        this.setNoGravity(true);
        this.featherTime = nextFeatherTime(this.random);
        this.setPathfindingMalus(PathType.WATER, -1.0F);
        this.setPathfindingMalus(PathType.FIRE, -1.0F);
        this.setPathfindingMalus(PathType.FENCE, -1.0F);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Animal.createAnimalAttributes()
                .add(Attributes.MAX_HEALTH, MAX_HEALTH)
                .add(Attributes.FLYING_SPEED, FLYING_SPEED)
                .add(Attributes.MOVEMENT_SPEED, 0.2)
                .add(Attributes.FOLLOW_RANGE, 32.0)
                .add(Attributes.ATTACK_DAMAGE, GUST_DAMAGE);
    }

    /** Spawnregel: nur unter freiem Himmel und nicht im Abgrund. */
    public static boolean checkSkyRaySpawnRules(EntityType<SkyRay> type, LevelAccessor level, EntitySpawnReason reason,
                                                BlockPos pos, RandomSource random) {
        if (pos.getY() <= Abyss.ABYSS_Y) return false;
        return level.getHeight(Heightmap.Types.MOTION_BLOCKING, pos.getX(), pos.getZ()) <= pos.getY();
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_FLAGS, (byte) 0);
    }

    private boolean getFlag(int flag) {
        return (this.entityData.get(DATA_FLAGS) & flag) != 0;
    }

    private void setFlag(int flag, boolean on) {
        byte b = this.entityData.get(DATA_FLAGS);
        this.entityData.set(DATA_FLAGS, (byte) (on ? b | flag : b & ~flag));
    }

    public boolean isResting() { return getFlag(FLAG_RESTING); }
    public boolean isSoaring() { return getFlag(FLAG_SOARING); }

    void setSoaring(boolean soaring) { setFlag(FLAG_SOARING, soaring); }

    void setResting(boolean resting) {
        setFlag(FLAG_RESTING, resting);
        // Beim Ausruhen fällt er sanft auf die Insel, sonst schwebt er
        this.setNoGravity(!resting);
    }

    // ---------------------------------------------------------------- KI

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(1, new SkyRayGoals.RetaliateGoal(this));
        this.goalSelector.addGoal(2, new BreedGoal(this, 1.0));
        this.goalSelector.addGoal(3, new TemptGoal(this, 1.0, this::isFood, false));
        this.goalSelector.addGoal(4, new FollowParentGoal(this, 1.1));
        this.goalSelector.addGoal(5, new SkyRayGoals.RestGoal(this));
        this.goalSelector.addGoal(6, new SkyRayGoals.RideThermalGoal(this));
        this.goalSelector.addGoal(7, new SkyRayGoals.WanderGlideGoal(this));
        this.goalSelector.addGoal(8, new LookAtPlayerGoal(this, Player.class, 10.0F));
        // Wer ihn angreift, wird zum Ziel (wie beim Eisengolem)
        this.targetSelector.addGoal(1, new HurtByTargetGoal(this));
    }

    @Override
    protected PathNavigation createNavigation(Level level) {
        FlyingPathNavigation navigation = new FlyingPathNavigation(this, level);
        navigation.setCanOpenDoors(false);
        navigation.setCanFloat(false);
        return navigation;
    }

    boolean canGust() { return gustCooldown == 0; }

    // ---------------------------------------------------------------- Bewegung

    @Override
    public void travel(Vec3 input) {
        if (isResting() || !this.isNoGravity()) {
            super.travel(input);
            return;
        }
        // Gleiten: die Steuerung (GlideMoveControl) setzt die Geschwindigkeit direkt
        this.move(MoverType.SELF, this.getDeltaMovement());
        this.setDeltaMovement(this.getDeltaMovement().scale(0.96));
        this.calculateEntityAnimation(false);
    }

    @Override
    protected void checkFallDamage(boolean onGround, BlockState state, BlockPos pos) {
        // Kein Fallschaden
    }

    @Override
    public boolean causeFallDamage(double fallDistance, float multiplier, DamageSource source) {
        return false;
    }

    // ---------------------------------------------------------------- Ticks

    @Override
    public void aiStep() {
        super.aiStep();
        if (this.level() instanceof ServerLevel serverLevel && this.isAlive()) {
            if (gustCooldown > 0) gustCooldown--;
            // Fortschritt "Manta Watcher": Spieler in der Nähe haben einen Rochen gesehen
            if (this.tickCount % 40 == 0) {
                for (ServerPlayer player : serverLevel.players()) {
                    if (!player.isSpectator() && player.distanceToSqr(this) < 16 * 16) {
                        ModAdvancements.award(player, ModAdvancements.MANTA_WATCHER);
                    }
                }
            }
            // Windfeder abwerfen (wie das Huhn sein Ei)
            if (!this.isBaby() && --featherTime <= 0) {
                this.spawnAtLocation(serverLevel, ModItems.WIND_FEATHER);
                this.playSound(SoundEvents.PHANTOM_FLAP, 0.6F, 1.4F);
                featherTime = nextFeatherTime(this.random);
            }
        }
    }

    private static int nextFeatherTime(RandomSource random) {
        return MIN_FEATHER_TICKS + random.nextInt(MAX_FEATHER_TICKS - MIN_FEATHER_TICKS + 1);
    }

    // ---------------------------------------------------------------- Abwehr

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
        boolean hurt = super.hurtServer(level, source, amount);
        if (hurt) {
            if (isResting()) setResting(false);
            triggerAnim("action", "hurt");
        }
        return hurt;
    }

    /** Windstoß: schleudert das Ziel weg und macht etwas Schaden. */
    void gust(ServerLevel level, LivingEntity target) {
        gustCooldown = GUST_COOLDOWN;
        Vec3 away = target.position().subtract(this.position()).multiply(1, 0, 1);
        away = away.lengthSqr() < 1.0E-4 ? new Vec3(0, 0, 1) : away.normalize();

        target.hurtServer(level, this.damageSources().mobAttack(this), (float) this.getAttributeValue(Attributes.ATTACK_DAMAGE));
        Vec3 push = away.scale(GUST_PUSH).add(0, GUST_LIFT, 0);
        target.setDeltaMovement(target.getDeltaMovement().add(push));
        target.resetFallDistance();

        if (target instanceof ServerPlayer player) {
            // Spieler steuern ihre Bewegung selbst: die neue Geschwindigkeit muss ihnen geschickt werden
            player.connection.send(new ClientboundSetEntityMotionPacket(player.getId(), player.getDeltaMovement()));
            ModAdvancements.award(player, ModAdvancements.GONE_WITH_THE_WIND);
        } else {
            target.needsSync = true;
        }

        triggerAnim("action", "gust");
        level.playSound(null, this.getX(), this.getY(), this.getZ(), SoundEvents.WIND_CHARGE_BURST.value(),
                SoundSource.NEUTRAL, 1.0F, 0.8F);
        Vec3 mid = this.position().add(target.position()).scale(0.5);
        level.sendParticles(ParticleTypes.GUST_EMITTER_SMALL, mid.x, mid.y + 0.5, mid.z, 1, 0, 0, 0, 0);
    }

    // ---------------------------------------------------------------- Animationen (GeckoLib)

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        // Grundbewegung: gleiten, flattern, in der Thermik schweben, ausruhen
        controllers.add(new AnimationController<SkyRay>("movement", 8, SkyRay::movementState));
        // In Kurven zur Seite kippen
        controllers.add(new AnimationController<SkyRay>("bank", 6, SkyRay::bankState));
        // Einmalige Aktionen, vom Server ausgelöst
        controllers.add(new AnimationController<SkyRay>("action", 2, test -> PlayState.STOP)
                .triggerableAnim("gust", GUST)
                .triggerableAnim("hurt", HURT));
    }

    private static PlayState movementState(AnimationTest<SkyRay> test) {
        SkyRay ray = test.animatable();
        if (ray.isResting()) return test.setAndContinue(REST);
        if (ray.isSoaring()) return test.setAndContinue(SOAR);
        if (ray.getDeltaMovement().y > 0.04) return test.setAndContinue(FLAP);
        return test.setAndContinue(GLIDE);
    }

    private static PlayState bankState(AnimationTest<SkyRay> test) {
        SkyRay ray = test.animatable();
        if (ray.isResting()) return PlayState.STOP;
        float bank = ray.getBank();
        if (bank > 0.25F) return test.setAndContinue(BANK_RIGHT);
        if (bank < -0.25F) return test.setAndContinue(BANK_LEFT);
        return PlayState.STOP;
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return geoCache;
    }

    // ---------------------------------------------------------------- Zucht

    @Override
    public boolean isFood(ItemStack stack) {
        return stack.is(ArchipelagoBlocks.CLOUDBERRIES);
    }

    @Override
    public AgeableMob getBreedOffspring(ServerLevel level, AgeableMob partner) {
        return ModEntities.SKY_RAY.create(level, EntitySpawnReason.BREEDING);
    }

    // ---------------------------------------------------------------- Speichern

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
        super.addAdditionalSaveData(output);
        output.putInt("FeatherTime", featherTime);
        output.putBoolean("Resting", isResting());
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
        super.readAdditionalSaveData(input);
        featherTime = input.getIntOr("FeatherTime", nextFeatherTime(this.random));
        setResting(input.getBooleanOr("Resting", false));
    }

    // ---------------------------------------------------------------- Geräusche

    @Override
    protected SoundEvent getAmbientSound() { return SoundEvents.PHANTOM_FLAP; }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) { return SoundEvents.DOLPHIN_HURT; }

    @Override
    protected SoundEvent getDeathSound() { return SoundEvents.PHANTOM_DEATH; }

    @Override
    protected float getSoundVolume() { return 0.5F; }

    @Override
    public int getAmbientSoundInterval() { return 160; }

    @Override
    public float getVoicePitch() { return super.getVoicePitch() * 0.7F; }

    // ---------------------------------------------------------------- Kleinkram

    public boolean isFlying() { return !this.onGround(); }

    /** Für die Animation: wie stark er gerade in der Kurve liegt (-1 links bis 1 rechts). */
    public float getBank() {
        return Math.clamp(Mth.wrapDegrees(this.getYRot() - this.yRotO) / 4.0F, -1.0F, 1.0F);
    }
}
