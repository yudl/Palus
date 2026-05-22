package com.garous.palus.network;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * Payload for triggering camera shake on clients.
 */
public record TriggerCameraShakePayload(
    String presetId,
    float amplitudeScale,
    float duration
) implements CustomPacketPayload {
    
    public static final Type<TriggerCameraShakePayload> TYPE = new Type<>(
        ResourceLocation.fromNamespaceAndPath("palus", "camera_shake")
    );
    
    public static final StreamCodec<RegistryFriendlyByteBuf, TriggerCameraShakePayload> STREAM_CODEC =
        StreamCodec.composite(
            ByteBufCodecs.UTF8_STRING,
            TriggerCameraShakePayload::presetId,
            ByteBufCodecs.FLOAT,
            TriggerCameraShakePayload::amplitudeScale,
            ByteBufCodecs.FLOAT,
            TriggerCameraShakePayload::duration,
            TriggerCameraShakePayload::new
        );
    
    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
    
    @OnlyIn(Dist.CLIENT)
    public void handle(IPayloadContext context) {
        // Camera shake handling - will be implemented in Phase 3
        context.enqueueWork(() -> {
            // TODO: Trigger camera shake via CameraShakeManager
        });
    }
}
