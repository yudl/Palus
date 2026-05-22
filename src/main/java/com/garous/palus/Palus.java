package com.garous.palus;

import com.garous.palus.client.PalusClient;
import com.garous.palus.data.PalusDataProviders;
import com.garous.palus.item.PalusItems;
import com.garous.palus.network.PalusNetwork;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.data.event.GatherDataEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Palus - A Terraria Calamity-inspired VFX, fantasy, and content mod.
 * 
 * Main mod class registered via @Mod annotation.
 * Handles common setup, data generation registration, and mod lifecycle events.
 * Client-specific code is isolated in PalusClient to avoid server crashes.
 */
@Mod(Palus.MOD_ID)
public class Palus {
    public static final String MOD_ID = "palus";
    public static final String MOD_NAME = "Palus";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_NAME);

    public Palus(IEventBus modEventBus, Dist dist, ModContainer container) {
        LOGGER.info("Palus initializing...");
        
        // Register common registries (items, entities, etc.)
        PalusItems.register(modEventBus);
        
        // Network registration
        PalusNetwork.register();
        
        // Common setup
        modEventBus.addListener(this::commonSetup);
        
        // Data generation
        modEventBus.addListener(this::gatherData);
        
        // Client-side initialization (only on physical client)
        if (dist.isClient()) {
            PalusClient.init(modEventBus, container);
        }
        
        LOGGER.info("Palus initialized successfully!");
    }

    private void commonSetup(final FMLCommonSetupEvent event) {
        LOGGER.debug("Common setup complete");
    }

    private void gatherData(final GatherDataEvent event) {
        event.getGenerator().addProvider(
            event.includeServer(),
            new PalusDataProviders(event.getGenerator(), event.getExistingFileHelper())
        );
    }
}
