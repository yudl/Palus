package com.garous.palus.item;

import com.garous.palus.entity.HomingBoltEntity;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

public class SpectrumBowItem extends BowItem {
    public SpectrumBowItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        player.startUsingItem(hand);
        return InteractionResultHolder.consume(stack);
    }

    @Override
    public int getUseDuration(ItemStack stack, LivingEntity entity) {
        return 72000;
    }

    @Override
    public void onUseTick(Level level, LivingEntity shooter, ItemStack stack, int remainingUseDuration) {
        int usedTicks = getUseDuration(stack, shooter) - remainingUseDuration;
        if (!(level instanceof ServerLevel serverLevel) || usedTicks <= 0 || usedTicks % 3 != 0) {
            return;
        }

        HomingBoltEntity bolt = new HomingBoltEntity(level, shooter, 1, 6.0F);
        bolt.setPos(shooter.getEyePosition().add(shooter.getLookAngle().scale(0.75D)));
        bolt.shootFromRotation(shooter, shooter.getXRot(), shooter.getYRot(), 0.0F, 3.0F, 0.4F);
        serverLevel.addFreshEntity(bolt);
        level.playSound(null, shooter.getX(), shooter.getY(), shooter.getZ(), SoundEvents.ARROW_SHOOT, SoundSource.PLAYERS, 0.45F, 1.65F);
    }
}
