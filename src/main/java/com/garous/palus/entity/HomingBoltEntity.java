package com.garous.palus.entity;

import com.garous.palus.Palus;
import com.garous.palus.vfx.ServerVfxSpawner;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.ThrowableProjectile;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;

import java.util.Comparator;

public class HomingBoltEntity extends ThrowableProjectile {
    private LivingEntity target;
    private int homingDelay = 8;
    private int style;
    private float damage = 10.0F;

    public HomingBoltEntity(EntityType<? extends HomingBoltEntity> entityType, Level level) {
        super(entityType, level);
    }

    public HomingBoltEntity(Level level, LivingEntity owner, int style, float damage) {
        super(Palus.HOMING_BOLT.get(), owner, level);
        this.style = style;
        this.damage = damage;
    }

    @Override
    public void tick() {
        super.tick();
        if (!(level() instanceof ServerLevel serverLevel)) {
            return;
        }
        if (tickCount > 120) {
            discard();
            return;
        }

        Vec3 velocity = getDeltaMovement();
        if (homingDelay-- <= 0) {
            if (target == null || !target.isAlive()) {
                Entity owner = getOwner();
                target = level().getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(15.0D), entity -> entity != owner && entity.isAlive() && !entity.isSpectator())
                        .stream()
                        .min(Comparator.comparingDouble(entity -> entity.distanceToSqr(this)))
                        .orElse(null);
            }
            if (target != null) {
                Vec3 desired = target.getBoundingBox().getCenter().subtract(position()).normalize();
                double speed = Math.max(0.32D, velocity.length());
                velocity = velocity.add(desired.scale(0.16D)).normalize().scale(speed);
                setDeltaMovement(velocity);
                hasImpulse = true;
            }
        }

        if (tickCount % 2 == 0) {
            Vec3 direction = velocity.lengthSqr() > 0.0001D ? velocity.normalize() : getLookAngle();
            if (style == 1) {
                ServerVfxSpawner.spawnRainbowProjectile(serverLevel, position(), direction, random.nextLong());
            } else {
                ServerVfxSpawner.spawnProjectile(serverLevel, position(), direction, random.nextLong());
            }
        }
    }

    @Override
    protected void onHitEntity(EntityHitResult result) {
        super.onHitEntity(result);
        if (!level().isClientSide && getOwner() instanceof LivingEntity owner) {
            result.getEntity().hurt(damageSources().mobProjectile(this, owner), damage);
            if (level() instanceof ServerLevel serverLevel) {
                Vec3 direction = getDeltaMovement().lengthSqr() > 0.0001D ? getDeltaMovement().normalize() : owner.getLookAngle();
                ServerVfxSpawner.spawnLongSlash(serverLevel, result.getEntity().position().add(0.0D, result.getEntity().getBbHeight() * 0.5D, 0.0D), direction, style == 1 ? 3.1F : 4.8F, random.nextLong());
                ServerVfxSpawner.spawnImpact(serverLevel, result.getLocation(), direction, random.nextLong());
            }
            discard();
        }
    }

    @Override
    protected double getDefaultGravity() {
        return 0.0D;
    }

    @Override
    protected void defineSynchedData(net.minecraft.network.syncher.SynchedEntityData.Builder builder) {
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag compound) {
        homingDelay = compound.getInt("HomingDelay");
        style = compound.getInt("Style");
        damage = compound.getFloat("Damage");
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag compound) {
        compound.putInt("HomingDelay", homingDelay);
        compound.putInt("Style", style);
        compound.putFloat("Damage", damage);
    }
}
