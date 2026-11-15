package net.mrqx.sbr_core.client.renderer.entity;

import com.google.common.collect.ImmutableMap;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import mods.flammpfeil.slashblade.capability.concentrationrank.IConcentrationRank.ConcentrationRanks;
import mods.flammpfeil.slashblade.client.renderer.model.BladeModelManager;
import mods.flammpfeil.slashblade.client.renderer.model.obj.Face;
import mods.flammpfeil.slashblade.client.renderer.model.obj.WavefrontObject;
import mods.flammpfeil.slashblade.client.renderer.util.BladeRenderState;
import mods.flammpfeil.slashblade.client.renderer.util.MSAutoCloser;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import net.mrqx.sbr_core.MrqxSlashBladeCore;
import net.mrqx.sbr_core.entity.EntityAdvanceSlashEffect;
import net.mrqx.sbr_core.events.AdvanceSlashEffectRenderConsumerRegistryEvent;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;

import java.util.Map;

@OnlyIn(Dist.CLIENT)
public class RendererAdvanceSlashEffect extends EntityRenderer<EntityAdvanceSlashEffect> {
    public final Map<ResourceLocation, AdvanceSlashEffectRenderConsumer> renderConsumers;
    
    public RendererAdvanceSlashEffect(EntityRendererProvider.Context context) {
        super(context);
        AdvanceSlashEffectRenderConsumerRegistryEvent event = MrqxSlashBladeCore.postModBusEvent(new AdvanceSlashEffectRenderConsumerRegistryEvent());
        this.renderConsumers = ImmutableMap.copyOf(event != null ? event.getConsumers() : ImmutableMap.of());
    }
    
    @Override
    public void render(EntityAdvanceSlashEffect entity, float entityYRot, float partialTick, PoseStack matrixStackIn, MultiBufferSource bufferIn, int packedLightIn) {
        this.renderConsumers.getOrDefault(entity.getRenderConsumerId(), AdvanceSlashEffectRenderConsumer.DEFAULT)
            .render(this, entity, entityYRot, partialTick, matrixStackIn, bufferIn, packedLightIn);
    }
    
    @Override
    public ResourceLocation getTextureLocation(EntityAdvanceSlashEffect entity) {
        return entity.getTextureLocation();
    }
    
