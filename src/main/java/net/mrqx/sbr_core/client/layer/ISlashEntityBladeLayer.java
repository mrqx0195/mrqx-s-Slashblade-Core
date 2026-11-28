package net.mrqx.sbr_core.client.layer;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import mods.flammpfeil.slashblade.capability.slashblade.ISlashBladeState;
import mods.flammpfeil.slashblade.event.client.UserPoseOverrider;
import mods.flammpfeil.slashblade.registry.combo.BladePoseSpace;
import net.minecraft.world.entity.LivingEntity;
import net.mrqx.sbr_core.animation.ISlashEntityAnimation;
import net.mrqx.sbr_core.client.animation.IClientEntityAnimation;
import net.mrqx.sbr_core.entity.ISlashBladeEntity;

import javax.annotation.Nullable;

/**
 * 面向 {@link ISlashBladeEntity} 的拔刀剑渲染层标记与通用姿态桥接接口（不依赖任何 MMD 类型）。
 * <p>
 * 实现此接口的 {@link mods.flammpfeil.slashblade.client.renderer.layers.LayerSlashBlade} 子类会自动绕过
 * {@code RENDER_LAYER_BLACKLIST}，并统一处理 {@link IClientEntityAnimation} 与 {@link BladePoseSpace} 的矩阵衔接。
 */
public interface ISlashEntityBladeLayer {
    /**
     * 为 {@link ISlashBladeEntity} 处理主刀渲染矩阵的姿态衔接。
     *
     * @return 若已按 {@link ISlashBladeEntity} 处理完毕则返回 {@code true}，否则返回 {@code false} 交由父类处理
     */
    static boolean applySlashEntityUserPose(
        PoseStack matrixStack,
        LivingEntity entity,
        float partialTicks,
        @Nullable ISlashBladeState state,
        BladePoseSpace poseSpace
    ) {
        if (!(entity instanceof ISlashBladeEntity slashBladeEntity)) {
            return false;
        }
        ISlashEntityAnimation rawAnim = slashBladeEntity.getCurrentAnimation();
        if (rawAnim instanceof IClientEntityAnimation clientAnim && clientAnim.isActive()) {
            clientAnim.setTickDelta(partialTicks);
            if (poseSpace == BladePoseSpace.PLAYER_BODY) {
                clientAnim.applyBodyTransform(matrixStack);
            }
            return true;
        }
        float comboRot = state != null
            ? UserPoseOverrider.getInterpolatedComboRotation(state, entity, partialTicks)
            : UserPoseOverrider.getInterpolatedComboRotation(entity, partialTicks);
        if (comboRot != 0.0F) {
            matrixStack.mulPose(Axis.YP.rotationDegrees(comboRot));
        }
        return true;
    }
}
