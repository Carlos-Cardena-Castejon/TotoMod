package com.toto.registry;

import com.toto.TotoMod;
import net.fabricmc.fabric.api.item.v1.FabricItemSettings;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;

public class ModItems {
    public static final Item MOTISH_LEAF = Registry.register(
            BuiltInRegistries.ITEM, TotoMod.id("motish_leaf"), new Item(new FabricItemSettings()));

    public static final Item MOTISH = Registry.register(
            BuiltInRegistries.ITEM, TotoMod.id("motish"), new Item(new FabricItemSettings()));

    // Item que coloca el bloque de la planta (como una flor o el pasto)
    public static final Item MOTISH_PLANT = Registry.register(
            BuiltInRegistries.ITEM, TotoMod.id("motish_plant"),
            new BlockItem(ModBlocks.MOTISH_PLANT, new FabricItemSettings()));

    public static void register() {
        ItemGroupEvents.modifyEntriesEvent(CreativeModeTabs.INGREDIENTS).register(entries -> {
            entries.accept(MOTISH_LEAF);
            entries.accept(MOTISH);
        });
        ItemGroupEvents.modifyEntriesEvent(CreativeModeTabs.NATURAL_BLOCKS).register(entries ->
                entries.accept(MOTISH_PLANT));
    }
}
