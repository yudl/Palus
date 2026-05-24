package com.garous.palus.vfx;

import com.garous.palus.network.PalusPayloads.SpawnVfxPayload;
import com.garous.palus.network.PalusPayloads.VfxKind;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;

public final class ServerVfxSpawner {
    private static final double RANGE = 96.0D;

    private ServerVfxSpawner() {
    }

    public static void spawnSlash(ServerLevel level, Vec3 origin, Vec3 forward, float length, int lifetime, long seed) {
        sendNear(level, new SpawnVfxPayload(VfxKind.SLASH, origin.x, origin.y, origin.z, (float) forward.x, (float) forward.y, (float) forward.z, 0.0F, length, lifetime, seed));
    }

    public static void spawnLongSlash(ServerLevel level, Vec3 origin, Vec3 forward, float length, long seed) {
        sendNear(level, new SpawnVfxPayload(VfxKind.LONG_SLASH, origin.x, origin.y, origin.z, (float) forward.x, (float) forward.y, (float) forward.z, 0.0F, length, 18, seed));
    }

    public static void spawnProjectile(ServerLevel level, Vec3 origin, Vec3 forward, long seed) {
        sendNear(level, new SpawnVfxPayload(VfxKind.PROJECTILE, origin.x, origin.y, origin.z, (float) forward.x, (float) forward.y, (float) forward.z, 0.0F, 0.8F, 10, seed));
    }

    public static void spawnRainbowProjectile(ServerLevel level, Vec3 origin, Vec3 forward, long seed) {
        sendNear(level, new SpawnVfxPayload(VfxKind.RAINBOW_PROJECTILE, origin.x, origin.y, origin.z, (float) forward.x, (float) forward.y, (float) forward.z, 0.0F, 0.85F, 10, seed));
    }

    public static void spawnImpact(ServerLevel level, Vec3 origin, Vec3 normal, long seed) {
        sendNear(level, new SpawnVfxPayload(VfxKind.IMPACT, origin.x, origin.y, origin.z, (float) normal.x, (float) normal.y, (float) normal.z, 0.0F, 2.0F, 16, seed));
    }

    public static void spawnFlameStream(ServerLevel level, Vec3 origin, Vec3 forward, float length, long seed) {
        sendNear(level, new SpawnVfxPayload(VfxKind.FLAME_STREAM, origin.x, origin.y, origin.z, (float) forward.x, (float) forward.y, (float) forward.z, 0.0F, length, 18, seed));
    }

    public static void spawnSparkTrail(ServerLevel level, Vec3 origin, Vec3 forward, long trailKey) {
        sendNear(level, new SpawnVfxPayload(VfxKind.SPARK_TRAIL, origin.x, origin.y, origin.z, (float) forward.x, (float) forward.y, (float) forward.z, 0.0F, 1.0F, 30, trailKey));
    }

    public static void spawnSparkBurst(ServerLevel level, Vec3 origin, Vec3 forward, long seed) {
        sendNear(level, new SpawnVfxPayload(VfxKind.SPARK_BURST, origin.x, origin.y, origin.z, (float) forward.x, (float) forward.y, (float) forward.z, 0.0F, 2.0F, 22, seed));
    }

    public static void spawnTwinkleTrail(ServerLevel level, Vec3 origin, Vec3 forward, long seed) {
        sendNear(level, new SpawnVfxPayload(VfxKind.TWINKLE_TRAIL, origin.x, origin.y, origin.z, (float) forward.x, (float) forward.y, (float) forward.z, 0.0F, 0.58F, 14, seed));
    }

    public static void spawnTwinkleHead(ServerLevel level, Vec3 origin, Vec3 forward, long seed) {
        sendNear(level, new SpawnVfxPayload(VfxKind.TWINKLE_HEAD, origin.x, origin.y, origin.z, (float) forward.x, (float) forward.y, (float) forward.z, 0.0F, 0.52F, 3, seed));
    }

    public static void spawnGreenSlash(ServerLevel level, Vec3 origin, Vec3 forward, float length, long seed) {
        sendNear(level, new SpawnVfxPayload(VfxKind.GREEN_SLASH, origin.x, origin.y, origin.z, (float) forward.x, (float) forward.y, (float) forward.z, 0.0F, length, 13, seed));
    }

    public static void spawnGreenSlashProjectile(ServerLevel level, Vec3 origin, Vec3 forward, long seed) {
        sendNear(level, new SpawnVfxPayload(VfxKind.GREEN_SLASH_PROJECTILE, origin.x, origin.y, origin.z, (float) forward.x, (float) forward.y, (float) forward.z, 0.0F, 1.45F, 1, seed));
    }

    public static void spawnGreenSlashImpact(ServerLevel level, Vec3 origin, Vec3 forward, long seed) {
        sendNear(level, new SpawnVfxPayload(VfxKind.GREEN_SLASH_IMPACT, origin.x, origin.y, origin.z, (float) forward.x, (float) forward.y, (float) forward.z, 0.0F, 1.20F, 12, seed));
    }

    private static void sendNear(ServerLevel level, SpawnVfxPayload payload) {
        PacketDistributor.sendToPlayersNear(level, null, payload.x(), payload.y(), payload.z(), RANGE, payload);
    }
}
