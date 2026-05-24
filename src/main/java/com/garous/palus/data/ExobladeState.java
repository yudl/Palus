package com.garous.palus.data;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.neoforged.neoforge.attachment.IAttachmentHolder;
import net.neoforged.neoforge.attachment.IAttachmentSerializer;

public class ExobladeState {
    public int dashTicks;
    public int buffTicks;
    public boolean bounced;

    public void tick() {
        if (dashTicks > 0) {
            dashTicks--;
        }
        if (buffTicks > 0) {
            buffTicks--;
        }
        if (dashTicks <= 0) {
            bounced = false;
        }
    }

    public static final class Serializer implements IAttachmentSerializer<CompoundTag, ExobladeState> {
        @Override
        public ExobladeState read(IAttachmentHolder holder, CompoundTag tag, HolderLookup.Provider provider) {
            ExobladeState state = new ExobladeState();
            state.dashTicks = tag.getInt("DashTicks");
            state.buffTicks = tag.getInt("BuffTicks");
            state.bounced = tag.getBoolean("Bounced");
            return state;
        }

        @Override
        public CompoundTag write(ExobladeState state, HolderLookup.Provider provider) {
            CompoundTag tag = new CompoundTag();
            tag.putInt("DashTicks", state.dashTicks);
            tag.putInt("BuffTicks", state.buffTicks);
            tag.putBoolean("Bounced", state.bounced);
            return tag;
        }
    }
}
