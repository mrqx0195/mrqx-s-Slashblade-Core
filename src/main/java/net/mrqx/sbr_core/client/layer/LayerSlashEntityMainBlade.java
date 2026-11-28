package net.mrqx.sbr_core.client.layer;

import com.mojang.blaze3d.vertex.PoseStack;
import mods.flammpfeil.slashblade.capability.slashblade.ISlashBladeState;
import mods.flammpfeil.slashblade.client.renderer.layers.LayerMainBlade;
import mods.flammpfeil.slashblade.registry.combo.BladePoseSpace;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.world.entity.LivingEntity;

import javax.annotation.Nullable;

/**
 * 基于 MMD {@code bladeholder.pmd} 的拔刀剑实体主刀渲染层（对标 {@code SlashBlade_Resharped} 的 {@link LayerMainBlade}）。
 */
public class LayerSlashEntityMainBlade<T extends LivingEntity, M extends EntityModel<T>>
    extends LayerMainBlade<T, M> implements ISlashEntityBladeLayer {

    public LayerSlashEntityMainBlade(RenderLayerParent<T, M> entityRendererIn) {
        super(entityRendererIn);
    }

    @Override
    public LayerSlashEntityMainBlade<T, M> initAsMainLayer() {
        super.initAsMainLayer();
        return this;
    }

    @Override
    public void setUserPose(
        PoseStack matrixStack,
        T entity,
        float partialTicks,
        @Nullable ISlashBladeState state,
        BladePoseSpace poseSpace
    ) {
        if (!ISlashEntityBladeLayer.applySlashEntityUserPose(matrixStack, entity, partialTicks, state, poseSpace)) {
            super.setUserPose(matrixStack, entity, partialTicks, state, poseSpace);
        }
    }
}
