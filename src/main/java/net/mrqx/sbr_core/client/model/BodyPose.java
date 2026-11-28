package net.mrqx.sbr_core.client.model;

import com.mojang.blaze3d.vertex.PoseStack;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * 拔刀剑实体模型空间下的 {@code body} 根骨骼刚体姿态容器。
 * <p>
 * 在模型空间中（{@code Y = 0} 位于颈部轴心，{@code 16 px = 1.0} 模型单位），
 * {@code body} 根骨骼刚好以原点 {@code (0, 0, 0)} 为轴心：先施加 {@code offset / 16.0F} 平移，
 * 再施加 ZYX 旋转四元数，与 {@code LayerMainBlade} 的颈部轴心严格重合。
 */
public final class BodyPose {
    private static final float PIXEL_TO_MODEL_UNIT = 1.0F / 16.0F;

    private final Vector3f offsetPixels = new Vector3f();
    private final Vector3f rotationEuler = new Vector3f();
    private final Quaternionf rotationQuat = new Quaternionf();

    /**
     * 设置模型像素单位下的根偏移与弧度制欧拉角（{@code R_z * R_y * R_x} 对应 {@code ModelPart} 约定）。
     *
     * @param offsetPx 根偏移（像素单位，{@code +X} 左 / 模型正X，{@code +Y} 下，{@code +Z} 后）
     * @param rotRad   弧度制旋转角 {@code (xRot, yRot, zRot)}
     */
    public void set(Vector3f offsetPx, Vector3f rotRad) {
        this.offsetPixels.set(offsetPx);
        this.rotationEuler.set(rotRad);
        this.rotationQuat.identity().rotationZYX(rotRad.z, rotRad.y, rotRad.x);
    }

    /**
     * 重置为单位无变换姿态。
     */
    public void reset() {
        this.offsetPixels.zero();
        this.rotationEuler.zero();
        this.rotationQuat.identity();
    }

    /**
     * 将根骨骼刚体姿态施加到当前模型空间的 {@link PoseStack}。
     *
     * @param poseStack 模型空间矩阵栈
     */
    public void applyToPoseStack(PoseStack poseStack) {
        if (this.offsetPixels.x != 0.0F || this.offsetPixels.y != 0.0F || this.offsetPixels.z != 0.0F) {
            poseStack.translate(
                this.offsetPixels.x * PIXEL_TO_MODEL_UNIT,
                this.offsetPixels.y * PIXEL_TO_MODEL_UNIT,
                this.offsetPixels.z * PIXEL_TO_MODEL_UNIT
            );
        }
        if (this.rotationEuler.x != 0.0F || this.rotationEuler.y != 0.0F || this.rotationEuler.z != 0.0F) {
            poseStack.mulPose(this.rotationQuat);
        }
    }

    public Vector3f getOffsetPixels() {
        return this.offsetPixels;
    }

    public Vector3f getRotationEuler() {
        return this.rotationEuler;
    }

    public Quaternionf getRotationQuat() {
        return this.rotationQuat;
    }
}
