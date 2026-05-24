package com.garous.palus.client;

import com.garous.palus.Palus;
import com.garous.palus.client.particle.TwinkleParticle;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.renderer.entity.NoopRenderer;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterParticleProvidersEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import org.lwjgl.glfw.GLFW;

@SuppressWarnings("removal")
@EventBusSubscriber(modid = Palus.MODID, bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class ClientModEvents {
    public static final KeyMapping DEBUG_VFX = new KeyMapping(
            "key.palus.debug_vfx",
            InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_P,
            "key.categories.palus"
    );

    private ClientModEvents() {
    }

    @SubscribeEvent
    public static void registerKeys(RegisterKeyMappingsEvent event) {
        event.register(DEBUG_VFX);
    }

    @SubscribeEvent
    public static void registerEntityRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(Palus.HOMING_BOLT.get(), NoopRenderer::new);
        event.registerEntityRenderer(Palus.SPARK_PROJECTILE.get(), NoopRenderer::new);
        event.registerEntityRenderer(Palus.GREEN_SLASH_PROJECTILE.get(), NoopRenderer::new);
        event.registerEntityRenderer(Palus.TWINKLE_PROJECTILE.get(), NoopRenderer::new);
    }

    @SubscribeEvent
    public static void registerParticleProviders(RegisterParticleProvidersEvent event) {
        event.registerSpriteSet(Palus.TWINKLE_TRAIL_PARTICLE.get(), TwinkleParticle.TrailProvider::new);
        event.registerSpriteSet(Palus.TWINKLE_HEAD_PARTICLE.get(), TwinkleParticle.HeadProvider::new);
        event.registerSpriteSet(Palus.TWINKLE_STAR_PARTICLE.get(), TwinkleParticle.StarProvider::new);
        event.registerSpriteSet(Palus.TWINKLE_SQUARE_PARTICLE.get(), TwinkleParticle.SquareProvider::new);
    }
}
