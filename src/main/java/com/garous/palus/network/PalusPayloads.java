package com.garous.palus.network;

import com.garous.palus.Palus;
import com.garous.palus.entity.SparkProjectileEntity;
import com.garous.palus.entity.TwinkleProjectileEntity;
import com.garous.palus.vfx.HandAnchor;
import com.garous.palus.vfx.ServerVfxSpawner;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.BaseFireBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public final class PalusPayloads {
    private static final double FLAMETHROWER_REACH = 9.0D;
    private static final float FLAMETHROWER_DAMAGE = 1.75F;
    private static final int SPARK_COOLDOWN_TICKS = 6;
    private static final Map<UUID, Integer> CONTROLLED_SPARKS = new HashMap<>();

    private PalusPayloads() {
    }

    public static void register(IEventBus modEventBus) {
        modEventBus.addListener(PalusPayloads::registerPayloads);
    }

    private static void registerPayloads(RegisterPayloadHandlersEvent event) {
        PayloadRegistrar registrar = event.registrar(Palus.MODID).versioned("1");
        registrar.playToClient(SpawnVfxPayload.TYPE, SpawnVfxPayload.STREAM_CODEC, PalusPayloads::handleSpawnVfx);
        registrar.playToServer(FlamethrowerInputPayload.TYPE, FlamethrowerInputPayload.STREAM_CODEC, PalusPayloads::handleFlamethrowerInput);
        registrar.playToServer(WandSparkInputPayload.TYPE, WandSparkInputPayload.STREAM_CODEC, PalusPayloads::handleWandSparkInput);
        registrar.playToServer(WandTwinkleInputPayload.TYPE, WandTwinkleInputPayload.STREAM_CODEC, PalusPayloads::handleWandTwinkleInput);
    }

    private static void handleSpawnVfx(SpawnVfxPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (!FMLEnvironment.dist.isClient()) {
                return;
            }
            try {
                Class<?> bridge = Class.forName("com.garous.palus.client.ClientVfxBridge");
                bridge.getMethod("handle", SpawnVfxPayload.class).invoke(null, payload);
            } catch (ReflectiveOperationException exception) {
                Palus.LOGGER.error("Unable to deliver Palus client VFX payload", exception);
            }
        });
    }

    private static void handleFlamethrowerInput(FlamethrowerInputPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (!(context.player() instanceof ServerPlayer player)) {
                return;
            }

            InteractionHand hand = payload.hand();
            ItemStack stack = player.getItemInHand(hand);
            if (!stack.is(Palus.FLAMETHROWER.get())) {
                return;
            }

            HandAnchor.Anchor anchor = HandAnchor.resolve(player, hand);
            Vec3 forward = anchor.forward().normalize();
            Vec3 flameOrigin = anchor.position().subtract(forward.scale(0.62D));
            FlameHit hit = resolveFlameHit(player, flameOrigin, forward);
            ServerVfxSpawner.spawnFlameStream(player.serverLevel(), flameOrigin, forward, hit.length(), player.getRandom().nextLong());
            damageFlameTargets(player, flameOrigin, forward, hit.length());
            lightHitBlock(player, hit);
        });
    }

    private static FlameHit resolveFlameHit(ServerPlayer player, Vec3 origin, Vec3 forward) {
        Vec3 end = origin.add(forward.scale(FLAMETHROWER_REACH));
        BlockHitResult blockHit = player.serverLevel().clip(new ClipContext(origin, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
        if (blockHit.getType() == HitResult.Type.BLOCK) {
            return new FlameHit(Math.max(0.45F, (float) origin.distanceTo(blockHit.getLocation())), blockHit);
        }
        return new FlameHit((float) FLAMETHROWER_REACH, null);
    }

    private static void damageFlameTargets(ServerPlayer player, Vec3 origin, Vec3 forward, float length) {
        Vec3 end = origin.add(forward.scale(length));
        AABB bounds = new AABB(origin, end).inflate(1.35D);
        for (LivingEntity target : player.serverLevel().getEntitiesOfClass(LivingEntity.class, bounds, target -> target != player && target.isAlive() && !target.isSpectator())) {
            Vec3 center = target.position().add(0.0D, target.getBbHeight() * 0.55D, 0.0D);
            Vec3 offset = center.subtract(origin);
            double along = offset.dot(forward);
            if (along < 0.2D || along > length + 0.6D) {
                continue;
            }

            double radius = 0.65D + along / FLAMETHROWER_REACH * 1.75D;
            Vec3 nearest = origin.add(forward.scale(along));
            if (center.distanceToSqr(nearest) <= radius * radius) {
                target.igniteForSeconds(3.0F);
                target.hurt(player.damageSources().inFire(), FLAMETHROWER_DAMAGE);
            }
        }
    }

    private static void lightHitBlock(ServerPlayer player, FlameHit hit) {
        if (hit.blockHit() == null || player.getRandom().nextFloat() > 0.55F) {
            return;
        }

        BlockPos center = hit.blockHit().getBlockPos().relative(hit.blockHit().getDirection());
        int attempts = 1 + player.getRandom().nextInt(3);
        for (int i = 0; i < attempts; i++) {
            BlockPos firePos = center.offset(player.getRandom().nextInt(3) - 1, 0, player.getRandom().nextInt(3) - 1);
            if (!player.serverLevel().isEmptyBlock(firePos)) {
                continue;
            }
            BlockState fireState = BaseFireBlock.getState(player.serverLevel(), firePos);
            if (fireState.canSurvive(player.serverLevel(), firePos)) {
                player.serverLevel().setBlockAndUpdate(firePos, fireState);
            }
        }
    }

    private static void handleWandSparkInput(WandSparkInputPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (!(context.player() instanceof ServerPlayer player)) {
                return;
            }
            ItemStack stack = player.getMainHandItem();
            if (!stack.is(Palus.WAND_OF_SPARKING.get())) {
                releaseSpark(player);
                return;
            }
            if (payload.active()) {
                getOrCreateSpark(player);
            } else {
                releaseSpark(player);
            }
        });
    }

    private static SparkProjectileEntity getOrCreateSpark(ServerPlayer player) {
        Integer id = CONTROLLED_SPARKS.get(player.getUUID());
        if (id != null && player.serverLevel().getEntity(id) instanceof SparkProjectileEntity existing && existing.isAlive()) {
            return existing;
        }
        if (id != null) {
            CONTROLLED_SPARKS.remove(player.getUUID());
            player.getCooldowns().addCooldown(Palus.WAND_OF_SPARKING.get(), SPARK_COOLDOWN_TICKS);
            return null;
        }
        if (player.getCooldowns().isOnCooldown(Palus.WAND_OF_SPARKING.get())) {
            return null;
        }

        HandAnchor.Anchor anchor = HandAnchor.resolve(player, InteractionHand.MAIN_HAND);
        SparkProjectileEntity spark = new SparkProjectileEntity(player.serverLevel(), player);
        Vec3 start = wandLaunchPosition(anchor).add(anchor.forward().scale(0.24D));
        spark.setPos(start);
        spark.setDeltaMovement(anchor.forward().normalize().scale(0.92D));
        player.serverLevel().addFreshEntity(spark);
        CONTROLLED_SPARKS.put(player.getUUID(), spark.getId());
        player.getCooldowns().addCooldown(Palus.WAND_OF_SPARKING.get(), SPARK_COOLDOWN_TICKS);
        return spark;
    }

    private static void releaseSpark(ServerPlayer player) {
        Integer id = CONTROLLED_SPARKS.remove(player.getUUID());
        if (id != null && player.serverLevel().getEntity(id) instanceof SparkProjectileEntity spark) {
            spark.release();
            player.getCooldowns().addCooldown(Palus.WAND_OF_SPARKING.get(), SPARK_COOLDOWN_TICKS);
        }
    }

    private static void handleWandTwinkleInput(WandTwinkleInputPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (!(context.player() instanceof ServerPlayer player)) {
                return;
            }
            if (!player.getMainHandItem().is(Palus.WAND_OF_TWINKLE.get()) || player.getCooldowns().isOnCooldown(Palus.WAND_OF_TWINKLE.get())) {
                return;
            }

            HandAnchor.Anchor anchor = HandAnchor.resolve(player, InteractionHand.MAIN_HAND);
            Vec3 forward = anchor.forward().normalize();
            Vec3 start = wandLaunchPosition(anchor).add(forward.scale(0.28D));
            Vec3 target = resolveCrosshairTarget(player, start, forward, 24.0D);
            TwinkleProjectileEntity projectile = new TwinkleProjectileEntity(player.serverLevel(), player);
            projectile.setPos(start);
            projectile.beginCurvedLaunch(start, target, forward);
            player.serverLevel().addFreshEntity(projectile);
            player.getCooldowns().addCooldown(Palus.WAND_OF_TWINKLE.get(), 7);
        });
    }

    private static Vec3 wandLaunchPosition(HandAnchor.Anchor anchor) {
        return anchor.position()
                .add(anchor.right().scale(0.34D))
                .add(anchor.up().scale(-0.22D))
                .subtract(anchor.forward().scale(0.18D));
    }

    private static Vec3 resolveCrosshairTarget(ServerPlayer player, Vec3 start, Vec3 forward, double reach) {
        Vec3 eye = player.getEyePosition();
        Vec3 end = eye.add(forward.scale(reach));
        BlockHitResult blockHit = player.serverLevel().clip(new ClipContext(eye, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
        if (blockHit.getType() == HitResult.Type.BLOCK) {
            return blockHit.getLocation();
        }
        return start.add(forward.scale(reach));
    }

    private record FlameHit(float length, BlockHitResult blockHit) {
    }

    public enum VfxKind {
        SLASH,
        LONG_SLASH,
        PROJECTILE,
        RAINBOW_PROJECTILE,
        IMPACT,
        FLAME_STREAM,
        SPARK_TRAIL,
        SPARK_BURST,
        TWINKLE_TRAIL,
        TWINKLE_HEAD,
        GREEN_SLASH,
        GREEN_SLASH_PROJECTILE,
        GREEN_SLASH_IMPACT;

        static VfxKind byId(int id) {
            VfxKind[] values = values();
            return values[Math.floorMod(id, values.length)];
        }
    }

    public record SpawnVfxPayload(VfxKind kind, double x, double y, double z, float dirX, float dirY, float dirZ, float roll, float length, int lifetime, long seed) implements CustomPacketPayload {
        public static final CustomPacketPayload.Type<SpawnVfxPayload> TYPE = new CustomPacketPayload.Type<>(ResourceLocation.fromNamespaceAndPath(Palus.MODID, "spawn_vfx"));
        public static final StreamCodec<RegistryFriendlyByteBuf, SpawnVfxPayload> STREAM_CODEC = StreamCodec.ofMember(SpawnVfxPayload::write, SpawnVfxPayload::read);

        private static SpawnVfxPayload read(RegistryFriendlyByteBuf buffer) {
            VfxKind kind = VfxKind.byId(buffer.readVarInt());
            double x = buffer.readDouble();
            double y = buffer.readDouble();
            double z = buffer.readDouble();
            float dirX = buffer.readFloat();
            float dirY = buffer.readFloat();
            float dirZ = buffer.readFloat();
            float roll = buffer.readFloat();
            float length = buffer.readFloat();
            int lifetime = buffer.readVarInt();
            long seed = buffer.readLong();
            return new SpawnVfxPayload(kind, x, y, z, dirX, dirY, dirZ, roll, length, lifetime, seed);
        }

        private void write(RegistryFriendlyByteBuf buffer) {
            buffer.writeVarInt(kind.ordinal());
            buffer.writeDouble(x);
            buffer.writeDouble(y);
            buffer.writeDouble(z);
            buffer.writeFloat(dirX);
            buffer.writeFloat(dirY);
            buffer.writeFloat(dirZ);
            buffer.writeFloat(roll);
            buffer.writeFloat(length);
            buffer.writeVarInt(lifetime);
            buffer.writeLong(seed);
        }

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    public record FlamethrowerInputPayload(InteractionHand hand) implements CustomPacketPayload {
        public static final CustomPacketPayload.Type<FlamethrowerInputPayload> TYPE = new CustomPacketPayload.Type<>(ResourceLocation.fromNamespaceAndPath(Palus.MODID, "flamethrower_input"));
        public static final StreamCodec<RegistryFriendlyByteBuf, FlamethrowerInputPayload> STREAM_CODEC = StreamCodec.ofMember(FlamethrowerInputPayload::write, FlamethrowerInputPayload::read);

        private static FlamethrowerInputPayload read(RegistryFriendlyByteBuf buffer) {
            InteractionHand[] hands = InteractionHand.values();
            return new FlamethrowerInputPayload(hands[Math.floorMod(buffer.readVarInt(), hands.length)]);
        }

        private void write(RegistryFriendlyByteBuf buffer) {
            buffer.writeVarInt(hand.ordinal());
        }

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    public record WandSparkInputPayload(boolean active, boolean controlling) implements CustomPacketPayload {
        public static final CustomPacketPayload.Type<WandSparkInputPayload> TYPE = new CustomPacketPayload.Type<>(ResourceLocation.fromNamespaceAndPath(Palus.MODID, "wand_spark_input"));
        public static final StreamCodec<RegistryFriendlyByteBuf, WandSparkInputPayload> STREAM_CODEC = StreamCodec.ofMember(WandSparkInputPayload::write, WandSparkInputPayload::read);

        private static WandSparkInputPayload read(RegistryFriendlyByteBuf buffer) {
            return new WandSparkInputPayload(buffer.readBoolean(), buffer.readBoolean());
        }

        private void write(RegistryFriendlyByteBuf buffer) {
            buffer.writeBoolean(active);
            buffer.writeBoolean(controlling);
        }

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    public record WandTwinkleInputPayload() implements CustomPacketPayload {
        public static final CustomPacketPayload.Type<WandTwinkleInputPayload> TYPE = new CustomPacketPayload.Type<>(ResourceLocation.fromNamespaceAndPath(Palus.MODID, "wand_twinkle_input"));
        public static final StreamCodec<RegistryFriendlyByteBuf, WandTwinkleInputPayload> STREAM_CODEC = StreamCodec.unit(new WandTwinkleInputPayload());

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }
}
