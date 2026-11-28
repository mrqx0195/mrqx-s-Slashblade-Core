package net.mrqx.sbr_core.animation;

import mods.flammpfeil.slashblade.registry.combo.motion.RootMotionSettings;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;

import javax.annotation.Nullable;

/**
 * 拔刀剑实体动画的双端安全顶层句柄接口。
 * <p>
 * 供 {@link net.mrqx.sbr_core.entity.ISlashBladeEntity} 在双端安全持有，不依赖任何客户端渲染类、
 * MMD（{@code jp.nyatla.nymmd.*}）或 {@code playeranimator} 类型。
 */
public interface ISlashEntityAnimation {
    /**
     * 获取动画资源定位符。
     */
    ResourceLocation getAnimationLocation();

    /**
     * 推进一个游戏刻（20Hz），在非循环动画到达末尾时自动停止。
     */
    void tick();

    /**
     * 从起点（{@code 0.0} 动画 tick）启动动画播放。
     */
    default void play() {
        this.play(0.0D);
    }

    /**
     * 以指定动画 tick 进度启动播放。
     *
     * @param initialAnimTicks 初始动画进度（tick）
     */
    void play(double initialAnimTicks);

    /**
     * 停止当前动画播放。
     */
    void stop();

    /**
     * 当前动画是否处于活动播放状态。
     */
    boolean isActive();

    /**
     * 获取当前已推进的动画 tick 进度。
     */
    double getCurrentTick();

    /**
     * 获取动画播放倍速。
     */
    double getSpeed();

    /**
     * 设置动画播放倍速。
     *
     * @param speed 播放倍速
     * @return 动画实例自身
     */
    ISlashEntityAnimation setSpeed(double speed);

    /**
     * 配置当前动画实例关联的实时根骨骼位移视觉抵消设置。
     *
     * @param rootMotion 根骨骼位移配置
     * @return 动画实例自身
     */
    ISlashEntityAnimation configureRootMotion(@Nullable RootMotionSettings rootMotion);

    /**
     * 锁定当前动画实例在剩余生命周期（含连段收招）内使用的根骨骼视觉抵消基准帧。
     *
     * @param originFrame 整段连招的起始基准帧
     * @return 动画实例自身
     */
    ISlashEntityAnimation latchVisualOriginFrame(double originFrame);

    /**
     * 绑定当前播放该动画的实体实例（内部弱引用持有）。
     *
     * @param entity 播放实体
     * @return 动画实例自身
     */
    ISlashEntityAnimation bindEntity(@Nullable LivingEntity entity);

    /**
     * 克隆出一个拥有独立播放状态的全新动画实例。
     */
    ISlashEntityAnimation getClone();
}
