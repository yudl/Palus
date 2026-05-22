package com.garous.palus.item;

import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.NotNull;

/**
 * Exoblade - A test sword that demonstrates the VFX engine.
 * 
 * Left-click: Spawns a mesh-based slash from weapon tip
 * Right-click: Fires a homing energy bolt
 * Right-click hold: Charge-up with sigil and vignette, releases stronger bolt
 */
public class ExobladeItem extends Item {
    
    public ExobladeItem() {
        super(new Properties()
            .stacksTo(1)
            .durability(1561)
            .fireResistant());
    }
    
    @Override
    public @NotNull UseAnim getUseAnimation(@NotNull ItemStack stack) {
        return UseAnim.BOW; // For charge-up animation
    }
    
    @Override
    public int getUseDuration(@NotNull ItemStack stack, LivingEntity entity) {
        return 72000; // Can charge indefinitely
    }
    
    @Override
    public @NotNull InteractionResultHolder<ItemStack> use(@NotNull Level level, @NotNull Player player, @NotNull InteractionHand hand) {
        if (hand == InteractionHand.MAIN_HAND && player.getItemInMainHand().getItem() == this) {
            // Start charging
            player.startUsingItem(hand);
            return InteractionResultHolder.consume(player.getItemInHand(hand));
        }
        return InteractionResultHolder.pass(player.getItemInHand(hand));
    }
    
    @Override
    public void onUseTick(Level level, LivingEntity livingEntity, ItemStack stack, int remainingUseDuration) {
        // Charge-up logic - will trigger VFX when released
        int chargeTicks = getUseDuration(stack, livingEntity) - remainingUseDuration;
        
        // At max charge (60 ticks = 3 seconds), auto-release
        if (chargeTicks >= 60) {
            livingEntity.releaseUsingItem();
        }
    }
    
    @Override
    public void releaseUsing(ItemStack stack, Level level, LivingEntity entity, int timeLeft) {
        int chargeTicks = getUseDuration(stack, entity) - timeLeft;
        
        if (entity instanceof Player player) {
            // Fire charged bolt
            // VFX will be spawned by client-side handler
            // Server handles damage and networking
            
            // Cooldown
            player.getCooldowns().addCooldown(this, 20);
        }
    }
}
