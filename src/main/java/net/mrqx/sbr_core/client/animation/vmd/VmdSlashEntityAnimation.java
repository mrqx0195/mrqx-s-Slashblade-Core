package net.mrqx.sbr_core.client.animation.vmd;

import jp.nyatla.nymmd.MmdException;
import jp.nyatla.nymmd.MmdMotionPlayerGL2;
import jp.nyatla.nymmd.MmdPmdModelMc;
import jp.nyatla.nymmd.MmdVmdMotionMc;
import jp.nyatla.nymmd.core.PmdBone;
import jp.nyatla.nymmd.types.MmdVector3;
import mods.flammpfeil.slashblade.SlashBlade;
import mods.flammpfeil.slashblade.client.renderer.model.BladeMotionManager;
import mods.flammpfeil.slashblade.compat.playerAnim.VmdAnimation;
import mods.flammpfeil.slashblade.registry.combo.motion.RootMotionApplier;
import mods.flammpfeil.slashblade.registry.combo.motion.RootMotionManager;
import mods.flammpfeil.slashblade.registry.combo.motion.RootMotionSettings;
import mods.flammpfeil.slashblade.registry.combo.motion.RootMotionTrack;
import mods.flammpfeil.slashblade.util.TimeValueHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.mrqx.sbr_core.MrqxSlashBladeCore;
import net.mrqx.sbr_core.animation.BoneTransformType;
import net.mrqx.sbr_core.client.animation.SlashEntityAnimationBase;
import org.joml.Quaterniond;
import org.joml.Vector3d;
import org.joml.Vector3f;

import javax.annotation.Nullable;
import java.io.IOException;
import java.util.Map;

/**
 * 基于 MMD/VMD（{@code jp.nyatla.nymmd.*}）的实体动画客户端实现（对标 {@code SlashBlade_Resharped} 的 {@code VmdAnimation}）。
 * <p>
 * 唯一接触 {@code jp.nyatla.nymmd.*} 的实体动画子类：
 * <ul>
 *     <li>通过懒加载单例持有 {@code alex.pmd} 与 {@link MmdMotionPlayerGL2}；</li>
 *     <li>在 {@link #updateAnimation(float)} 中仅执行一次 {@link MmdMotionPlayerGL2#updateMotionBonesOnly(float)}，
 *     并将 7 个核心人形骨骼（{@code body}, {@code torso}, {@code head}, 四肢）快照缓存到本实例，彻底避免多实体交错污染与每帧重复解算；</li>
 *     <li>支持 {@link RootMotionSettings} 已提取根骨骼位移的精确视觉抵消；</li>
 *     <li>统一模型空间下的 {@code body} 根骨骼平移/旋转与部件采样约定。</li>
 * </ul>
 * <p>
 * Derived in part from SlashIllager's {@code VanillaConvertedVmdAnimation} by baguchi (MIT License).
 */
public class VmdSlashEntityAnimation extends SlashEntityAnimationBase {
    private static final float FINALIZE_PIXEL_SCALE = 2.0F;
    
    private static final Map<String, String> PART_TO_PMD_BONE = Map.of(
        "leftArm", "left arm",
        "rightArm", "right arm",
        "leftLeg", "left leg",
        "rightLeg", "right leg"
    );
    
    private static final String[] SNAPSHOT_BONE_NAMES = {
        "body", "torso", "head", "left arm", "right arm", "left leg", "right leg"
    };
    
    private static final class MmdHolder {
        @Nullable
        static final MmdPmdModelMc ALEX;
        @Nullable
        static final MmdMotionPlayerGL2 MOTION_PLAYER;
        
        static {
            MmdPmdModelMc tmpAlex = null;
            try {
                tmpAlex = new MmdPmdModelMc(SlashBlade.prefix("model/pa/alex.pmd"));
            } catch (IOException | MmdException e) {
                MrqxSlashBladeCore.LOGGER.warn("Failed to load slashblade:model/pa/alex.pmd", e);
            }
            ALEX = tmpAlex;
            
            MmdMotionPlayerGL2 tmpMp = null;
            if (ALEX != null) {
                tmpMp = new MmdMotionPlayerGL2();
                try {
                    tmpMp.setPmd(ALEX);
                } catch (MmdException e) {
                    MrqxSlashBladeCore.LOGGER.warn("Failed to bind alex.pmd to MmdMotionPlayerGL2", e);
                }
            }
            MOTION_PLAYER = tmpMp;
        }
    }
    
    private final float[][] snapshotPos = new float[SNAPSHOT_BONE_NAMES.length][3];
    private final double[][] snapshotQuat = new double[SNAPSHOT_BONE_NAMES.length][4];
    private final boolean[] snapshotValid = new boolean[SNAPSHOT_BONE_NAMES.length];
    
    private final Quaterniond quatScratch = new Quaterniond();
    private final Vector3d eulerScratch = new Vector3d();
    private final Vector3d rmBaseBuf = new Vector3d();
    private final Vector3d rmPrevBuf = new Vector3d();
    private final Vector3d rmCurrBuf = new Vector3d();
    private final Vector3d rmOutBuf = new Vector3d();
    private final Vector3d rmWindowBuf = new Vector3d();
    
