package com.garous.palus.network;

import com.garous.palus.client.renderer.vfx.SlashVfx;
import com.garous.palus.client.VfxManager;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import org.joml.Quaternionf;

/**
 * Payload for spawning a slash VFX on clients.
 * Server-authoritative: server spawns the VFX and notifies all clients.
 */
public record SpawnSlashPayload(
    Vec3 origin,
    Quaternionf orientation,
    int colorCore,
    int colorGlow,
    float length,
    float lifetime,
    int ownerId,
    ResourceLocation vfxTypeId
) implements CustomPacketPayload {
    
    public static final Type<SpawnSlashPayload> TYPE = new Type<>(
        ResourceLocation.fromNamespaceAndPath("palus", "spawn_slash")
    );
    
    public static final StreamCodec<RegistryFriendlyByteBuf, SpawnSlashPayload> STREAM_CODEC =
        StreamCodec.composite(
            Vec3.STREAM_CODEC,
            SpawnSlashPayload::origin,
            Quaternionf.STREAM_CODEC,
            SpawnSlashPayload::orientation,
            ByteBufCodecs.VAR_INT,
            SpawnSlashPayload::colorCore,
            ByteBufCodecs.VAR_INT,
            SpawnSlashPayload::colorGlow,
            ByteBufCodecs.FLOAT,
            SpawnSlashPayload::length,
            ByteBufCodecs.FLOAT,
            SpawnSlashPayload::lifetime,
            ByteBufCodecs.VAR_INT,
            SpawnSlashPayload::ownerId,
            ResourceLocation.STREAM_CODEC,
            SpawnSlashPayload::vfxTypeId,
            SpawnSlashPayload::new
        );
    
    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
    
    @OnlyIn(Dist.CLIENT)
    public void handle(IPayloadContext context) {
        context.enqueueWork(() -> {
            // Spawn the slash VFX on client
            Entity owner = context.player().level().getEntity(ownerId);
            
            SlashVfx slash = new SlashVfx(
                origin,
                orientation,
                colorCore,
                colorGlow,
                length,
                lifetime,
                owner
            );
            
            VfxManager.addVfx(slash);
        });
    }
}
