package com.toto.client;

import com.toto.TotoMod;
import com.toto.registry.ModBlocks;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.blockrenderlayer.v1.BlockRenderLayerMap;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.minecraft.client.renderer.RenderType;

public class TotoModClient implements ClientModInitializer {
	@Override
	public void onInitializeClient() {
		EntityRendererRegistry.register(TotoMod.TOTO, TotoRenderer::new);
		BlockRenderLayerMap.INSTANCE.putBlock(ModBlocks.MOTISH_PLANT, RenderType.cutout());
	}
}