    public VmdSlashEntityAnimation(ResourceLocation loc, double start, double end, boolean loop) {
        super(loc, start, end, loop);
    }
    
    @Override
    protected VmdSlashEntityAnimation createClone() {
        return new VmdSlashEntityAnimation(this.loc, this.start, this.end, this.loop);
    }
    
    @Override
    public VmdSlashEntityAnimation getClone() {
        return (VmdSlashEntityAnimation) super.getClone();
    }
    
    @Override
    public VmdSlashEntityAnimation setBlendArms(boolean blendArms) {
        super.setBlendArms(blendArms);
        return this;
    }
    
    @Override
    public VmdSlashEntityAnimation setBlendLegs(boolean blendLegs) {
        super.setBlendLegs(blendLegs);
        return this;
    }
    
    @Override
    public VmdSlashEntityAnimation setBlendTorso(boolean blendTorso) {
        super.setBlendTorso(blendTorso);
        return this;
    }
    
    @Override
    public VmdSlashEntityAnimation setBlendHead(boolean blendHead) {
        super.setBlendHead(blendHead);
        return this;
    }
    
    @Override
    public VmdSlashEntityAnimation setSpeed(double speed) {
        super.setSpeed(speed);
        return this;
    }
    
    private static int getSnapshotSlot(String pmdBoneName) {
        return switch (pmdBoneName) {
            case "body" -> 0;
            case "torso" -> 1;
            case "head" -> 2;
            case "left arm" -> 3;
            case "right arm" -> 4;
            case "left leg" -> 5;
            case "right leg" -> 6;
            default -> -1;
        };
    }
    
    @Override
    protected void updateAnimation(float scaledTickDelta) {
        MmdMotionPlayerGL2 mmp = MmdHolder.MOTION_PLAYER;
        if (mmp == null) {
            return;
        }
        
        double eofTime = 0.0D;
        MmdVmdMotionMc motion = BladeMotionManager.getInstance().getMotion(this.loc);
        if (motion != null) {
            try {
                mmp.setVmd(motion);
                eofTime = TimeValueHelper.getMSecFromFrames(motion.getMaxFrame());
            } catch (Exception e) {
                MrqxSlashBladeCore.LOGGER.warn("Failed to bind VMD {} for entity animation", this.loc, e);
                return;
            }
        } else if (!mmp.hasVmdMotion()) {
            return;
        }
        
        double time = TimeValueHelper.getMSecFromTicks((float) (this.currentTick + scaledTickDelta));
        if (!this.loop) {
            double clipSpanMs = TimeValueHelper.getMSecFromFrames((float) Math.abs(this.end - this.start));
            time = Math.min(clipSpanMs, time);
        }
        if (eofTime > 0.0D) {
            time = Math.min(eofTime, time);
        }
        time = TimeValueHelper.getMSecFromFrames((float) this.start) + time;
        
        try {
            mmp.updateMotionBonesOnly((float) time);
        } catch (MmdException e) {
            MrqxSlashBladeCore.LOGGER.warn("Failed to update VMD bones for {}", this.loc, e);
            return;
        }
        
        for (int i = 0; i < SNAPSHOT_BONE_NAMES.length; i++) {
            PmdBone bone = mmp.getBoneByName(SNAPSHOT_BONE_NAMES[i]);
            if (bone != null) {
                MmdVector3 pos = bone.m_vec3Position;
                this.snapshotPos[i][0] = pos.x;
                this.snapshotPos[i][1] = pos.y;
                this.snapshotPos[i][2] = pos.z;
                this.snapshotQuat[i][0] = bone.m_vec4Rotate.x;
                this.snapshotQuat[i][1] = bone.m_vec4Rotate.y;
                this.snapshotQuat[i][2] = bone.m_vec4Rotate.z;
                this.snapshotQuat[i][3] = bone.m_vec4Rotate.w;
                this.snapshotValid[i] = true;
            } else {
                this.snapshotValid[i] = false;
            }
        }
    }
    
