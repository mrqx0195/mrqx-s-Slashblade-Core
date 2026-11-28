package net.mrqx.sbr_core.client.animation;

import com.mojang.blaze3d.vertex.PoseStack;
import mods.flammpfeil.slashblade.registry.combo.motion.RootMotionSettings;
import mods.flammpfeil.slashblade.util.TimeValueHelper;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import net.mrqx.sbr_core.animation.BoneTransformType;
import net.mrqx.sbr_core.client.model.BodyPose;
import org.joml.Vector3f;

import javax.annotation.Nullable;
import java.lang.ref.WeakReference;
import java.util.Map;
import java.util.Set;

/**
 * 拔刀剑实体动画的客户端抽象基类（对标 {@code SlashBlade_Resharped} 的 {@code PlayerAnimationBase}，与 MMD 完全解耦）。
 * <p>
 * 负责维护与具体动画格式无关的通用状态机：起止帧与总长换算、播放/停止/计 tick、循环回绕、倍速、
 * 四肢/躯干/头部混合开关、基于 {@link ModelPart#getInitialPose()} 的纯净基准轴心还原、
 * {@link RootMotionSettings} 基准帧锁存及渲染帧去重缓存。
 * 具体骨骼数据采样由子类（如 {@link net.mrqx.sbr_core.client.animation.vmd.VmdSlashEntityAnimation}）实现。
 */
public abstract class SlashEntityAnimationBase implements IClientEntityAnimation {
    protected static final Map<String, String> CANONICAL_PART_ALIASES = Map.of(
        "left arm", "leftArm",
        "right arm", "rightArm",
        "left leg", "leftLeg",
        "right leg", "rightLeg"
    );
    protected static final Set<String> ARM_PARTS = Set.of("leftArm", "rightArm", "left arm", "right arm");
    protected static final Set<String> LEG_PARTS = Set.of("leftLeg", "rightLeg", "left leg", "right leg");

    protected final ResourceLocation loc;
    protected final double start;
    protected final double end;
    protected final double span;
    protected double speed = 1.0D;
    protected boolean loop;

    protected boolean blendArms = false;
    protected boolean blendLegs = true;
    protected boolean blendTorso = false;
    protected boolean blendHead = true;

    protected RootMotionSettings rootMotionSettings = RootMotionSettings.DISABLED;
    protected double latchedVisualOriginFrame = Double.NaN;

    @Nullable
    protected WeakReference<LivingEntity> ownerEntityRef = null;

    protected double currentTick = 0.0D;
    protected float currentTickDelta = 0.0F;
    protected double lastCachedTick = -1.0D;
    protected float lastCachedPartial = -1.0F;
    protected boolean isRunning = true;

    private final Vector3f scratchBase = new Vector3f();
    private final Vector3f scratchOut = new Vector3f();
    private final Vector3f scratchBodyPos = new Vector3f();
    private final Vector3f scratchBodyRot = new Vector3f();
    private final BodyPose scratchBodyPose = new BodyPose();

    protected SlashEntityAnimationBase(ResourceLocation loc, double start, double end, boolean loop) {
        this.loc = loc;
        this.start = start;
        this.end = end;
        this.span = TimeValueHelper.getTicksFromFrames((float) Math.abs(end - start));
        this.loop = loop;
    }

    @Override
    public ResourceLocation getAnimationLocation() {
        return this.loc;
    }

    public double getStartFrame() {
        return this.start;
    }

    public double getEndFrame() {
        return this.end;
    }

    public double getSpanTicks() {
        return this.span;
    }

    public boolean isLoop() {
        return this.loop;
    }

    @Override
    public void tick() {
        if (this.isRunning) {
            this.currentTick += this.speed;
            if (this.span <= this.currentTick) {
                if (this.loop && this.span > 0.0D) {
                    this.currentTick -= this.span;
                } else {
                    this.stop();
                }
            }
        }
    }

    @Override
    public void play(double initialAnimTicks) {
        this.currentTick = Math.max(0.0D, initialAnimTicks);
        this.lastCachedTick = -1.0D;
        this.lastCachedPartial = -1.0F;
        this.isRunning = true;
    }

    @Override
    public void stop() {
        this.isRunning = false;
    }

    @Override
    public boolean isActive() {
        return this.isRunning;
    }

    @Override
    public double getCurrentTick() {
        return this.currentTick;
    }

    @Override
    public double getSpeed() {
        return this.speed;
    }

    @Override
    public SlashEntityAnimationBase setSpeed(double speed) {
        this.speed = speed;
        return this;
    }

    public boolean isBlendArms() {
        return this.blendArms;
    }

    public SlashEntityAnimationBase setBlendArms(boolean blendArms) {
        this.blendArms = blendArms;
        return this;
    }

    public boolean isBlendLegs() {
        return this.blendLegs;
    }

    public SlashEntityAnimationBase setBlendLegs(boolean blendLegs) {
        this.blendLegs = blendLegs;
        return this;
    }

    public boolean isBlendTorso() {
        return this.blendTorso;
    }

    public SlashEntityAnimationBase setBlendTorso(boolean blendTorso) {
        this.blendTorso = blendTorso;
        return this;
    }

    public boolean isBlendHead() {
        return this.blendHead;
    }

    public SlashEntityAnimationBase setBlendHead(boolean blendHead) {
        this.blendHead = blendHead;
        return this;
    }

    public RootMotionSettings getRootMotionSettings() {
        return this.rootMotionSettings;
    }

    @Override
    public SlashEntityAnimationBase configureRootMotion(@Nullable RootMotionSettings rootMotion) {
        this.rootMotionSettings = rootMotion != null ? rootMotion : RootMotionSettings.DISABLED;
        if (this.rootMotionSettings.visualOriginFrame() >= 0.0D) {
            this.latchedVisualOriginFrame = this.rootMotionSettings.visualOriginFrame();
        }
        return this;
    }

