package net.mrqx.sbr_core.client.animation;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.geom.ModelPart;
import net.mrqx.sbr_core.animation.BoneTransformType;
import net.mrqx.sbr_core.animation.ISlashEntityAnimation;
import net.mrqx.sbr_core.client.model.BodyPose;
import org.joml.Vector3f;

/**
 * 客户端拔刀剑实体动画渲染采样契约（与 MMD 及 {@code playeranimator} 完全解耦）。
 */
public interface IClientEntityAnimation extends ISlashEntityAnimation {
    /**
     * 更新当前渲染帧的子帧插值进度（未乘倍速的真实 {@code [0, 1]} 偏置）并刷新骨骼采样缓存。
     *
     * @param tickDelta 渲染子帧偏置
     */
    void setTickDelta(float tickDelta);

    /**
     * 获取当前缓存的渲染子帧偏置。
     */
    float getTickDelta();

    /**
     * 采样指定逻辑骨骼在当前帧下的 3D 变换分量。
     *
     * @param modelOrBoneName 逻辑部件名（如 {@code "body"}, {@code "torso"}, {@code "head"}, {@code "leftArm"}, {@code "rightArm"} 等）
     * @param type            位置或旋转分量
     * @param baseValue       原版或初始基准值（模型像素坐标或弧度欧拉角）
     * @param dest            写入采样结果的向量
     * @return {@code dest} 自身
     */
    Vector3f sampleBoneTransform(String modelOrBoneName, BoneTransformType type, Vector3f baseValue, Vector3f dest);

    /**
     * 将当前动画帧变换直接驱动至指定的 {@link ModelPart}。
     *
     * @param partName 逻辑部件名
     * @param part     目标模型部件
     */
    void updatePart(String partName, ModelPart part);

    /**
     * 采样当前帧 {@code body} 根骨骼姿态并写入 {@link BodyPose}。
     *
     * @param baseBodyRot 躯干原版基准旋转（弧度）
     * @param outPose     输出的根姿态容器
     */
    void updateBodyPose(Vector3f baseBodyRot, BodyPose outPose);

    /**
     * 将当前帧 {@code body} 根骨骼刚体姿态直接施加到模型层空间的 {@link PoseStack}（供 {@code BladePoseSpace.PLAYER_BODY} 刀渲染层同步）。
     *
     * @param poseStack 模型层空间矩阵栈
     */
    void applyBodyTransform(PoseStack poseStack);

    @Override
    IClientEntityAnimation getClone();
}
