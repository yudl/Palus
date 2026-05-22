package com.garous.palus.network;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * Payload for spawning an impact burst VFX.
 */
public record SpawnImpactPayload(
    Vec3 position,
    Vec3 normal,
    float intensity,
    ResourceLocation vfxTypeId
) implements CustomPacketPayload {
    
    public static final Type<SpawnImpactPayload> TYPE = new Type<>(
        ResourceLocation.fromNamespaceAndPath("palus", "spawn_impact")
    );
    
    public static final StreamCodec<RegistryFriendlyByteBuf, SpawnImpactPayload> STREAM_CODEC =
        StreamCodec.composite(
            Vec3.STREAM_CODEC,
            SpawnImpactPayload::position,
            Vec3.STREAM_CODEC,
            SpawnImpactPayload::normal,
            ByteBufCodecs.FLOAT,
            SpawnImpactPayload::intensity,
            ResourceLocation.STREAM_CODEC,
            SpawnImpactPayload::vfxTypeId,
            SpawnImpactPayload::new
        );
    
    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
    
    @OnlyIn(Dist.CLIENT)
    public void handle(IPayloadContext context) {
        // Impact VFX handling - will be implemented in Phase 4
        context.enqueueWork(() -> {
            // TODO: Spawn impact burst VFX
        });
    }
}
