package com.garous.palus;

import com.garous.palus.data.ExobladeState;
import com.garous.palus.entity.GreenSlashProjectileEntity;
import com.garous.palus.entity.HomingBoltEntity;
import com.garous.palus.entity.SparkProjectileEntity;
import com.garous.palus.entity.TwinkleProjectileEntity;
import com.garous.palus.item.ExobladeItem;
import com.garous.palus.item.FlamethrowerItem;
import com.garous.palus.item.GreenBladeItem;
import com.garous.palus.item.SpectrumBowItem;
import com.garous.palus.item.VfxTesterItem;
import com.garous.palus.item.WandOfSparkingItem;
import com.garous.palus.item.WandOfTwinkleItem;
import com.garous.palus.network.PalusPayloads;
import com.mojang.logging.LogUtils;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.Tiers;
import net.minecraft.sounds.SoundEvent;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;
import org.slf4j.Logger;

import java.util.function.Supplier;

@Mod(Palus.MODID)
public class Palus {
    public static final String MODID = "palus";
    public static final Logger LOGGER = LogUtils.getLogger();

    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(MODID);
    public static final DeferredRegister<EntityType<?>> ENTITY_TYPES = DeferredRegister.create(Registries.ENTITY_TYPE, MODID);
    public static final DeferredRegister<ParticleType<?>> PARTICLE_TYPES = DeferredRegister.create(Registries.PARTICLE_TYPE, MODID);
    public static final DeferredRegister<SoundEvent> SOUND_EVENTS = DeferredRegister.create(Registries.SOUND_EVENT, MODID);
    public static final DeferredRegister<AttachmentType<?>> ATTACHMENT_TYPES = DeferredRegister.create(NeoForgeRegistries.Keys.ATTACHMENT_TYPES, MODID);
    public static final DeferredRegister<CreativeModeTab> CREATIVE_TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, MODID);

    public static final DeferredItem<ExobladeItem> EXOBLADE = ITEMS.register("exoblade", () -> new ExobladeItem(
            Tiers.NETHERITE,
            new Item.Properties().attributes(SwordItem.createAttributes(Tiers.NETHERITE, 8.0F, -2.35F))
    ));
    public static final DeferredItem<SpectrumBowItem> SPECTRUM_BOW = ITEMS.register("spectrum_bow", () -> new SpectrumBowItem(new Item.Properties().durability(512)));
    public static final DeferredItem<VfxTesterItem> VFX_TESTER = ITEMS.register("vfx_tester", () -> new VfxTesterItem(new Item.Properties().stacksTo(1)));
    public static final DeferredItem<FlamethrowerItem> FLAMETHROWER = ITEMS.register("flamethrower", () -> new FlamethrowerItem(new Item.Properties().stacksTo(1).durability(640)));
    public static final DeferredItem<WandOfSparkingItem> WAND_OF_SPARKING = ITEMS.register("wand_of_sparking", () -> new WandOfSparkingItem(new Item.Properties().stacksTo(1).durability(384)));
    public static final DeferredItem<WandOfTwinkleItem> WAND_OF_TWINKLE = ITEMS.register("wand_of_twinkle", () -> new WandOfTwinkleItem(new Item.Properties().stacksTo(1).durability(384)));
    public static final DeferredItem<GreenBladeItem> GREEN_BLADE = ITEMS.register("green_blade", () -> new GreenBladeItem(
            Tiers.NETHERITE,
            new Item.Properties().attributes(SwordItem.createAttributes(Tiers.NETHERITE, 4.0F, -2.35F))
    ));

    public static final DeferredHolder<EntityType<?>, EntityType<HomingBoltEntity>> HOMING_BOLT = ENTITY_TYPES.register("homing_bolt", () -> EntityType.Builder
            .<HomingBoltEntity>of(HomingBoltEntity::new, MobCategory.MISC)
            .sized(0.28F, 0.28F)
            .clientTrackingRange(8)
            .updateInterval(1)
            .build("palus:homing_bolt"));
    public static final DeferredHolder<EntityType<?>, EntityType<SparkProjectileEntity>> SPARK_PROJECTILE = ENTITY_TYPES.register("spark_projectile", () -> EntityType.Builder
            .<SparkProjectileEntity>of(SparkProjectileEntity::new, MobCategory.MISC)
            .sized(0.32F, 0.32F)
            .clientTrackingRange(10)
            .updateInterval(1)
            .build("palus:spark_projectile"));
    public static final DeferredHolder<EntityType<?>, EntityType<GreenSlashProjectileEntity>> GREEN_SLASH_PROJECTILE = ENTITY_TYPES.register("green_slash_projectile", () -> EntityType.Builder
            .<GreenSlashProjectileEntity>of(GreenSlashProjectileEntity::new, MobCategory.MISC)
            .sized(0.72F, 1.35F)
            .clientTrackingRange(10)
            .updateInterval(1)
            .build("palus:green_slash_projectile"));
    public static final DeferredHolder<EntityType<?>, EntityType<TwinkleProjectileEntity>> TWINKLE_PROJECTILE = ENTITY_TYPES.register("twinkle_projectile", () -> EntityType.Builder
            .<TwinkleProjectileEntity>of(TwinkleProjectileEntity::new, MobCategory.MISC)
            .sized(0.28F, 0.28F)
            .clientTrackingRange(10)
            .updateInterval(1)
            .build("palus:twinkle_projectile"));

    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> TWINKLE_TRAIL_PARTICLE = PARTICLE_TYPES.register("twinkle_trail", () -> new SimpleParticleType(false));
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> TWINKLE_HEAD_PARTICLE = PARTICLE_TYPES.register("twinkle_head", () -> new SimpleParticleType(false));
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> TWINKLE_STAR_PARTICLE = PARTICLE_TYPES.register("twinkle_star", () -> new SimpleParticleType(false));
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> TWINKLE_SQUARE_PARTICLE = PARTICLE_TYPES.register("twinkle_square", () -> new SimpleParticleType(false));

    public static final DeferredHolder<SoundEvent, SoundEvent> FLAMETHROWER_LOOP = SOUND_EVENTS.register("flamethrower_loop", () -> SoundEvent.createVariableRangeEvent(ResourceLocation.fromNamespaceAndPath(MODID, "flamethrower_loop")));

    public static final Supplier<AttachmentType<ExobladeState>> EXOBLADE_STATE = ATTACHMENT_TYPES.register("exoblade_state", () -> AttachmentType
            .builder(ExobladeState::new)
            .serialize(new ExobladeState.Serializer())
            .build());

    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> PALUS_TAB = CREATIVE_TABS.register("palus", () -> CreativeModeTab.builder()
            .title(Component.translatable("itemGroup.palus"))
            .withTabsBefore(CreativeModeTabs.COMBAT)
            .icon(() -> EXOBLADE.get().getDefaultInstance())
            .displayItems((parameters, output) -> {
                output.accept(EXOBLADE.get());
                output.accept(SPECTRUM_BOW.get());
                output.accept(VFX_TESTER.get());
                output.accept(FLAMETHROWER.get());
                output.accept(WAND_OF_SPARKING.get());
                output.accept(WAND_OF_TWINKLE.get());
                output.accept(GREEN_BLADE.get());
            })
            .build());

    public Palus(IEventBus modEventBus, ModContainer modContainer) {
        ITEMS.register(modEventBus);
        ENTITY_TYPES.register(modEventBus);
        PARTICLE_TYPES.register(modEventBus);
        SOUND_EVENTS.register(modEventBus);
        ATTACHMENT_TYPES.register(modEventBus);
        CREATIVE_TABS.register(modEventBus);
        PalusPayloads.register(modEventBus);
        modContainer.registerConfig(ModConfig.Type.COMMON, Config.SPEC);
    }
}
