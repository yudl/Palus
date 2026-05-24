package com.garous.palus.client.camera;

import net.minecraft.util.Mth;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

public final class CameraShakeManager {
    private static final List<Shake> SHAKES = new ArrayList<>();

    private CameraShakeManager() {
    }

    public static void add(float amplitude, float frequency, int duration) {
        SHAKES.add(new Shake(amplitude, frequency, duration));
    }

    public static void tick() {
        Iterator<Shake> iterator = SHAKES.iterator();
        while (iterator.hasNext()) {
            Shake shake = iterator.next();
            shake.age++;
            if (shake.age >= shake.duration) {
                iterator.remove();
            }
        }
    }

    public static Offset sample(float partialTick) {
        float yaw = 0.0F;
        float pitch = 0.0F;
        float roll = 0.0F;
        for (Shake shake : SHAKES) {
            float progress = Mth.clamp((shake.age + partialTick) / Math.max(1.0F, shake.duration), 0.0F, 1.0F);
            float envelope = 1.0F - progress * progress;
            float phase = (shake.age + partialTick) * shake.frequency * Mth.TWO_PI;
            yaw += Mth.sin(phase) * shake.amplitude * envelope * 4.0F;
            pitch += Mth.cos(phase * 1.31F) * shake.amplitude * envelope * 3.0F;
            roll += Mth.sin(phase * 0.63F) * shake.amplitude * envelope * 1.5F;
        }
        return new Offset(yaw, pitch, roll);
    }

    public record Offset(float yaw, float pitch, float roll) {
    }

    private static final class Shake {
        private final float amplitude;
        private final float frequency;
        private final int duration;
        private int age;

        private Shake(float amplitude, float frequency, int duration) {
            this.amplitude = amplitude;
            this.frequency = frequency;
            this.duration = duration;
        }
    }
}
