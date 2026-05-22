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
 * Payload for spawning a projectile VFX on clients.
 */
public record SpawnProjectilePayload(
    Vec3 position,
    Vec3 targetPosition,
    int ownerId,
    int colorCore,
    int colorGlow,
    float size,
    ResourceLocation vfxTypeId
) implements CustomPacketPayload {
    
    public static final Type<SpawnProjectilePayload> TYPE = new Type<>(
        ResourceLocation.fromNamespaceAndPath("palus", "spawn_projectile")
    );
    
    public static final StreamCodec<RegistryFriendlyByteBuf, SpawnProjectilePayload> STREAM_CODEC =
        StreamCodec.composite(
            Vec3.STREAM_CODEC,
            SpawnProjectilePayload::position,
            Vec3.STREAM_CODEC,
            SpawnProjectilePayload::targetPosition,
            ByteBufCodecs.VAR_INT,
            SpawnProjectilePayload::ownerId,
            ByteBufCodecs.VAR_INT,
            SpawnProjectilePayload::colorCore,
            ByteBufCodecs.VAR_INT,
            SpawnProjectilePayload::colorGlow,
            ByteBufCodecs.FLOAT,
            SpawnProjectilePayload::size,
            ResourceLocation.STREAM_CODEC,
            SpawnProjectilePayload::vfxTypeId,
            SpawnProjectilePayload::new
        );
    
    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
    
    @OnlyIn(Dist.CLIENT)
    public void handle(IPayloadContext context) {
        // Projectile VFX handling - will be implemented in Phase 1
        context.enqueueWork(() -> {
            // TODO: Spawn projectile VFX
        });
    }
}
