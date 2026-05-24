package com.garous.palus.item;

import com.garous.palus.vfx.HandAnchor;
import com.garous.palus.vfx.ServerVfxSpawner;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

public class VfxTesterItem extends Item {
    public VfxTesterItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (player instanceof ServerPlayer serverPlayer) {
            HandAnchor.Anchor anchor = HandAnchor.resolve(serverPlayer, hand);
            Vec3 forward = anchor.forward();
            ServerVfxSpawner.spawnSlash(serverPlayer.serverLevel(), anchor.position(), forward, 4.0F, 14, player.getRandom().nextLong());
            ServerVfxSpawner.spawnLongSlash(serverPlayer.serverLevel(), anchor.position().add(forward.scale(2.0D)), forward, 5.5F, player.getRandom().nextLong());
            ServerVfxSpawner.spawnImpact(serverPlayer.serverLevel(), anchor.position().add(forward.scale(3.0D)), forward, player.getRandom().nextLong());
            player.getCooldowns().addCooldown(this, 12);
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
    }
}
