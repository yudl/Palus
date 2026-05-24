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
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;

import java.util.HashSet;
import java.util.Set;

public class GreenSlashProjectileEntity extends ThrowableProjectile {
    private static final int LIFETIME_TICKS = 30;
    private static final int SLOWDOWN_START_TICKS = 10;
    private final Set<Integer> hitEntities = new HashSet<>();
    private float damage = 8.0F;

    public GreenSlashProjectileEntity(EntityType<? extends GreenSlashProjectileEntity> entityType, Level level) {
        super(entityType, level);
    }

    public GreenSlashProjectileEntity(Level level, LivingEntity owner, float damage) {
        super(Palus.GREEN_SLASH_PROJECTILE.get(), owner, level);
        this.damage = damage;
    }

    @Override
    public void tick() {
        super.tick();
        if (!(level() instanceof ServerLevel serverLevel)) {
            return;
        }

        if (tickCount > LIFETIME_TICKS || damage <= 0.7F) {
            dissipate(serverLevel, position());
            discard();
            return;
        }

        Vec3 velocity = getDeltaMovement();
        Vec3 direction = velocity.lengthSqr() > 0.0001D ? velocity.normalize() : getLookAngle();
        ServerVfxSpawner.spawnGreenSlashProjectile(serverLevel, position(), direction, getId());
        if (tickCount >= SLOWDOWN_START_TICKS) {
            Vec3 slowed = velocity.scale(0.80D);
            setDeltaMovement(slowed);
            hasImpulse = true;
            if (slowed.lengthSqr() < 0.18D) {
                dissipate(serverLevel, position());
                discard();
            }
        }
    }

    @Override
    protected boolean canHitEntity(Entity target) {
        return super.canHitEntity(target) && target != getOwner() && !hitEntities.contains(target.getId());
    }

    @Override
    protected void onHitEntity(EntityHitResult result) {
        super.onHitEntity(result);
        Entity target = result.getEntity();
        if (!level().isClientSide && getOwner() instanceof LivingEntity owner && hitEntities.add(target.getId())) {
            target.hurt(damageSources().mobProjectile(this, owner), damage);
            damage *= 0.75F;
            if (level() instanceof ServerLevel serverLevel) {
                Vec3 direction = getDeltaMovement().lengthSqr() > 0.0001D ? getDeltaMovement().normalize() : owner.getLookAngle();
                ServerVfxSpawner.spawnGreenSlashImpact(serverLevel, result.getLocation(), direction, random.nextLong());
            }
        }
    }

    @Override
    protected void onHitBlock(BlockHitResult result) {
        super.onHitBlock(result);
        if (level() instanceof ServerLevel serverLevel) {
            dissipate(serverLevel, result.getLocation());
            discard();
        }
    }

    private void dissipate(ServerLevel level, Vec3 location) {
        Vec3 direction = getDeltaMovement().lengthSqr() > 0.0001D ? getDeltaMovement().normalize() : new Vec3(0.0D, 1.0D, 0.0D);
        ServerVfxSpawner.spawnGreenSlashImpact(level, location, direction, random.nextLong());
    }

    @Override
    protected double getDefaultGravity() {
        return 0.0D;
    }

    @Override
    protected void defineSynchedData(net.minecraft.network.syncher.SynchedEntityData.Builder builder) {
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        damage = tag.getFloat("Damage");
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        tag.putFloat("Damage", damage);
    }
}
