package com.toto.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.toto.TotoMod;
import com.toto.entity.TotoEntity;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

public class TotoRenderer extends HumanoidMobRenderer<TotoEntity, PlayerModel<TotoEntity>> {
    private static final ResourceLocation TROLL   = TotoMod.id("textures/entity/toto_troll.png");
    private static final ResourceLocation NEUTRAL = TotoMod.id("textures/entity/toto_neutral.png");
    private static final ResourceLocation CHILL   = TotoMod.id("textures/entity/toto_chill.png");

    public TotoRenderer(EntityRendererProvider.Context ctx) {
        // false = brazos de 4 px (Steve). true = Alex.
        super(ctx, new PlayerModel<>(ctx.bakeLayer(ModelLayers.PLAYER), false), 0.5f);
    }

    @Override
    public ResourceLocation getTextureLocation(TotoEntity toto) {
        return switch (toto.getMode()) {
            case TotoEntity.MODE_TROLL -> TROLL;
            case TotoEntity.MODE_CHILL -> CHILL;
            default -> NEUTRAL;
        };
    }

    /** Hinchado tipo creeper: se agranda y tiembla un poco antes de explotar. */
    @Override
    protected void scale(TotoEntity toto, PoseStack poseStack, float partialTick) {
        float swell = toto.getSwellProgress(partialTick);
        float pulse = 1.0F + Mth.sin(swell * 100.0F) * swell * 0.01F;
        swell = Mth.clamp(swell, 0.0F, 1.0F);
        swell *= swell;
        swell *= swell;
        float sx = (1.0F + swell * 0.4F) * pulse;
        float sy = (1.0F + swell * 0.1F) / pulse;
        poseStack.scale(sx, sy, sx);
    }
}