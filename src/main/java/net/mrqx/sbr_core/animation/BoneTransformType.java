package net.mrqx.sbr_core.animation;

/**
 * 骨骼变换分量类型（与具体动画库解耦）。
 */
public enum BoneTransformType {
    /**
     * 骨骼位置偏移（模型像素坐标系或根骨骼模型层坐标系）。
     */
    POSITION,
    /**
     * 骨骼欧拉旋转角（弧度制）。
     */
    ROTATION
}
