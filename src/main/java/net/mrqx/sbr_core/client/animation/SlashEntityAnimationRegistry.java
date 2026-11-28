package net.mrqx.sbr_core.client.animation;

import com.google.common.collect.Maps;
import mods.flammpfeil.slashblade.SlashBlade;
import mods.flammpfeil.slashblade.init.DefaultResources;
import mods.flammpfeil.slashblade.registry.ComboStateRegistry;
import mods.flammpfeil.slashblade.registry.combo.ComboState;
import mods.flammpfeil.slashblade.registry.combo.motion.RootMotionApplier;
import mods.flammpfeil.slashblade.registry.combo.motion.RootMotionSettings;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import net.mrqx.sbr_core.MrqxSlashBladeCore;
import net.mrqx.sbr_core.client.animation.vmd.VmdSlashEntityAnimation;
import net.mrqx.sbr_core.compat.playeranim.PlayerAnimCompatBridge;
import net.mrqx.sbr_core.entity.ISlashBladeEntity;
import net.mrqx.sbr_core.events.client.SlashEntityAnimationInitEvent;
import net.neoforged.fml.ModList;

import javax.annotation.Nullable;
import java.util.Collections;
import java.util.Map;
import java.util.function.Supplier;

/**
 * 非玩家拔刀剑实体的客户端动画注册表与统一播放入口（对标 {@code PlayerAnimationOverrider}，与 MMD 解耦）。
 * <p>
 * 支持两种初始化来源：
 * <ol>
 *     <li>若安装了 {@code playeranimator}，通过 {@link PlayerAnimCompatBridge} 自动桥接所有已注册的 {@code VmdAnimation}（含附属 Mod 在 {@code PlayerAnimationInitEvent} 中注册的动作）；</li>
 *     <li>若未安装 {@code playeranimator}，仍会自动填充 {@code SlashBlade_Resharped} 内置默认连段 VMD 表；</li>
 *     <li>随后在 {@code sbr_core} Mod 总线上发布 {@link SlashEntityAnimationInitEvent}，供附属注册或覆盖专属实体动画。</li>
 * </ol>
 */
public final class SlashEntityAnimationRegistry {
    private static final ResourceLocation DEFAULT_PLAYER_MOTION = SlashBlade.prefix("model/pa/player_motion.vmd");
    
    private static final SlashEntityAnimationRegistry INSTANCE = new SlashEntityAnimationRegistry();
    
    public static SlashEntityAnimationRegistry getInstance() {
        return INSTANCE;
    }
    
    @Nullable
    private Map<ResourceLocation, Supplier<IClientEntityAnimation>> animations = null;
    
    private SlashEntityAnimationRegistry() {
    }
    
    public synchronized Map<ResourceLocation, Supplier<IClientEntityAnimation>> getAnimations() {
        if (this.animations == null) {
            this.animations = this.initAnimations();
        }
        return Collections.unmodifiableMap(this.animations);
    }
    
    /**
     * 获取指定连段的新动画实例（每次返回全新状态实例）。
     */
    @Nullable
    public IClientEntityAnimation createAnimation(ResourceLocation comboStateId) {
        if (this.animations == null) {
            this.animations = this.initAnimations();
        }
        Supplier<IClientEntityAnimation> factory = this.animations.get(comboStateId);
        return factory != null ? factory.get() : null;
    }
    
    /**
     * 为指定持刀实体启动对应 {@link ComboState} 的动画实例，统一配置倍速、{@link RootMotionSettings} 与连续收招基准帧锁存。
     *
     * @param slashEntity 目标拔刀剑实体
     * @param comboId     连段注册 ID
     * @param combo       连段定义
     * @param lagTicks    网络同步延迟补偿 tick（通常为 {@code 0}）
     */
    public void playOnEntity(ISlashBladeEntity slashEntity, ResourceLocation comboId, ComboState combo, int lagTicks) {
        IClientEntityAnimation anim = this.createAnimation(comboId);
        if (anim == null) {
            return;
        }
        LivingEntity living = slashEntity instanceof LivingEntity le ? le : null;
        double priorOrigin = living != null
            ? RootMotionApplier.getInstance().getClientVisualOriginFrame(living)
            : Double.NaN;
        
        double speed = combo.getSpeed();
        anim.setSpeed(speed);
        RootMotionSettings rm = combo.getRootMotion();
        anim.configureRootMotion(rm);
        if (rm.hasActiveAxis()) {
            double initFrame = rm.resolveStartFrame(combo.getStartFrame());
            double maxStep = Math.max(2.5D, 2.25D * 1.5D * Math.max(0.5D, speed));
            double fallbackOrigin = !Double.isNaN(priorOrigin) && initFrame > priorOrigin + 1.0e-4D
                ? priorOrigin
                : initFrame;
            if (living != null) {
                double currentOrigin = RootMotionApplier.getInstance().getClientVisualOriginFrame(living);
                if (!Double.isNaN(currentOrigin) && Math.abs(currentOrigin - initFrame) > 1.0e-4D) {
                    fallbackOrigin = currentOrigin;
                } else if (Double.isNaN(currentOrigin) && Math.abs(initFrame - fallbackOrigin) > maxStep * 32.0D) {
                    fallbackOrigin = initFrame;
                }
            }
            anim.latchVisualOriginFrame(rm.resolveVisualOriginFrame(fallbackOrigin));
        }
        anim.bindEntity(living);
        double startTicks = Math.max(0, lagTicks) * speed;
        anim.play(startTicks);
        slashEntity.setCurrentAnimation(anim);
        // 防止实体实现类在 setCurrentAnimation 中无参调用 play() 抹除初始进度
        if (startTicks > 0.0D) {
            anim.play(startTicks);
        }
    }
    
