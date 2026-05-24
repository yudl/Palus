package com.garous.palus.client;

import com.garous.palus.Palus;
import com.garous.palus.client.camera.CameraShakeManager;
import com.garous.palus.client.sound.FlamethrowerLoopSound;
import com.garous.palus.network.PalusPayloads.FlamethrowerInputPayload;
import com.garous.palus.network.PalusPayloads.WandSparkInputPayload;
import com.garous.palus.network.PalusPayloads.WandTwinkleInputPayload;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.client.event.ViewportEvent;
import net.neoforged.neoforge.network.PacketDistributor;

@EventBusSubscriber(modid = Palus.MODID, value = Dist.CLIENT)
public final class ClientGameEvents {
    private static int flamethrowerPacketDelay;
    private static int wandPacketDelay;
    private static boolean wandWasDown;
    private static FlamethrowerLoopSound flamethrowerLoopSound;

    private ClientGameEvents() {
    }

    @SubscribeEvent
    public static void clientTick(ClientTickEvent.Post event) {
        while (ClientModEvents.DEBUG_VFX.consumeClick()) {
            VfxEngine.toggleDebug();
        }
        tickFlamethrowerInput();
        tickWandInput();
        VfxEngine.tick();
        CameraShakeManager.tick();
    }

    @SubscribeEvent
    public static void interactionKey(InputEvent.InteractionKeyMappingTriggered event) {
        Minecraft minecraft = Minecraft.getInstance();
        if (event.isAttack() && isHoldingTwinkleWand(minecraft.player)) {
            PacketDistributor.sendToServer(new WandTwinkleInputPayload());
            event.setSwingHand(false);
            event.setCanceled(true);
            return;
        }
        if (event.isAttack() && isHoldingSpecialLeftClickItem(minecraft.player)) {
            event.setSwingHand(false);
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void renderLevel(RenderLevelStageEvent event) {
        if (event.getStage() == RenderLevelStageEvent.Stage.AFTER_WEATHER) {
            VfxEngine.render(event.getPoseStack(), event.getCamera(), event.getPartialTick().getGameTimeDeltaPartialTick(false));
        }
    }

    @SubscribeEvent
    public static void cameraAngles(ViewportEvent.ComputeCameraAngles event) {
        CameraShakeManager.Offset offset = CameraShakeManager.sample((float) event.getPartialTick());
        event.setYaw(event.getYaw() + offset.yaw());
        event.setPitch(event.getPitch() + offset.pitch());
        event.setRoll(event.getRoll() + offset.roll());
    }

    private static void tickFlamethrowerInput() {
        Minecraft minecraft = Minecraft.getInstance();
        Player player = minecraft.player;
        if (player == null || minecraft.level == null || minecraft.screen != null || !isHoldingFlamethrower(player)) {
            flamethrowerPacketDelay = 0;
            return;
        }

        if (!minecraft.options.keyAttack.isDown()) {
            flamethrowerPacketDelay = 0;
            return;
        }

        if (flamethrowerPacketDelay-- <= 0) {
            PacketDistributor.sendToServer(new FlamethrowerInputPayload(InteractionHand.MAIN_HAND));
            ensureFlamethrowerSound(minecraft, player);
            flamethrowerPacketDelay = 1;
        }
    }

    private static void tickWandInput() {
        Minecraft minecraft = Minecraft.getInstance();
        Player player = minecraft.player;
        boolean down = player != null
                && minecraft.level != null
                && minecraft.screen == null
                && isHoldingWand(player)
                && minecraft.options.keyAttack.isDown();

        if (down) {
            if (wandPacketDelay-- <= 0) {
                PacketDistributor.sendToServer(new WandSparkInputPayload(true, true));
                wandPacketDelay = 0;
            }
        } else {
            wandPacketDelay = 0;
            if (wandWasDown) {
                PacketDistributor.sendToServer(new WandSparkInputPayload(false, false));
            }
        }
        wandWasDown = down;
    }

    private static void ensureFlamethrowerSound(Minecraft minecraft, Player player) {
        if (!(player instanceof LocalPlayer localPlayer)) {
            return;
        }
        if (flamethrowerLoopSound == null || !minecraft.getSoundManager().isActive(flamethrowerLoopSound)) {
            flamethrowerLoopSound = new FlamethrowerLoopSound(localPlayer);
            minecraft.getSoundManager().queueTickingSound(flamethrowerLoopSound);
        }
    }

    private static boolean isHoldingSpecialLeftClickItem(Player player) {
        return isHoldingFlamethrower(player) || isHoldingWand(player) || isHoldingTwinkleWand(player);
    }

    private static boolean isHoldingFlamethrower(Player player) {
        if (player == null) {
            return false;
        }
        ItemStack stack = player.getMainHandItem();
        return stack.is(Palus.FLAMETHROWER.get());
    }

    private static boolean isHoldingWand(Player player) {
        if (player == null) {
            return false;
        }
        ItemStack stack = player.getMainHandItem();
        return stack.is(Palus.WAND_OF_SPARKING.get());
    }

    private static boolean isHoldingTwinkleWand(Player player) {
        if (player == null) {
            return false;
        }
        ItemStack stack = player.getMainHandItem();
        return stack.is(Palus.WAND_OF_TWINKLE.get());
    }
}
