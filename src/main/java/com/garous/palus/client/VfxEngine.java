package com.garous.palus.client;

import com.garous.palus.Palus;
import com.garous.palus.client.camera.CameraShakeManager;
import com.garous.palus.client.vfx.ImpactBurstVfx;
import com.garous.palus.client.vfx.FlameStreamVfx;
import com.garous.palus.client.vfx.GreenSlashVfx;
import com.garous.palus.client.vfx.LodestoneSparkVfx;
import com.garous.palus.client.vfx.ProjectileVfx;
import com.garous.palus.client.vfx.RainbowProjectileVfx;
import com.garous.palus.client.vfx.SlashVfx;
import com.garous.palus.client.vfx.SparkBurstVfx;
import com.garous.palus.client.vfx.SparkTrailVfx;
import com.garous.palus.client.vfx.TwinkleBeamVfx;
import com.garous.palus.client.vfx.VfxInstance;
import com.garous.palus.network.PalusPayloads.SpawnVfxPayload;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.concurrent.ConcurrentLinkedQueue;

public final class VfxEngine {
    private static final int MAX_ACTIVE = 160;
    private static final List<VfxInstance> ACTIVE = new ArrayList<>();
    private static final ConcurrentLinkedQueue<VfxInstance> SPAWN_QUEUE = new ConcurrentLinkedQueue<>();
    private static boolean debug;

    private VfxEngine() {
    }

    public static void spawn(SpawnVfxPayload payload) {
        Vec3 origin = new Vec3(payload.x(), payload.y(), payload.z());
        Vector3f direction = new Vector3f(payload.dirX(), payload.dirY(), payload.dirZ());
        if (direction.lengthSquared() < 0.0001F) {
            direction.set(0.0F, 0.0F, -1.0F);
        }
        direction.normalize();

        VfxInstance instance = switch (payload.kind()) {
            case SLASH -> {
                CameraShakeManager.add(0.08F, 2.0F, 6);
                yield new SlashVfx(origin, direction, payload.roll(), payload.length(), payload.lifetime(), payload.seed());
            }
            case LONG_SLASH -> {
                CameraShakeManager.add(0.10F, 2.2F, 7);
                yield new SlashVfx(origin, direction, payload.roll() + 1.5708F, payload.length(), payload.lifetime(), payload.seed());
            }
            case PROJECTILE -> {
                yield new ProjectileVfx(origin, direction, payload.lifetime(), payload.seed());
            }
            case RAINBOW_PROJECTILE -> new RainbowProjectileVfx(origin, direction, payload.lifetime(), payload.seed());
            case IMPACT -> {
                CameraShakeManager.add(0.19F, 3.4F, 8);
                yield new ImpactBurstVfx(origin, direction, payload.length(), payload.lifetime(), payload.seed());
            }
            case FLAME_STREAM -> new FlameStreamVfx(origin, direction, payload.length(), payload.lifetime(), payload.seed());
            case SPARK_TRAIL -> new SparkTrailVfx(origin, direction, payload.lifetime(), payload.seed());
            case SPARK_BURST -> new SparkBurstVfx(origin, direction, payload.lifetime(), payload.seed());
            case TWINKLE_TRAIL -> new TwinkleBeamVfx(origin, direction, payload.length(), payload.lifetime(), payload.seed(), false);
            case TWINKLE_HEAD -> new TwinkleBeamVfx(origin, direction, payload.length(), payload.lifetime(), payload.seed(), true);
            case GREEN_SLASH -> new GreenSlashVfx(origin, direction, payload.roll(), payload.length(), payload.lifetime(), payload.seed(), false);
            case GREEN_SLASH_PROJECTILE -> new GreenSlashVfx(origin, direction, payload.roll(), payload.length(), payload.lifetime(), payload.seed(), true);
            case GREEN_SLASH_IMPACT -> new GreenSlashVfx(origin, direction, payload.roll() + 1.5708F, payload.length(), payload.lifetime(), payload.seed(), false);
        };

        if (ACTIVE.size() + SPAWN_QUEUE.size() < MAX_ACTIVE) {
            SPAWN_QUEUE.add(instance);
        } else {
            Palus.LOGGER.debug("Skipped Palus VFX because the frame budget is full");
        }
    }

    public static void tick() {
        ACTIVE.addAll(SPAWN_QUEUE);
        SPAWN_QUEUE.clear();
        SparkTrailVfx.tickTrails();
        TwinkleBeamVfx.tickTrails();
        GreenSlashVfx.tickProjectiles();

        Iterator<VfxInstance> iterator = ACTIVE.iterator();
        while (iterator.hasNext()) {
            VfxInstance instance = iterator.next();
            if (!instance.tick()) {
                iterator.remove();
            }
        }
    }

    public static void render(PoseStack poseStack, Camera camera, float partialTick) {
        if (ACTIVE.isEmpty() && !SparkTrailVfx.hasTrails() && !TwinkleBeamVfx.hasTrails() && !GreenSlashVfx.hasProjectiles()) {
            return;
        }

        Minecraft minecraft = Minecraft.getInstance();
        MultiBufferSource.BufferSource buffer = minecraft.renderBuffers().bufferSource();
        Vec3 cameraPos = camera.getPosition();
        SparkTrailVfx.renderTrails(poseStack, buffer, cameraPos, partialTick);
        TwinkleBeamVfx.renderTrails(poseStack, buffer, cameraPos, partialTick);
        GreenSlashVfx.renderProjectiles(poseStack, buffer, cameraPos, partialTick);
        for (VfxInstance instance : ACTIVE) {
            instance.render(poseStack, buffer, cameraPos, partialTick, debug);
        }
        buffer.endBatch(ModRenderTypes.FLAME_NOISE);
        buffer.endBatch(ModRenderTypes.GREEN_SLASH_SPRITE);
        buffer.endBatch(ModRenderTypes.TWINKLE);
        buffer.endBatch(ModRenderTypes.SPARKLE);
        buffer.endBatch(ModRenderTypes.ADDITIVE);
    }

    public static void toggleDebug() {
        debug = !debug;
        Minecraft.getInstance().gui.getChat().addMessage(net.minecraft.network.chat.Component.translatable(debug ? "message.palus.debug_on" : "message.palus.debug_off"));
    }

    public static boolean debug() {
        return debug;
    }
}
