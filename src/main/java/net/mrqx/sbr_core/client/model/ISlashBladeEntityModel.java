package net.mrqx.sbr_core.client.model;

import net.minecraft.client.model.geom.ModelPart;

import java.util.Map;

/**
 * 拔刀剑实体模型的客户端接口（与具体动画格式解耦）。
 * <p>
 * 实现此接口的模型只需持有一个 {@link BodyPose} 实例并提供 {@code ModelPart -> 逻辑部件名} 映射，
 * 即可由 {@link net.mrqx.sbr_core.client.utils.ModelUtils} 统一驱动任意 {@link net.mrqx.sbr_core.client.animation.IClientEntityAnimation}。
 */
public interface ISlashBladeEntityModel {
    /**
     * 获取躯干基准 {@link ModelPart}。
     */
    ModelPart getBody();

    /**
     * 获取模型空间下的根骨骼姿态容器。
     */
    BodyPose getBodyPose();

    /**
     * 获取 {@link ModelPart} 到逻辑骨骼/部件名（如 {@code "head"}, {@code "torso"},
     * {@code "leftArm"}/{@code "left arm"} 等）的映射表。
     */
    Map<ModelPart, String> getPartMap();
}
