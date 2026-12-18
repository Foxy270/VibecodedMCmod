package com.parallelscript;

import java.util.List;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.ai.goal.ActiveTargetGoal;
import net.minecraft.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.entity.ai.goal.SwimGoal;
import net.minecraft.entity.ai.goal.WanderAroundFarGoal;
import net.minecraft.entity.attribute.DefaultAttributeContainer;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.data.DataTracker;
import net.minecraft.entity.data.TrackedData;
import net.minecraft.entity.data.TrackedDataHandlerRegistry;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

/**
 * Одна сущность, много «видов». Вид = имя PNG в textures/entity/<вид>.png.
 * Поведение:
 *  watcher - стоит вдали, исчезает, если долго смотреть или подойти близко
 *  stalker - замирает, пока на него смотрят (как Weeping Angel), иначе идёт к игроку
 *  любой другой вид - обычный преследователь
 */
public class ParallelEntity extends HostileEntity {
    public static final List<String> VARIANTS = List.of("watcher", "stalker", "chaser");
    private static final TrackedData<String> VARIANT =
            DataTracker.registerData(ParallelEntity.class, TrackedDataHandlerRegistry.STRING);

    private int stareTicks;
    private boolean frozen;

    public ParallelEntity(EntityType<? extends HostileEntity> type, World world) {
        super(type, world);
    }

    public static DefaultAttributeContainer.Builder createAttributes() {
        return HostileEntity.createHostileAttributes()
                .add(EntityAttributes.GENERIC_MAX_HEALTH, 40.0)
                .add(EntityAttributes.GENERIC_MOVEMENT_SPEED, 0.32)
                .add(EntityAttributes.GENERIC_ATTACK_DAMAGE, 6.0)
                .add(EntityAttributes.GENERIC_FOLLOW_RANGE, 64.0);
    }

    @Override
    protected void initDataTracker() {
        super.initDataTracker();
        dataTracker.startTracking(VARIANT, "watcher");
    }

    public String getVariant() { return dataTracker.get(VARIANT); }
    public void setVariant(String v) { dataTracker.set(VARIANT, v); }

    @Override
    protected void initGoals() {
        goalSelector.add(1, new SwimGoal(this));
        goalSelector.add(2, new MeleeAttackGoal(this, 1.0, false));
        goalSelector.add(5, new WanderAroundFarGoal(this, 0.6));
        targetSelector.add(1, new ActiveTargetGoal<>(this, PlayerEntity.class, true));
    }

    private boolean isLookedAt(PlayerEntity p) {
        Vec3d look = p.getRotationVec(1.0f);
        Vec3d to = getEyePos().subtract(p.getEyePos()).normalize();
        return look.dotProduct(to) > 0.7 && p.canSee(this);
    }

    @Override
    public void tick() {
        super.tick();
        if (getWorld().isClient) return;
        frozen = false;
        PlayerEntity p = getWorld().getClosestPlayer(this, 80);
        if (p == null || p.isSpectator()) return;
        boolean looked = isLookedAt(p);
        switch (getVariant()) {
            case "watcher" -> {
                frozen = true;
                setTarget(null);
                if (looked) { if (++stareTicks > 50) vanish(); }
                else if (stareTicks > 0) stareTicks--;
                if (distanceTo(p) < 8) vanish();
            }
            case "stalker" -> frozen = looked;
            default -> { }
        }
    }

    private void vanish() {
        if (getWorld() instanceof ServerWorld sw) {
            sw.spawnParticles(ParticleTypes.LARGE_SMOKE, getX(), getY() + 1, getZ(), 25, 0.3, 0.8, 0.3, 0.02);
        }
        playSound(SoundEvents.ENTITY_ENDERMAN_STARE, 1.0f, 0.5f);
        discard();
    }

    @Override
    public void travel(Vec3d input) {
        if (frozen) {
            setVelocity(0, getVelocity().y, 0);
            super.travel(Vec3d.ZERO);
        } else {
            super.travel(input);
        }
    }

    @Override
    public boolean tryAttack(Entity target) {
        if (frozen) return false;
        boolean hit = super.tryAttack(target);
        if (hit && target instanceof LivingEntity le) {
            le.addStatusEffect(new StatusEffectInstance(StatusEffects.DARKNESS, 160));
            playSound(SoundEvents.ENTITY_GHAST_SCREAM, 1.0f, 0.4f);
        }
        return hit;
    }

    @Override
    public void writeCustomDataToNbt(NbtCompound nbt) {
        super.writeCustomDataToNbt(nbt);
        nbt.putString("Variant", getVariant());
    }

    @Override
    public void readCustomDataFromNbt(NbtCompound nbt) {
        super.readCustomDataFromNbt(nbt);
        if (nbt.contains("Variant")) setVariant(nbt.getString("Variant"));
    }
}
