package com.garous.palus.client.sound;

import com.garous.palus.Palus;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;

public class FlamethrowerLoopSound extends AbstractTickableSoundInstance {
    private final LocalPlayer player;
    private int quietTicks;
    private float envelope;

    public FlamethrowerLoopSound(LocalPlayer player) {
        super(Palus.FLAMETHROWER_LOOP.get(), SoundSource.PLAYERS, RandomSource.create());
        this.player = player;
        this.looping = true;
        this.delay = 0;
        this.envelope = 0.45F;
        this.volume = 0.65F;
        this.pitch = 0.98F;
        this.attenuation = SoundInstance.Attenuation.NONE;
        this.relative = true;
        this.x = player.getX();
        this.y = player.getY();
        this.z = player.getZ();
    }

    @Override
    public boolean canStartSilent() {
        return true;
    }

    @Override
    public void tick() {
        Minecraft minecraft = Minecraft.getInstance();
        boolean active = !player.isRemoved() && minecraft.player == player && isFlamethrowerActive();
        if (!active) {
            quietTicks++;
            envelope = Math.max(0.0F, envelope - 0.055F);
            this.volume = envelope * 1.05F;
            if (quietTicks > 22 || envelope <= 0.01F) {
                stop();
            }
            return;
        }

        quietTicks = 0;
        envelope = Math.min(1.0F, envelope + 0.22F);
        this.x = player.getX();
        this.y = player.getY();
        this.z = player.getZ();
        this.volume = envelope * (1.10F + player.getRandom().nextFloat() * 0.16F);
        this.pitch = 0.96F + player.getRandom().nextFloat() * 0.06F;
    }

    private boolean isFlamethrowerActive() {
        Minecraft minecraft = Minecraft.getInstance();
        return minecraft.options.keyAttack.isDown()
                && minecraft.screen == null
                && player.getMainHandItem().is(Palus.FLAMETHROWER.get());
    }
}
