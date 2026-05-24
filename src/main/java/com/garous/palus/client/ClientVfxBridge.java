package com.garous.palus.client;

import com.garous.palus.client.particle.ClientTrailSpawner;
import com.garous.palus.client.vfx.SparkTrailVfx;
import com.garous.palus.network.PalusPayloads.SpawnVfxPayload;
import net.minecraft.world.phys.Vec3;

public final class ClientVfxBridge {
    private ClientVfxBridge() {
    }

    public static void handle(SpawnVfxPayload payload) {
        VfxEngine.spawn(payload);
    }

    public static void sparkTrail(long trailKey, Vec3 previous, Vec3 current, Vec3 direction) {
        SparkTrailVfx.addClientTrail(trailKey, previous, current, direction);
    }

    public static void twinkleTrail(long trailKey, Vec3 previous, Vec3 current, Vec3 direction) {
        ClientTrailSpawner.spawnTwinkleTrail(trailKey, previous, current, direction);
    }
}
