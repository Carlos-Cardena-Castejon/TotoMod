package com.toto;

import com.toto.entity.TotoEntity;
import com.toto.registry.ModBlocks;
import com.toto.registry.ModItems;
import com.toto.registry.ModSounds;
import com.toto.world.TotoSummonStructure;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.biome.v1.BiomeModifications;
import net.fabricmc.fabric.api.biome.v1.BiomeSelectors;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricEntityTypeBuilder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.level.levelgen.GenerationStep;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class TotoMod implements ModInitializer {
	public static final String MOD_ID = "totomod";
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	public static final EntityType<TotoEntity> TOTO = Registry.register(
			BuiltInRegistries.ENTITY_TYPE,
			id("toto"),
			FabricEntityTypeBuilder.create(MobCategory.CREATURE, TotoEntity::new)
					.dimensions(EntityDimensions.fixed(0.6F, 1.8F))
					.build()
	);

	@Override
	public void onInitialize() {
		FabricDefaultAttributeRegistry.register(TOTO, TotoEntity.createAttributes());

		// Registros (el orden importa poco, pero todos deben estar aqui)
		ModBlocks.register();
		ModItems.register();
		ModSounds.register();

		// Invocacion de Toto con la estructura de lana
		TotoSummonStructure.register();

		// La planta de motish aparece sola en pasto (solo en chunks nuevos)
		BiomeModifications.addFeature(
				BiomeSelectors.foundInOverworld(),
				GenerationStep.Decoration.VEGETAL_DECORATION,
				ResourceKey.create(Registries.PLACED_FEATURE, id("motish_patch"))
		);

		LOGGER.info("TotoMod initialized.");
	}

	public static ResourceLocation id(String path) {
		return new ResourceLocation(MOD_ID, path);
	}
}