    @FunctionalInterface
    public interface AdvanceSlashEffectRenderConsumer {
        AdvanceSlashEffectRenderConsumer DEFAULT = (renderer, entity, entityYRot, partialTick, matrixStackIn, bufferIn, packedLightIn) -> {
            try (MSAutoCloser ignored = MSAutoCloser.pushMatrix(matrixStackIn)) {
                matrixStackIn.mulPose(Axis.YP.rotationDegrees(-Mth.lerp(partialTick, entity.yRotO, entity.getYRot()) - 90.0F));
                matrixStackIn.mulPose(Axis.ZP.rotationDegrees(Mth.lerp(partialTick, entity.xRotO, entity.getXRot())));
                matrixStackIn.mulPose(Axis.XP.rotationDegrees(entity.getRotationRoll()));
                
                WavefrontObject model = BladeModelManager.getInstance().getModel(entity.getModelLocation());
                
                int lifetime = entity.getLifetime();
                
                float progress = Math.min(lifetime, (entity.tickCount + partialTick)) / lifetime;
                
                double deathTime = lifetime;
                // double baseAlpha = Math.sin(Math.PI * 0.5 * (Math.min(deathTime, Math.max(0,
                // (lifetime - (entity.ticksExisted) - partialTick))) / deathTime));
                double baseAlpha = (Math.clamp(lifetime - (entity.tickCount) - partialTick, 0, deathTime) / deathTime);
                baseAlpha = -Math.pow(baseAlpha - 1, 4.0) + 1.0;
                
                // baseAlpha = Math.sin(-Math.PI + Math.PI * 2 * progress) * 0.5f + 0.5f;
                // baseAlpha = Math.sin(Math.PI * progress);
                
                // time
                matrixStackIn.mulPose(Axis.YP.rotationDegrees(entity.getRotationOffset() - 135.0F * progress));
                
                matrixStackIn.scale(1, 0.25f, 1);
                
                float baseScale = 1.2f;
                matrixStackIn.scale(baseScale, baseScale, baseScale);
                
                float yscale = 0.03f;
                float scale = entity.getBaseSize() * Mth.lerp(progress, 0.03f, 0.035f);
                
                int color = entity.getColor() & 0xFFFFFF;
                
                ConcentrationRanks rank = entity.getRankCode();
                
                ResourceLocation rl = renderer.getTextureLocation(entity);
                
                // baseAlpha = 1.0f;
                int alpha = ((0xFF & (int) (0xFF * baseAlpha)) << 24);
                
                if (rank != null) {
                    // rank color overwrite
                    if (rank.level < ConcentrationRanks.C.level) {
                        color = 0x555555;
                    }
                    
                    // black alpha insidee
                    if (ConcentrationRanks.S.level <= rank.level) {
                        try (MSAutoCloser ignored1 = MSAutoCloser.pushMatrix(matrixStackIn)) {
                            float windscale = entity.getBaseSize() * Mth.lerp(progress, 0.035f, 0.03f);
                            matrixStackIn.scale(windscale, yscale, windscale);
                            Face.setAlphaOverride(Face.alphaOverrideYZZ);
                            Face.setUvOperator(1, 1, 0, -0.8f + progress * 0.3f);
                            BladeRenderState.setCol(0x222222 | alpha);
                            BladeRenderState.renderOverridedColorWrite(ItemStack.EMPTY, model, "base", rl, matrixStackIn, bufferIn, packedLightIn);
                        }
                    }
                    
                    // color alpha base
                    if (ConcentrationRanks.D.level <= rank.level) {
                        try (MSAutoCloser ignored1 = MSAutoCloser.pushMatrix(matrixStackIn)) {
                            matrixStackIn.scale(scale, yscale, scale);
                            Face.setAlphaOverride(Face.alphaOverrideYZZ);
                            Face.setUvOperator(1, 1, 0, -0.35f + progress * -0.15f);
                            BladeRenderState.setCol(color | alpha);
                            BladeRenderState.renderOverridedColorWrite(ItemStack.EMPTY, model, "base", rl, matrixStackIn, bufferIn, packedLightIn);
                        }
                    }
                    
                    // white add outside
                    if (ConcentrationRanks.B.level <= rank.level) {
                        try (MSAutoCloser ignored1 = MSAutoCloser.pushMatrix(matrixStackIn)) {
                            float windscale = entity.getBaseSize() * Mth.lerp(progress, 0.03f, 0.0375f);
                            matrixStackIn.scale(windscale, yscale, windscale);
                            Face.setAlphaOverride(Face.alphaOverrideYZZ);
                            Face.setUvOperator(1, 1, 0, -0.5f + progress * -0.2f);
                            BladeRenderState.setCol(0x404040 | alpha);
                            BladeRenderState.renderOverridedLuminous(ItemStack.EMPTY, model, "base", rl, matrixStackIn, bufferIn, packedLightIn);
                        }
                    }
                }
                
                // color add base
                try (MSAutoCloser ignored1 = MSAutoCloser.pushMatrix(matrixStackIn)) {
                    matrixStackIn.scale(scale, yscale, scale);
                    Face.setAlphaOverride(Face.alphaOverrideYZZ);
                    Face.setUvOperator(1, 1, 0, -0.35f + progress * -0.15f);
                    BladeRenderState.setCol(color | alpha);
                    BladeRenderState.renderOverridedLuminous(ItemStack.EMPTY, model, "base", rl, matrixStackIn, bufferIn, packedLightIn);
                }
            }
        };
        
        void render(RendererAdvanceSlashEffect renderer, EntityAdvanceSlashEffect entity, float entityYRot, float partialTick, PoseStack matrixStackIn, MultiBufferSource bufferIn, int packedLightIn);
    }
}