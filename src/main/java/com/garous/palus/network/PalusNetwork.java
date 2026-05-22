package com.garous.palus.network;

import com.garous.palus.Palus;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Network registry for Palus payloads.
 * Uses NeoForge's new CustomPacketPayload API (post-1.20.5).
 */
public class PalusNetwork {
    private static final Logger LOGGER = LoggerFactory.getLogger(PalusNetwork.class);
    
    public static void register() {
        // Registration happens via RegisterPayloadHandlersEvent
        // This method is called from main mod class to ensure registration
    }
    
    /**
     * Registers all payload handlers.
     * Called by event listener on both client and server.
     */
    public static void registerPayloads(RegisterPayloadHandlersEvent event) {
        PayloadRegistrar registrar = event.registrar(Palus.MOD_ID);
        
        // Clientbound payloads (server -> client)
        registrar.playToClient(
            SpawnSlashPayload.TYPE,
            SpawnSlashPayload.STREAM_CODEC,
            SpawnSlashPayload::handle
        );
        
        registrar.playToClient(
            SpawnImpactPayload.TYPE,
            SpawnImpactPayload.STREAM_CODEC,
            SpawnImpactPayload::handle
        );
        
        registrar.playToClient(
            TriggerCameraShakePayload.TYPE,
            TriggerCameraShakePayload.STREAM_CODEC,
            TriggerCameraShakePayload::handle
        );
        
        registrar.playToClient(
            SpawnProjectilePayload.TYPE,
            SpawnProjectilePayload.STREAM_CODEC,
            SpawnProjectilePayload::handle
        );
        
        // Serverbound payloads (client -> server) can be added here if needed
        
        LOGGER.info("Palus network payloads registered");
    }
}
