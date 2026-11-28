package net.mrqx.sbr_core.client.utils;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.world.entity.LivingEntity;
import net.mrqx.sbr_core.animation.ISlashEntityAnimation;
import net.mrqx.sbr_core.client.animation.IClientEntityAnimation;
import net.mrqx.sbr_core.client.model.ISlashBladeEntityModel;
import net.mrqx.sbr_core.entity.ISlashBladeEntity;
import org.joml.Vector3f;

import java.util.Map;
import java.util.function.Consumer;

/**
 * 模型渲染工具类（与具体动画后端解耦）。
 */
public final class ModelUtils {
    private static final Vector3f BODY_ROT_SCRATCH = new Vector3f();

    private ModelUtils() {
    }

    /**
     * 在模型空间施加 {@code body} 根骨骼刚体姿态后执行模型渲染。
     */
    public static void processSlashModel(PoseStack poseStack, ISlashBladeEntityModel model, Consumer<PoseStack> renderAction) {
        poseStack.pushPose();
        model.getBodyPose().applyToPoseStack(poseStack);
        renderAction.accept(poseStack);
        poseStack.popPose();
    }

    /**
     * 处理幼年人形模型的缩放与位置偏移，分别渲染头部和身体。
     */
    public static void processYoungHumanoidModel(PoseStack poseStack, Consumer<PoseStack> headRenderAction, Consumer<PoseStack> bodyRenderAction) {
        poseStack.pushPose();
        float f = 0.75F;
        poseStack.scale(f, f, f);
        poseStack.translate(0.0F, 1.0F, 0.0F);
        headRenderAction.accept(poseStack);
        poseStack.popPose();
        poseStack.pushPose();
        float f1 = 0.5F;
        poseStack.scale(f1, f1, f1);
        poseStack.translate(0.0F, 1.5F, 0.0F);
        bodyRenderAction.accept(poseStack);
        poseStack.popPose();
    }

    /**
     * 驱动实体客户端骨骼动画：单次更新根骨骼姿态与各注册部件，并在存在 {@code hat} 外层部件时自动从 {@code head} 同步。
     */
    public static <T extends LivingEntity & ISlashBladeEntity,
        U extends EntityModel<T> & ISlashBladeEntityModel> void processAnimation(T entity, U model) {
        ISlashEntityAnimation rawAnim = entity.getCurrentAnimation();
        if (rawAnim instanceof IClientEntityAnimation animation && animation.isActive()) {
            ModelPart bodyPart = model.getBody();
            BODY_ROT_SCRATCH.set(bodyPart.xRot, bodyPart.yRot, bodyPart.zRot);
            animation.updateBodyPose(BODY_ROT_SCRATCH, model.getBodyPose());

            ModelPart humanoidHat = model instanceof HumanoidModel<?> hm ? hm.hat : null;
            for (Map.Entry<ModelPart, String> entry : model.getPartMap().entrySet()) {
                ModelPart part = entry.getKey();
                if (part == humanoidHat) {
                    continue;
                }
                animation.updatePart(entry.getValue(), part);
            }
            if (humanoidHat != null) {
                humanoidHat.copyFrom(((HumanoidModel<?>) model).head);
            }
        } else {
            model.getBodyPose().reset();
        }
    }
}