    @Override
    public SlashEntityAnimationBase latchVisualOriginFrame(double originFrame) {
        this.latchedVisualOriginFrame = originFrame;
        return this;
    }

    @Override
    public SlashEntityAnimationBase bindEntity(@Nullable LivingEntity entity) {
        this.ownerEntityRef = entity != null ? new WeakReference<>(entity) : null;
        return this;
    }

    @Nullable
    public LivingEntity getBoundEntity() {
        return this.ownerEntityRef != null ? this.ownerEntityRef.get() : null;
    }

    @Override
    public void setTickDelta(float tickDelta) {
        this.currentTickDelta = tickDelta;
        this.ensurePrepared(tickDelta);
    }

    @Override
    public float getTickDelta() {
        return this.currentTickDelta;
    }

    /**
     * 在同一 {@code (currentTick, tickDelta)} 渲染帧内仅执行一次底层骨骼求值。
     */
    public final void ensurePrepared(float tickDelta) {
        this.currentTickDelta = tickDelta;
        if (this.currentTick == this.lastCachedTick
            && Float.floatToIntBits(tickDelta) == Float.floatToIntBits(this.lastCachedPartial)) {
            return;
        }
        this.lastCachedTick = this.currentTick;
        this.lastCachedPartial = tickDelta;
        this.updateAnimation((float) (tickDelta * this.speed));
    }

    /**
     * 判断指定逻辑部件是否应叠加原版模型的基准位姿。
     */
    protected boolean shouldBlendPart(String partName) {
        String canonical = CANONICAL_PART_ALIASES.getOrDefault(partName, partName);
        if ("torso".equals(canonical) || "body".equals(canonical)) {
            return this.blendTorso;
        }
        if ("head".equals(canonical)) {
            return this.blendHead;
        }
        if (ARM_PARTS.contains(partName)) {
            return this.blendArms;
        }
        if (LEG_PARTS.contains(partName)) {
            return this.blendLegs;
        }
        return true;
    }

    /**
     * 将弧度角规范化到 {@code [-PI, PI]} 区间。
     */
    protected static float wrapRadians(float radians) {
        float wrapped = (radians + (float) Math.PI) % ((float) (Math.PI * 2.0D));
        if (wrapped < 0.0F) {
            wrapped += (float) (Math.PI * 2.0D);
        }
        return wrapped - (float) Math.PI;
    }

    @Override
    public void updatePart(String partName, ModelPart part) {
        this.ensurePrepared(this.currentTickDelta);

        boolean blend = this.shouldBlendPart(partName);
        PartPose initial = part.getInitialPose();
        if (blend) {
            this.scratchBase.set(part.x, part.y, part.z);
        } else {
            this.scratchBase.set(initial.x, initial.y, initial.z);
        }
        this.sampleBoneTransform(partName, BoneTransformType.POSITION, this.scratchBase, this.scratchOut);
        part.x = this.scratchOut.x;
        part.y = this.scratchOut.y;
        part.z = this.scratchOut.z;

        if (blend) {
            this.scratchBase.set(wrapRadians(part.xRot), wrapRadians(part.yRot), wrapRadians(part.zRot));
        } else {
            this.scratchBase.set(initial.xRot, initial.yRot, initial.zRot);
        }
        this.sampleBoneTransform(partName, BoneTransformType.ROTATION, this.scratchBase, this.scratchOut);
        part.setRotation(this.scratchOut.x, this.scratchOut.y, this.scratchOut.z);
    }

    @Override
    public void updateBodyPose(Vector3f baseBodyRot, BodyPose outPose) {
        this.ensurePrepared(this.currentTickDelta);
        this.scratchBase.zero();
        this.sampleBoneTransform("body", BoneTransformType.POSITION, this.scratchBase, this.scratchBodyPos);

        if (this.blendTorso) {
            this.scratchBase.set(
                wrapRadians(baseBodyRot.x),
                wrapRadians(baseBodyRot.y),
                wrapRadians(baseBodyRot.z)
            );
        } else {
            this.scratchBase.zero();
        }
        this.sampleBoneTransform("body", BoneTransformType.ROTATION, this.scratchBase, this.scratchBodyRot);
        outPose.set(this.scratchBodyPos, this.scratchBodyRot);
    }

    @Override
    public void applyBodyTransform(PoseStack poseStack) {
        this.scratchBase.zero();
        this.updateBodyPose(this.scratchBase, this.scratchBodyPose);
        this.scratchBodyPose.applyToPoseStack(poseStack);
    }

    @Override
    public SlashEntityAnimationBase getClone() {
        SlashEntityAnimationBase clone = this.createClone();
        clone.setBlendArms(this.blendArms);
        clone.setBlendLegs(this.blendLegs);
        clone.setBlendTorso(this.blendTorso);
        clone.setBlendHead(this.blendHead);
        clone.setSpeed(this.speed);
        clone.configureRootMotion(this.rootMotionSettings);
        clone.latchedVisualOriginFrame = this.latchedVisualOriginFrame;
        clone.bindEntity(this.getBoundEntity());
        return clone;
    }

    /**
     * 创建不带运行时可变缓存的同配置新实例。
     */
    protected abstract SlashEntityAnimationBase createClone();

    /**
     * 更新底层动画播放器至 {@code currentTick + scaledTickDelta} 对应的时刻。
     *
     * @param scaledTickDelta 已乘 {@code speed} 的渲染子帧偏置
     */
    protected abstract void updateAnimation(float scaledTickDelta);
}
