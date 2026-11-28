package net.mrqx.sbr_core.client.layer;

import com.mojang.blaze3d.vertex.PoseStack;
import mods.flammpfeil.slashblade.capability.slashblade.ISlashBladeState;
import mods.flammpfeil.slashblade.client.renderer.layers.LayerSlashBlade;
import mods.flammpfeil.slashblade.registry.combo.BladePoseSpace;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.world.entity.LivingEntity;

import javax.annotation.Nullable;

/**
 * 与 MMD 解耦的拔刀剑实体渲染层抽象基类（对标 {@code SlashBlade_Resharped} 的 {@link LayerSlashBlade}）。
 * <p>
 * 负责副手/待机携带刀渲染、按 {@code ComboRoot} 分发绑定层以及 {@link net.mrqx.sbr_core.entity.ISlashBladeEntity}
 * 的 {@link BladePoseSpace} 姿态衔接，本身不引用任何 {@code jp.nyatla.nymmd.*} 类型。
 */
public abstract class LayerSlashEntityBladeBase<T extends LivingEntity, M extends EntityModel<T>>
    extends LayerSlashBlade<T, M> implements ISlashEntityBladeLayer {

    protected LayerSlashEntityBladeBase(RenderLayerParent<T, M> renderer) {
        super(renderer);
    }

    @Override
    public LayerSlashEntityBladeBase<T, M> initAsMainLayer() {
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
