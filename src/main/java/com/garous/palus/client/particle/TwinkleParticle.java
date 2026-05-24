package com.garous.palus.client.particle;

import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.particle.TextureSheetParticle;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

import java.awt.Color;

/**
 * Particle used for the Wand of Twinkle / Wand of Sparking trails.
 * <p>
 * Three visual modes:
 *  - HEAD: the bright lightning-bolt sparkle at the projectile head.
 *  - STAR: a small 4-pointed sparkle that fades out (screenshot reference).
 *  - SQUARE: a tiny tumbling square (the rotating purple confetti in the reference).
 */
public class TwinkleParticle extends TextureSheetParticle {
    public enum Mode {
        HEAD,
        STAR,
        SQUARE
    }

    private final SpriteSet sprites;
    private final Mode mode;
    private final float hue;
    private final float spin;
    private final float baseSize;
    private Vec3 cachedDirection;

    protected TwinkleParticle(ClientLevel level, double x, double y, double z, double xd, double yd, double zd, SpriteSet sprites, Mode mode) {
        super(level, x, y, z, xd, yd, zd);
        this.sprites = sprites;
        this.mode = mode;
        this.hasPhysics = false;
        this.gravity = 0.0F;

        switch (mode) {
            case HEAD -> {
                this.friction = 0.70F;
                this.lifetime = 10 + random.nextInt(4);
                this.baseSize = 0.22F + random.nextFloat() * 0.07F;
            }
            case STAR -> {
                this.friction = 0.88F;
                this.lifetime = 16 + random.nextInt(10);
                this.baseSize = 0.085F + random.nextFloat() * 0.060F;
            }
            case SQUARE -> {
                this.friction = 0.92F;
                this.lifetime = 22 + random.nextInt(14);
                this.baseSize = 0.055F + random.nextFloat() * 0.045F;
            }
            default -> {
                this.friction = 0.85F;
                this.lifetime = 18;
                this.baseSize = 0.10F;
            }
        }
        this.quadSize = this.baseSize;

        this.hue = random.nextFloat();
        this.spin = (random.nextFloat() - 0.5F) * (mode == Mode.SQUARE ? 0.45F : 0.12F);

        // Tiny jitter so trail particles don't sit on a perfect line.
        double jitter = mode == Mode.HEAD ? 0.004D : 0.020D;
        this.xd = xd + (random.nextDouble() - 0.5D) * jitter;
        this.yd = yd + (random.nextDouble() - 0.5D) * jitter;
        this.zd = zd + (random.nextDouble() - 0.5D) * jitter;
        this.cachedDirection = new Vec3(this.xd, this.yd, this.zd);
        if (this.cachedDirection.lengthSqr() < 0.0001D) {
            this.cachedDirection = new Vec3(0.0D, 1.0D, 0.0D);
        } else {
            this.cachedDirection = this.cachedDirection.normalize();
        }
        this.oRoll = this.roll = random.nextFloat() * Mth.TWO_PI;
        setSpriteFromAge(sprites);
        applyColor(0.0F);
    }

    @Override
    public void tick() {
        super.tick();
        Vec3 direction = new Vec3(xd, yd, zd);
        if (direction.lengthSqr() > 0.0001D) {
            cachedDirection = direction.normalize();
        }
        this.oRoll = this.roll;
        this.roll += this.spin;
        setSpriteFromAge(sprites);
        applyColor(age / (float) Math.max(1, lifetime));
    }

    @Override
    public void render(VertexConsumer consumer, Camera camera, float partialTick) {
        switch (mode) {
            case HEAD -> {
                // Bright cross + soft bloom quad to read like the lightning-bolt head.
                super.render(consumer, camera, partialTick);
                renderSparkBeam(consumer, camera, partialTick, 0.36F, quadSize * 0.55F, 0.0F);
                renderSparkBeam(consumer, camera, partialTick, 0.36F, quadSize * 0.55F, Mth.HALF_PI);
            }
            case STAR -> {
                // Render a 4-pointed sparkle - two crossed beams, no central quad.
                float length = 0.32F + (1.0F - Mth.clamp((age + partialTick) / (float) lifetime, 0.0F, 1.0F)) * 0.12F;
                renderSparkBeam(consumer, camera, partialTick, length, quadSize * 0.40F, 0.0F);
                renderSparkBeam(consumer, camera, partialTick, length, quadSize * 0.40F, Mth.HALF_PI);
            }
            case SQUARE -> {
                // Render a tumbling textured quad (the purple confetti squares).
                super.render(consumer, camera, partialTick);
            }
        }
    }

    @Override
    public ParticleRenderType getRenderType() {
        return ParticleRenderType.PARTICLE_SHEET_TRANSLUCENT;
    }

    @Override
    protected int getLightColor(float partialTick) {
        return 15728880; // Full bright so the sparkles glow at night.
    }

    @Override
    public float getQuadSize(float scaleFactor) {
        float progress = Mth.clamp((age + scaleFactor) / (float) lifetime, 0.0F, 1.0F);
        float fadeIn = Mth.clamp(progress * 5.0F, 0.0F, 1.0F);
        float bloom = mode == Mode.HEAD ? 1.0F + (1.0F - progress) * 0.65F : 1.0F;
        float shrink = mode == Mode.SQUARE ? 1.0F - progress * 0.20F : 1.0F - progress * 0.40F;
        return baseSize * bloom * fadeIn * shrink;
    }

