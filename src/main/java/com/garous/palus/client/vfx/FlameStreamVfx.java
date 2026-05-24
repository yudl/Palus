package com.garous.palus.client.vfx;

import com.garous.palus.client.ModRenderTypes;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Vector2f;
import org.joml.Vector3f;

import java.util.Random;

public class FlameStreamVfx extends VfxInstance {
    private static final int PUFF_COUNT = 22;
    private static final int LAYERS_PER_PUFF = 3;
    private final Puff[] puffs = new Puff[PUFF_COUNT];
    private final Vec3 forward;
    private final float reach;
    private final Random random;

    public FlameStreamVfx(Vec3 origin, Vector3f direction, float reach, int lifetime, long seed) {
        super(origin, lifetime);
        this.random = new Random(seed);
        this.reach = Math.max(0.45F, reach);
        Vec3 forward = new Vec3(direction.x, direction.y, direction.z);
        if (forward.lengthSqr() < 0.0001D) {
            forward = new Vec3(0.0D, 0.0D, -1.0D);
        }
        this.forward = forward.normalize();

        Vec3 up = Math.abs(this.forward.y) > 0.94D ? new Vec3(1.0D, 0.0D, 0.0D) : new Vec3(0.0D, 1.0D, 0.0D);
        Vec3 right = this.forward.cross(up).normalize();
        Vec3 localUp = right.cross(this.forward).normalize();

        for (int i = 0; i < puffs.length; i++) {
            float along = (i + random.nextFloat() * 0.8F) / puffs.length;
            float cone = 0.028F + along * 0.44F;
            float angle = random.nextFloat() * Mth.TWO_PI;
            Vec3 radial = right.scale(Mth.cos(angle) * cone).add(localUp.scale(Mth.sin(angle) * cone));
            Vec3 swirl = right.scale(Mth.cos(angle + Mth.HALF_PI) * 0.025F).add(localUp.scale(Mth.sin(angle + Mth.HALF_PI) * 0.025F));
            Vec3 velocity = this.forward.scale(0.27D + random.nextDouble() * 0.18D + along * 0.34D).add(radial.scale(0.17D)).add(swirl);
            Vec3 position = origin.add(this.forward.scale(0.04D + along * this.reach * 0.50D)).add(radial.scale(0.14D));
            float size = 0.075F + random.nextFloat() * 0.055F + along * 0.17F;
            puffs[i] = new Puff(position, velocity, size, along, random.nextFloat() * Mth.TWO_PI, random.nextInt(6), random.nextFloat(), random.nextFloat());
        }
        spawnVanillaAccents();
    }

    @Override
    public boolean tick() {
        previousOrigin = origin;
        for (Puff puff : puffs) {
            puff.previousPosition = puff.position;
            float wobble = Mth.sin((age + puff.phase) * 0.34F) * 0.018F;
            puff.position = puff.position.add(puff.velocity).add(puff.sideways.scale(wobble));
            puff.velocity = puff.velocity.scale(0.90D).add(0.0D, 0.010D, 0.0D);
            double along = puff.position.subtract(origin).dot(forward);
            if (along > reach) {
                Vec3 impactPlane = origin.add(forward.scale(reach));
                Vec3 lateral = puff.position.subtract(impactPlane).subtract(forward.scale(along - reach));
                puff.position = impactPlane.add(lateral.scale(0.42D));
                puff.velocity = puff.velocity.subtract(forward.scale(puff.velocity.dot(forward))).scale(0.35D).add(0.0D, 0.018D, 0.0D);
                puff.age += 2;
            }
            puff.age++;
        }
        if (age % 3 == 0) {
            spawnTrailingSmoke();
        }
        age++;
        return age < lifetime;
    }

