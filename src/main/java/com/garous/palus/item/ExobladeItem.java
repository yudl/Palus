package com.garous.palus.item;

import com.garous.palus.Palus;
import com.garous.palus.data.ExobladeState;
import com.garous.palus.entity.HomingBoltEntity;
import com.garous.palus.vfx.HandAnchor;
import com.garous.palus.vfx.ServerVfxSpawner;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.Tier;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.List;

public class ExobladeItem extends SwordItem {
    private static final int DASH_TICKS = 16;
    private static final int DASH_COOLDOWN = 20;
    private static final int BUFF_WINDOW_TICKS = 12;

    public ExobladeItem(Tier tier, Properties properties) {
        super(tier, properties);
    }

    @Override
    public boolean onEntitySwing(ItemStack stack, LivingEntity entity, InteractionHand hand) {
        if (entity instanceof ServerPlayer player && hand == InteractionHand.MAIN_HAND) {
            ExobladeState state = player.getData(Palus.EXOBLADE_STATE);
            boolean buffed = state.buffTicks > 0;
            state.buffTicks = 0;

            HandAnchor.Anchor anchor = HandAnchor.resolve(player, hand);
            float slashLength = buffed ? 5.4F : 3.5F;
            long seed = player.getRandom().nextLong();
            ServerVfxSpawner.spawnSlash(player.serverLevel(), anchor.position(), anchor.forward(), slashLength, buffed ? 18 : 13, seed);

            if (buffed) {
                Vec3 center = anchor.position().add(anchor.forward().scale(2.4D));
                ServerVfxSpawner.spawnImpact(player.serverLevel(), center, anchor.forward(), seed ^ 0x9E3779B97F4A7C15L);
                damageNearby(player.serverLevel(), player, center, 4.0D, 14.0F);
            } else {
                fireHomingSpread(player, anchor);
            }
        }
        return super.onEntitySwing(stack, entity, hand);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (player instanceof ServerPlayer serverPlayer) {
            ExobladeState state = serverPlayer.getData(Palus.EXOBLADE_STATE);
            if (state.dashTicks <= 0 && !serverPlayer.getCooldowns().isOnCooldown(this)) {
                state.dashTicks = DASH_TICKS;
                state.bounced = false;
                Vec3 look = serverPlayer.getLookAngle().normalize();
                serverPlayer.setDeltaMovement(look.scale(2.25D));
                serverPlayer.hurtMarked = true;
                serverPlayer.getCooldowns().addCooldown(this, DASH_COOLDOWN);
            }
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
    }

    @Override
    public void inventoryTick(ItemStack stack, Level level, Entity entity, int slotId, boolean isSelected) {
        super.inventoryTick(stack, level, entity, slotId, isSelected);
        if (!(entity instanceof ServerPlayer player)) {
            return;
        }

        ExobladeState state = player.getData(Palus.EXOBLADE_STATE);
        if (!isSelected) {
            state.tick();
            return;
        }

        if (state.dashTicks > 0 && !state.bounced) {
            Vec3 look = player.getLookAngle().normalize();
            player.setDeltaMovement(look.scale(1.65D));
            player.hurtMarked = true;
            List<LivingEntity> hits = level.getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(1.2D), target -> target != player && target.isAlive() && !target.isSpectator());
            if (!hits.isEmpty()) {
                LivingEntity target = hits.getFirst();
                state.bounced = true;
                state.dashTicks = 0;
                state.buffTicks = BUFF_WINDOW_TICKS;
                player.setDeltaMovement(look.scale(-0.72D).add(0.0D, 0.22D, 0.0D));
                player.hurtMarked = true;

                Vec3 targetCenter = target.position().add(0.0D, target.getBbHeight() * 0.55D, 0.0D);
                target.hurt(player.damageSources().playerAttack(player), 12.0F);
                for (int i = 0; i < 5; i++) {
                    double angle = (i / 5.0D) * Math.PI * 2.0D;
                    Vec3 direction = new Vec3(Math.cos(angle), 0.18D, Math.sin(angle)).normalize();
                    ServerVfxSpawner.spawnLongSlash(player.serverLevel(), targetCenter, direction, 4.5F, player.getRandom().nextLong());
                }
            }
        }
        state.tick();
    }

    private void fireHomingSpread(ServerPlayer player, HandAnchor.Anchor anchor) {
        ServerLevel level = player.serverLevel();
        for (int i = 0; i < 4; i++) {
            float yawOffset = (i - 1.5F) * 8.5F;
            HomingBoltEntity bolt = new HomingBoltEntity(level, player, 0, 3.5F);
            bolt.setPos(anchor.position());
            bolt.shootFromRotation(player, player.getXRot(), player.getYRot() + yawOffset, 0.0F, 1.85F, 0.3F);
            level.addFreshEntity(bolt);
        }
    }

    private void damageNearby(ServerLevel level, ServerPlayer player, Vec3 center, double radius, float damage) {
        AABB box = new AABB(center, center).inflate(radius);
        for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class, box, target -> target != player && target.isAlive() && !target.isSpectator())) {
            target.hurt(player.damageSources().playerAttack(player), damage);
        }
    }
}
