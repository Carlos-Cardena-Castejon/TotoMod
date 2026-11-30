package com.toto;

import com.toto.entity.TotoEntity;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricEntityTypeBuilder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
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
		LOGGER.info("Hello Fabric world!");
	}

	public static ResourceLocation id(String path) {
		return new ResourceLocation(MOD_ID, path);
	}
}