    @Override
    public void render(PoseStack poseStack, MultiBufferSource buffer, Vec3 cameraPos, float partialTick, boolean debug) {
        VertexConsumer consumer = buffer.getBuffer(ModRenderTypes.FLAME_NOISE);
        Matrix4f matrix = poseStack.last().pose();
        for (Puff puff : puffs) {
            float puffAge = (puff.age + partialTick) / (float) lifetime;
            if (puffAge <= 0.0F || puffAge >= 1.0F) {
                continue;
            }

            Vec3 position = puff.previousPosition.lerp(puff.position, partialTick);
            float fadeIn = Math.min(1.0F, puffAge / 0.16F);
            float fadeOut = 1.0F - RenderMath.smoother(Math.max(0.0F, (puffAge - 0.52F) / 0.48F));
            float alpha = fadeIn * fadeOut;
            float shimmer = 1.0F + Mth.sin((age + partialTick) * 0.72F + puff.phase) * 0.14F;
            float baseSize = puff.baseSize * (1.0F + puffAge * 3.25F) * shimmer;
            FlameColor color = colorAt(puffAge, puff.along);

            for (int layer = 0; layer < LAYERS_PER_PUFF; layer++) {
                float layerAge = Mth.frac(puff.noiseOffset + puffAge * (0.55F + layer * 0.18F));
                float layerSize = baseSize * (0.74F + layer * 0.28F);
                float layerAlpha = alpha * (0.62F - layer * 0.12F);
                float roll = puff.phase + layer * 2.17F + (age + partialTick) * (0.035F + layer * 0.018F);
                Vector2f uvOffset = new Vector2f(
                        Mth.frac(puff.uOffset + layerAge * (0.24F + layer * 0.07F)),
                        Mth.frac(puff.vOffset - layerAge * (0.33F + layer * 0.05F))
                );
                billboard(consumer, matrix, position, cameraPos, layerSize, roll, uvOffset, color, (int) (205 * layerAlpha));
            }

            FlameColor core = puff.along < 0.16F
                    ? lerp(new FlameColor(95, 190, 255), new FlameColor(255, 245, 195), puff.along / 0.16F)
                    : lerp(new FlameColor(255, 245, 195), color, Math.min(1.0F, puffAge * 2.2F));
            billboard(consumer, matrix, position, cameraPos, baseSize * 0.42F, -puff.phase, new Vector2f(puff.vOffset, puff.uOffset), core, (int) (245 * alpha));
        }

        if (debug) {
            DebugRenderer.cross(poseStack, buffer, interpolatedOrigin(partialTick), cameraPos, 0.12F);
        }
    }

    private FlameColor colorAt(float age, float along) {
        if (along < 0.18F) {
            FlameColor blue = lerp(new FlameColor(80, 175, 255), new FlameColor(180, 235, 255), Math.min(1.0F, age * 3.0F));
            FlameColor hot = colorAt(age, 0.18F);
            return lerp(blue, hot, along / 0.18F);
        }
        if (age < 0.26F) {
            return lerp(new FlameColor(255, 238, 90), new FlameColor(255, 154, 18), age / 0.26F);
        }
        if (age < 0.62F) {
            return lerp(new FlameColor(255, 154, 18), new FlameColor(236, 44, 5), (age - 0.26F) / 0.36F);
        }
        return lerp(new FlameColor(236, 44, 5), new FlameColor(74, 8, 2), (age - 0.62F) / 0.38F);
    }

    private FlameColor lerp(FlameColor start, FlameColor end, float amount) {
        float t = Mth.clamp(amount, 0.0F, 1.0F);
        int red = (int) Mth.lerp(t, start.red(), end.red());
        int green = (int) Mth.lerp(t, start.green(), end.green());
        int blue = (int) Mth.lerp(t, start.blue(), end.blue());
        return new FlameColor(red, green, blue);
    }

    private void billboard(VertexConsumer consumer, Matrix4f matrix, Vec3 position, Vec3 cameraPos, float size, float roll, Vector2f uvOffset, FlameColor color, int alpha) {
        Vec3 toCamera = cameraPos.subtract(position);
        if (toCamera.lengthSqr() < 0.0001D) {
            toCamera = new Vec3(0.0D, 0.0D, 1.0D);
        }
        toCamera = toCamera.normalize();
        Vec3 up = Math.abs(toCamera.y) > 0.96D ? new Vec3(1.0D, 0.0D, 0.0D) : new Vec3(0.0D, 1.0D, 0.0D);
        Vec3 right = up.cross(toCamera).normalize();
        Vec3 billboardUp = toCamera.cross(right).normalize();

        float cos = Mth.cos(roll);
        float sin = Mth.sin(roll);
        Vec3 rotatedRight = right.scale(cos).add(billboardUp.scale(sin)).scale(size);
        Vec3 rotatedUp = billboardUp.scale(cos).subtract(right.scale(sin)).scale(size * 1.28F);
        Vec3 center = position.subtract(cameraPos);

        addVertex(consumer, matrix, center.subtract(rotatedRight).subtract(rotatedUp), uvOffset.x, uvOffset.y + 1.0F, color, alpha);
        addVertex(consumer, matrix, center.subtract(rotatedRight).add(rotatedUp), uvOffset.x, uvOffset.y, color, alpha);
        addVertex(consumer, matrix, center.add(rotatedRight).add(rotatedUp), uvOffset.x + 1.0F, uvOffset.y, color, alpha);
        addVertex(consumer, matrix, center.add(rotatedRight).subtract(rotatedUp), uvOffset.x + 1.0F, uvOffset.y + 1.0F, color, alpha);
    }