    @Override
    public Vector3f sampleBoneTransform(String modelOrBoneName, BoneTransformType type, Vector3f baseValue, Vector3f dest) {
        this.ensurePrepared(this.currentTickDelta);
        
        String pmdBoneName = PART_TO_PMD_BONE.getOrDefault(modelOrBoneName, modelOrBoneName);
        int slot = getSnapshotSlot(pmdBoneName);
        if (slot < 0 || !this.snapshotValid[slot]) {
            return dest.set(baseValue);
        }
        
        switch (type) {
            case POSITION -> {
                double vx = this.snapshotPos[slot][0];
                double vy = this.snapshotPos[slot][1];
                double vz = this.snapshotPos[slot][2];
                if ("body".equals(pmdBoneName) && this.computeExtractedRootMotionVmd(this.currentTickDelta, this.rmOutBuf)) {
                    vx -= this.rmOutBuf.x;
                    vy -= this.rmOutBuf.y;
                    vz -= this.rmOutBuf.z;
                }
                return dest.set(
                    (float) (vx * FINALIZE_PIXEL_SCALE) + baseValue.x,
                    (float) (-vy * FINALIZE_PIXEL_SCALE) + baseValue.y,
                    (float) (vz * FINALIZE_PIXEL_SCALE) + baseValue.z
                );
            }
            case ROTATION -> {
                this.quatScratch.set(
                    this.snapshotQuat[slot][0],
                    this.snapshotQuat[slot][1],
                    this.snapshotQuat[slot][2],
                    this.snapshotQuat[slot][3]
                );
                quaternionToEulerZYX(this.quatScratch, this.eulerScratch);
                // 模型空间（经 LivingEntityRenderer S(-1, -1, 1) 后）：(-ex, +ey, -ez)
                return dest.set(
                    (float) (-this.eulerScratch.x) + baseValue.x,
                    (float) this.eulerScratch.y + baseValue.y,
                    (float) (-this.eulerScratch.z) + baseValue.z
                );
            }
        }
        return dest.set(baseValue);
    }
    
    /**
     * 计算当前渲染子帧下已被 {@link RootMotionApplier} 提取到实体世界坐标的 VMD {@code body} 位移量。
     */
    protected boolean computeExtractedRootMotionVmd(float tickDelta, Vector3d dest) {
        RootMotionSettings rm = this.rootMotionSettings;
        if (!rm.hasActiveAxis()) {
            return false;
        }
        ResourceLocation trackLoc = rm.motionLoc() != null ? rm.motionLoc() : this.loc;
        RootMotionTrack track = RootMotionManager.getInstance().getTrack(trackLoc, rm.boneName());
        if (track.isEmpty()) {
            return false;
        }
        
        double pt = Mth.clamp(tickDelta, 0.0F, 1.0F);
        LivingEntity bound = this.getBoundEntity();
        if (bound != null && RootMotionApplier.getInstance().getClientSampledFrameWindow(bound, this.rmWindowBuf)) {
            double originFrame = this.rmWindowBuf.x;
            double prevFrame = this.rmWindowBuf.y;
            double currFrame = this.rmWindowBuf.z;
            this.latchedVisualOriginFrame = originFrame;
            if (this.loop && currFrame < prevFrame) {
                track.sampleVmdPosition(originFrame, this.rmBaseBuf);
                track.sampleVmdPosition(currFrame, this.rmCurrBuf);
                this.rmCurrBuf.sub(this.rmBaseBuf, dest);
            } else {
                track.sampleVmdPosition(originFrame, this.rmBaseBuf);
                track.sampleVmdPosition(prevFrame, this.rmPrevBuf);
                track.sampleVmdPosition(currFrame, this.rmCurrBuf);
                this.rmPrevBuf.sub(this.rmBaseBuf);
                this.rmCurrBuf.sub(this.rmBaseBuf);
                this.rmPrevBuf.lerp(this.rmCurrBuf, pt, dest);
            }
        } else {
            double startFrame = rm.resolveStartFrame(this.start);
            double originFrame = !Double.isNaN(this.latchedVisualOriginFrame)
                ? this.latchedVisualOriginFrame
                : rm.resolveVisualOriginFrame(startFrame);
            double endFrame = rm.resolveEndFrame(this.end);
            double clipSpanFrames = Math.abs(endFrame - startFrame);
            double currAnimTicks = Math.max(0.0D, this.currentTick);
            double prevAnimTicks = Math.max(0.0D, currAnimTicks - this.speed);
            VmdAnimation.computeInterpolatedExtractedBodyVmd(
                track,
                originFrame,
                startFrame,
                clipSpanFrames,
                this.loop,
                prevAnimTicks,
                currAnimTicks,
                pt,
                this.rmBaseBuf,
                this.rmPrevBuf,
                this.rmCurrBuf,
                dest
            );
        }
        
        dest.set(
            rm.applyX() ? dest.x : 0.0D,
            rm.applyY() ? dest.y : 0.0D,
            rm.applyZ() ? dest.z : 0.0D
        );
        return true;
    }
    
    /**
     * 将四元数换算为 ZYX 顺序欧拉角（弧度）。
     */
    public static Vector3d quaternionToEulerZYX(Quaterniond qt, Vector3d dest) {
        Quaterniond n = qt.normalize();
        double wx = n.w * n.x;
        double wy = n.w * n.y;
        double wz = n.w * n.z;
        double xx = n.x * n.x;
        double xy = n.x * n.y;
        double xz = n.x * n.z;
        double yy = n.y * n.y;
        double yz = n.y * n.z;
        double zz = n.z * n.z;
        double m00 = 1.0D - 2.0D * (yy + zz);
        double m01 = 2.0D * (xy + wz);
        double m02 = 2.0D * (xz - wy);
        double m12 = 2.0D * (yz + wx);
        double m22 = 1.0D - 2.0D * (xx + yy);
        dest.z = Math.atan2(m01, m00);
        dest.y = Math.asin(Mth.clamp(-m02, -1.0D, 1.0D));
        dest.x = Math.atan2(m12, m22);
        return dest;
    }
}