    private void applyColor(float progress) {
        float eased = progress * progress * (3.0F - 2.0F * progress);
        float sat;
        float fadeMul;
        switch (mode) {
            case HEAD -> {
                sat = 0.35F;
                fadeMul = 0.98F;
            }
            case STAR -> {
                sat = 0.55F;
                fadeMul = 0.85F;
            }
            case SQUARE -> {
                sat = 0.62F;
                fadeMul = 0.78F;
            }
            default -> {
                sat = 0.5F;
                fadeMul = 0.8F;
            }
        }
        int rgb = Color.HSBtoRGB((hue + eased * 0.16F) % 1.0F, sat, 1.0F);
        this.rCol = ((rgb >> 16) & 255) / 255.0F;
        this.gCol = ((rgb >> 8) & 255) / 255.0F;
        this.bCol = (rgb & 255) / 255.0F;
        this.alpha = fadeMul * (1.0F - eased);
    }

    private void renderSparkBeam(VertexConsumer consumer, Camera camera, float partialTick, float length, float width, float roll) {
        Vec3 cameraPos = camera.getPosition();
        Vec3 pos = new Vec3(
                Mth.lerp(partialTick, xo, x) - cameraPos.x,
                Mth.lerp(partialTick, yo, y) - cameraPos.y,
                Mth.lerp(partialTick, zo, z) - cameraPos.z
        );
        Vec3 offset = cachedDirection.scale(length);
        Vec3 from = pos.subtract(offset.scale(0.65D));
        Vec3 to = pos.add(offset.scale(1.35D));
        Vec3 beam = to.subtract(from);
        if (beam.lengthSqr() < 0.0001D) {
            return;
        }

        Vec3 view = pos.scale(-1.0D);
        if (view.lengthSqr() < 0.0001D) {
            view = new Vec3(0.0D, 0.0D, 1.0D);
        }
        Vec3 side = beam.cross(view);
        if (side.lengthSqr() < 0.0001D) {
            side = beam.cross(new Vec3(0.0D, 1.0D, 0.0D));
        }
        if (side.lengthSqr() < 0.0001D) {
            side = new Vec3(1.0D, 0.0D, 0.0D);
        }
        side = side.normalize();
        if (roll != 0.0F) {
            Vec3 normal = beam.normalize();
            Vec3 other = normal.cross(side).normalize();
            side = side.scale(Mth.cos(roll)).add(other.scale(Mth.sin(roll))).normalize();
        }

        Vec3 half = side.scale(width);
        int light = getLightColor(partialTick);
        int alphaByte = Mth.clamp((int) (alpha * 255.0F), 0, 255);
        int red = Mth.clamp((int) (rCol * 255.0F), 0, 255);
        int green = Mth.clamp((int) (gCol * 255.0F), 0, 255);
        int blue = Mth.clamp((int) (bCol * 255.0F), 0, 255);
        vertex(consumer, from.subtract(half), getU0(), getV1(), red, green, blue, 0, light);
        vertex(consumer, from.add(half), getU0(), getV0(), red, green, blue, alphaByte, light);
        vertex(consumer, to.add(half), getU1(), getV0(), red, green, blue, alphaByte, light);
        vertex(consumer, to.subtract(half), getU1(), getV1(), red, green, blue, 0, light);
    }

    private static void vertex(VertexConsumer consumer, Vec3 pos, float u, float v, int r, int g, int b, int a, int light) {
        consumer.addVertex((float) pos.x, (float) pos.y, (float) pos.z)
                .setUv(u, v)
                .setColor(r, g, b, a)
                .setLight(light);
    }

    public static final class TrailProvider implements ParticleProvider<SimpleParticleType> {
        private final SpriteSet sprites;

        public TrailProvider(SpriteSet sprites) {
            this.sprites = sprites;
        }

        @Override
        public TwinkleParticle createParticle(SimpleParticleType type, ClientLevel level, double x, double y, double z, double xd, double yd, double zd) {
            // Mode is alternated by the spawner via the dedicated providers below; default to star here.
            return new TwinkleParticle(level, x, y, z, xd, yd, zd, sprites, Mode.STAR);
        }
    }

    public static final class HeadProvider implements ParticleProvider<SimpleParticleType> {
        private final SpriteSet sprites;

        public HeadProvider(SpriteSet sprites) {
            this.sprites = sprites;
        }

        @Override
        public TwinkleParticle createParticle(SimpleParticleType type, ClientLevel level, double x, double y, double z, double xd, double yd, double zd) {
            return new TwinkleParticle(level, x, y, z, xd, yd, zd, sprites, Mode.HEAD);
        }
    }

    public static final class StarProvider implements ParticleProvider<SimpleParticleType> {
        private final SpriteSet sprites;

        public StarProvider(SpriteSet sprites) {
            this.sprites = sprites;
        }

        @Override
        public TwinkleParticle createParticle(SimpleParticleType type, ClientLevel level, double x, double y, double z, double xd, double yd, double zd) {
            return new TwinkleParticle(level, x, y, z, xd, yd, zd, sprites, Mode.STAR);
        }
    }

    public static final class SquareProvider implements ParticleProvider<SimpleParticleType> {
        private final SpriteSet sprites;

        public SquareProvider(SpriteSet sprites) {
            this.sprites = sprites;
        }

        @Override
        public TwinkleParticle createParticle(SimpleParticleType type, ClientLevel level, double x, double y, double z, double xd, double yd, double zd) {
            return new TwinkleParticle(level, x, y, z, xd, yd, zd, sprites, Mode.SQUARE);
        }
    }
}
