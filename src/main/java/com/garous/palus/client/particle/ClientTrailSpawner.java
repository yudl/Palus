package com.garous.palus.client.particle;

import com.garous.palus.Palus;
import com.garous.palus.client.vfx.TwinkleBeamVfx;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;

/**
 * Helper invoked from the client tick of projectile entities to spawn smooth,
 * high-density trail particles. The key trick: between the previous server tick
 * position and the current one, we spawn N evenly-spaced samples. Once spawned,
 * Minecraft's per-frame particle interpolation (Mth.lerp(partialTick, xo, x))
 * makes the resulting trail look continuous at any framerate.
 */
public final class ClientTrailSpawner {
    private ClientTrailSpawner() {
    }

    /**
     * Spawns the trail used by the Wand of Twinkle.
     *
     * @param previous   the projectile position at the start of the tick
     * @param current    the projectile position at the end of the tick
     * @param direction  the projectile's forward direction (normalised)
     */
    public static void spawnTwinkleTrail(long trailKey, Vec3 previous, Vec3 current, Vec3 direction) {
        TwinkleBeamVfx.addClientTrail(trailKey, previous, current, direction);
        TwinkleBeamVfx.addClientHead(trailKey, current.add(direction.scale(0.10D)), direction);
    }

    /**
     * Spawns the trail used by the Wand of Sparking (smaller, faster, hotter).
     */
    public static void spawnSparkTrail(Vec3 previous, Vec3 current, Vec3 direction) {
        Minecraft minecraft = Minecraft.getInstance();
        ClientLevel level = minecraft.level;
        if (level == null) {
            return;
        }
        RandomSource random = level.random;

        double distance = previous.distanceTo(current);
        int samples = Mth.clamp((int) Math.ceil(distance / 0.08D), 4, 18);

        double dx = direction.x;
        double dy = direction.y;
        double dz = direction.z;

        for (int i = 0; i < samples; i++) {
            double alpha = (i + 0.5D) / samples;
            Vec3 sample = previous.lerp(current, alpha);

            // Tiny head sparkle on every sub-step.
            level.addParticle(
                    (ParticleOptions) Palus.TWINKLE_HEAD_PARTICLE.get(),
                    sample.x, sample.y, sample.z,
                    dx * 0.004D, dy * 0.004D, dz * 0.004D
            );

            if (random.nextFloat() < 0.55F) {
                double jx = (random.nextDouble() - 0.5D) * 0.08D;
                double jy = (random.nextDouble() - 0.5D) * 0.08D;
                double jz = (random.nextDouble() - 0.5D) * 0.08D;
                level.addParticle(
                        (ParticleOptions) Palus.TWINKLE_STAR_PARTICLE.get(),
                        sample.x + jx * 0.25D,
                        sample.y + jy * 0.25D,
                        sample.z + jz * 0.25D,
                        jx * 0.008D, jy * 0.008D, jz * 0.008D
                );
            }
        }
    }
}