    private void addVertex(VertexConsumer consumer, Matrix4f matrix, Vec3 position, float u, float v, FlameColor color, int alpha) {
        consumer.addVertex(matrix, (float) position.x, (float) position.y, (float) position.z)
                .setColor(color.red(), color.green(), color.blue(), alpha)
                .setUv(u, v)
                .setLight(15728880);
    }

    private void spawnVanillaAccents() {
        ClientLevel level = Minecraft.getInstance().level;
        if (level == null) {
            return;
        }

        Vec3 side = sidewaysFor(forward);
        for (int i = 0; i < 2; i++) {
            Vec3 offset = side.scale((random.nextDouble() - 0.5D) * 0.12D).add(0.0D, (random.nextDouble() - 0.5D) * 0.08D, 0.0D);
            Vec3 pos = origin.add(forward.scale(0.06D + random.nextDouble() * 0.20D)).add(offset);
            Vec3 vel = forward.scale(0.045D + random.nextDouble() * 0.035D).add(offset.scale(0.05D));
            level.addParticle(ParticleTypes.SOUL_FIRE_FLAME, pos.x, pos.y, pos.z, vel.x, vel.y, vel.z);
        }

        if (random.nextFloat() < 0.65F) {
            Vec3 pos = origin.add(forward.scale(0.8D + random.nextDouble() * reach * 0.55D));
            level.addParticle(ParticleTypes.FLAME, pos.x, pos.y, pos.z, forward.x * 0.025D, forward.y * 0.025D, forward.z * 0.025D);
        }
    }

    private void spawnTrailingSmoke() {
        ClientLevel level = Minecraft.getInstance().level;
        if (level == null || random.nextFloat() > 0.42F) {
            return;
        }

        Vec3 side = sidewaysFor(forward);
        Vec3 pos = origin.add(forward.scale(reach * (0.62D + random.nextDouble() * 0.30D)))
                .add(side.scale((random.nextDouble() - 0.5D) * 0.40D))
                .add(0.0D, random.nextDouble() * 0.24D, 0.0D);
        level.addParticle(ParticleTypes.LARGE_SMOKE, pos.x, pos.y, pos.z, forward.x * 0.018D, 0.025D + random.nextDouble() * 0.025D, forward.z * 0.018D);
    }

    private Vec3 sidewaysFor(Vec3 direction) {
        Vec3 side = direction.cross(new Vec3(0.0D, 1.0D, 0.0D));
        if (side.lengthSqr() < 0.0001D) {
            return new Vec3(1.0D, 0.0D, 0.0D);
        }
        return side.normalize();
    }

    private static final class Puff {
        private Vec3 previousPosition;
        private Vec3 position;
        private Vec3 velocity;
        private final Vec3 sideways;
        private final float baseSize;
        private final float along;
        private final float phase;
        private final float noiseOffset;
        private final float uOffset;
        private final float vOffset;
        private int age;

        private Puff(Vec3 position, Vec3 velocity, float baseSize, float along, float phase, int delay, float uOffset, float vOffset) {
            this.previousPosition = position;
            this.position = position;
            this.velocity = velocity;
            Vec3 side = velocity.cross(new Vec3(0.0D, 1.0D, 0.0D));
            this.sideways = side.lengthSqr() < 0.0001D ? new Vec3(1.0D, 0.0D, 0.0D) : side.normalize();
            this.baseSize = baseSize;
            this.along = along;
            this.phase = phase;
            this.noiseOffset = uOffset * 0.61F + vOffset * 0.39F;
            this.uOffset = uOffset;
            this.vOffset = vOffset;
            this.age = -delay;
        }
    }

    private record FlameColor(int red, int green, int blue) {
    }
}
