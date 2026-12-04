package com.toto.registry;

import com.toto.TotoMod;
import com.toto.block.MotishPlantBlock;
import net.fabricmc.fabric.api.object.builder.v1.block.FabricBlockSettings;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

public class ModBlocks {
    // Copia las propiedades del pasto bajo: sonido, rotura instantanea, sin colision
    public static final Block MOTISH_PLANT = Registry.register(
            BuiltInRegistries.BLOCK,
            TotoMod.id("motish_plant"),
            new MotishPlantBlock(FabricBlockSettings.copyOf(Blocks.GRASS))
    );

    // Llamar desde onInitialize para forzar el registro
    public static void register() {
    }
}
