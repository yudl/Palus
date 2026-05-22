package com.garous.palus.item;

import net.minecraft.world.item.Item;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

/**
 * Registry for all Palus items.
 */
public class PalusItems {
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems("palus");
    
    // Test sword - Exoblade
    public static final DeferredRegister.Item ENTRY_EXOBLADE = ITEMS.registerItem(
        "exoblade",
        ExobladeItem::new,
        new Item.Properties()
    );
    
    // Additional test VFX items will be added here
    
    public static void register(IEventBus modEventBus) {
        ITEMS.register(modEventBus);
    }
}