    private Map<ResourceLocation, Supplier<IClientEntityAnimation>> initAnimations() {
        Map<ResourceLocation, Supplier<IClientEntityAnimation>> map = Maps.newHashMap();
        registerBuiltinDefaults(map);
        if (ModList.get().isLoaded("playeranimator")) {
            PlayerAnimCompatBridge.populateFromPlayerAnimOverrider(map);
        }
        MrqxSlashBladeCore.postModBusEvent(new SlashEntityAnimationInitEvent(map));
        return map;
    }
    
    private static void registerBuiltinDefaults(Map<ResourceLocation, Supplier<IClientEntityAnimation>> map) {
        map.put(ComboStateRegistry.PIERCING.getId(), () -> new VmdSlashEntityAnimation(DefaultResources.testPLLocation, 1, 90, false));
        map.put(ComboStateRegistry.PIERCING_JUST.getId(), () -> new VmdSlashEntityAnimation(DefaultResources.testPLLocation, 34, 90, false));
        
        map.put(ComboStateRegistry.COMBO_A1_END2.getId(), () -> new VmdSlashEntityAnimation(DEFAULT_PLAYER_MOTION, 21, 41, false));
        map.put(ComboStateRegistry.COMBO_A1.getId(), () -> new VmdSlashEntityAnimation(DEFAULT_PLAYER_MOTION, 1, 41, false));
        map.put(ComboStateRegistry.COMBO_A2.getId(), () -> new VmdSlashEntityAnimation(DEFAULT_PLAYER_MOTION, 100, 151, false));
        map.put(ComboStateRegistry.COMBO_C.getId(), () -> new VmdSlashEntityAnimation(DEFAULT_PLAYER_MOTION, 400, 488, false));
        map.put(ComboStateRegistry.COMBO_A3.getId(), () -> new VmdSlashEntityAnimation(DEFAULT_PLAYER_MOTION, 200, 306, false));
        map.put(ComboStateRegistry.COMBO_A4.getId(), () -> new VmdSlashEntityAnimation(DEFAULT_PLAYER_MOTION, 500, 608, false));
        map.put(ComboStateRegistry.COMBO_A4_EX.getId(), () -> new VmdSlashEntityAnimation(DEFAULT_PLAYER_MOTION, 800, 894, false));
        map.put(ComboStateRegistry.COMBO_A5.getId(), () -> new VmdSlashEntityAnimation(DEFAULT_PLAYER_MOTION, 900, 1061, false));
        
        map.put(ComboStateRegistry.COMBO_B1.getId(), () -> new VmdSlashEntityAnimation(DEFAULT_PLAYER_MOTION, 700, 787, false));
        map.put(ComboStateRegistry.COMBO_B2.getId(), () -> new VmdSlashEntityAnimation(DEFAULT_PLAYER_MOTION, 710, 787, false));
        map.put(ComboStateRegistry.COMBO_B3.getId(), () -> new VmdSlashEntityAnimation(DEFAULT_PLAYER_MOTION, 710, 787, false));
        map.put(ComboStateRegistry.COMBO_B4.getId(), () -> new VmdSlashEntityAnimation(DEFAULT_PLAYER_MOTION, 710, 787, false));
        map.put(ComboStateRegistry.COMBO_B5.getId(), () -> new VmdSlashEntityAnimation(DEFAULT_PLAYER_MOTION, 710, 787, false));
        map.put(ComboStateRegistry.COMBO_B6.getId(), () -> new VmdSlashEntityAnimation(DEFAULT_PLAYER_MOTION, 710, 787, false));
        map.put(ComboStateRegistry.COMBO_B7.getId(), () -> new VmdSlashEntityAnimation(DEFAULT_PLAYER_MOTION, 710, 787, false));
        map.put(ComboStateRegistry.CIRCLE_SLASH.getId(), () -> new VmdSlashEntityAnimation(DEFAULT_PLAYER_MOTION, 725, 787, false));
        
        map.put(ComboStateRegistry.AERIAL_RAVE_A1.getId(), () -> new VmdSlashEntityAnimation(DEFAULT_PLAYER_MOTION, 1100, 1132, false).setBlendLegs(false));
        map.put(ComboStateRegistry.AERIAL_RAVE_A2.getId(), () -> new VmdSlashEntityAnimation(DEFAULT_PLAYER_MOTION, 1200, 1241, false).setBlendLegs(false));
        map.put(ComboStateRegistry.AERIAL_RAVE_A3.getId(), () -> new VmdSlashEntityAnimation(DEFAULT_PLAYER_MOTION, 1300, 1338, false).setBlendLegs(false));
        map.put(ComboStateRegistry.AERIAL_RAVE_B3.getId(), () -> new VmdSlashEntityAnimation(DEFAULT_PLAYER_MOTION, 1400, 1443, false).setBlendLegs(false));
        map.put(ComboStateRegistry.AERIAL_RAVE_B4.getId(), () -> new VmdSlashEntityAnimation(DEFAULT_PLAYER_MOTION, 1500, 1547, false).setBlendLegs(false));
        
        map.put(ComboStateRegistry.UPPERSLASH.getId(), () -> new VmdSlashEntityAnimation(DEFAULT_PLAYER_MOTION, 1600, 1693, false));
        map.put(ComboStateRegistry.UPPERSLASH_JUMP.getId(), () -> new VmdSlashEntityAnimation(DEFAULT_PLAYER_MOTION, 1700, 1717, false).setBlendLegs(false));
        
        map.put(ComboStateRegistry.AERIAL_CLEAVE.getId(), () -> new VmdSlashEntityAnimation(DEFAULT_PLAYER_MOTION, 1800, 1817, false).setBlendLegs(false));
        map.put(ComboStateRegistry.AERIAL_CLEAVE_LOOP.getId(), () -> new VmdSlashEntityAnimation(DEFAULT_PLAYER_MOTION, 1812, 1817, true).setBlendLegs(false));
        map.put(ComboStateRegistry.AERIAL_CLEAVE_LANDING.getId(), () -> new VmdSlashEntityAnimation(DEFAULT_PLAYER_MOTION, 1816, 1886, false));
        
        map.put(ComboStateRegistry.RAPID_SLASH.getId(), () -> new VmdSlashEntityAnimation(DEFAULT_PLAYER_MOTION, 2000, 2073, false).setBlendLegs(false));
        map.put(ComboStateRegistry.RAPID_SLASH_QUICK.getId(), () -> new VmdSlashEntityAnimation(DEFAULT_PLAYER_MOTION, 2000, 2073, false).setBlendLegs(false));
        map.put(ComboStateRegistry.RISING_STAR.getId(), () -> new VmdSlashEntityAnimation(DEFAULT_PLAYER_MOTION, 2100, 2147, false).setBlendLegs(false));
        
        map.put(ComboStateRegistry.JUDGEMENT_CUT.getId(), () -> new VmdSlashEntityAnimation(DEFAULT_PLAYER_MOTION, 1900, 1963, false).setBlendLegs(false));
        map.put(ComboStateRegistry.JUDGEMENT_CUT_SLASH_AIR.getId(), () -> new VmdSlashEntityAnimation(DEFAULT_PLAYER_MOTION, 1923, 1963, false).setBlendLegs(false));
        map.put(ComboStateRegistry.JUDGEMENT_CUT_SLASH_JUST.getId(), () -> new VmdSlashEntityAnimation(DEFAULT_PLAYER_MOTION, 1923, 1963, false).setBlendLegs(false));
        map.put(ComboStateRegistry.VOID_SLASH.getId(), () -> new VmdSlashEntityAnimation(DEFAULT_PLAYER_MOTION, 2200, 2299, false).setBlendLegs(false));
        
        map.put(ComboStateRegistry.SAKURA_END_LEFT.getId(), () -> new VmdSlashEntityAnimation(DEFAULT_PLAYER_MOTION, 1816, 1859, false).setBlendLegs(false));
        map.put(ComboStateRegistry.SAKURA_END_RIGHT.getId(), () -> new VmdSlashEntityAnimation(DEFAULT_PLAYER_MOTION, 204, 314, false).setBlendLegs(false));
        map.put(ComboStateRegistry.SAKURA_END_LEFT_AIR.getId(), () -> new VmdSlashEntityAnimation(DEFAULT_PLAYER_MOTION, 1300, 1328, false).setBlendLegs(false));
        map.put(ComboStateRegistry.SAKURA_END_RIGHT_AIR.getId(), () -> new VmdSlashEntityAnimation(DEFAULT_PLAYER_MOTION, 1200, 1241, false).setBlendLegs(false));
        map.put(ComboStateRegistry.DRIVE_HORIZONTAL.getId(), () -> new VmdSlashEntityAnimation(DEFAULT_PLAYER_MOTION, 400, 488, false));
        map.put(ComboStateRegistry.DRIVE_VERTICAL.getId(), () -> new VmdSlashEntityAnimation(DEFAULT_PLAYER_MOTION, 1600, 1693, false));
        map.put(ComboStateRegistry.WAVE_EDGE_VERTICAL.getId(), () -> new VmdSlashEntityAnimation(DEFAULT_PLAYER_MOTION, 1600, 1693, false));
        map.put(ComboStateRegistry.JUDGEMENT_CUT_END.getId(), () -> new VmdSlashEntityAnimation(DEFAULT_PLAYER_MOTION, 1923, 1963, false));
    }
}
