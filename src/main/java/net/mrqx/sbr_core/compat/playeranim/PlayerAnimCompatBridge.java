package net.mrqx.sbr_core.compat.playeranim;

import dev.kosmx.playerAnim.api.layered.IAnimation;
import mods.flammpfeil.slashblade.compat.playerAnim.PlayerAnimationOverrider;
import mods.flammpfeil.slashblade.compat.playerAnim.VmdAnimation;
import mods.flammpfeil.slashblade.registry.combo.motion.RootMotionSettings;
import net.minecraft.resources.ResourceLocation;
import net.mrqx.sbr_core.MrqxSlashBladeCore;
import net.mrqx.sbr_core.client.animation.IClientEntityAnimation;
import net.mrqx.sbr_core.client.animation.vmd.VmdSlashEntityAnimation;
import net.mrqx.sbr_core.mixin.compat.playeranimation.AccessorPlayerAnimationBase;

import java.util.Map;
import java.util.function.Supplier;

/**
 * {@code playeranimator} 可选桥接器：仅在安装了 {@code playeranimator} 时由反射/门控调用，
 * 将 {@link PlayerAnimationOverrider} 中注册的所有 {@link VmdAnimation} 工厂自动映射为非玩家实体可用的 {@link VmdSlashEntityAnimation} 工厂。
 */
public final class PlayerAnimCompatBridge {
    private PlayerAnimCompatBridge() {
    }
    
    /**
     * 从 {@link PlayerAnimationOverrider} 导入已注册的 VMD 玩家动画至实体动画表。
     *
     * @param target 实体动画工厂表
     */
    public static void populateFromPlayerAnimOverrider(Map<ResourceLocation, Supplier<IClientEntityAnimation>> target) {
        Map<ResourceLocation, Supplier<IAnimation>> paMap = PlayerAnimationOverrider.getInstance().getAnimation();
        paMap.forEach((comboId, supplier) -> {
            if (supplier == null) {
                return;
            }
            try {
                IAnimation sample = supplier.get();
                if (sample instanceof VmdAnimation vmd && vmd instanceof AccessorPlayerAnimationBase acc) {
                    ResourceLocation loc = acc.sbr_core$getLoc();
                    double start = acc.sbr_core$getStart();
                    double end = acc.sbr_core$getEnd();
                    boolean loop = acc.sbr_core$isLoop();
                    boolean blendArms = acc.sbr_core$isBlendArms();
                    boolean blendLegs = acc.sbr_core$isBlendLegs();
                    boolean blendTorso = acc.sbr_core$isBlendTorso();
                    boolean blendHead = acc.sbr_core$isBlendHead();
                    double speed = acc.sbr_core$getSpeed();
                    RootMotionSettings rm = acc.sbr_core$getRootMotionSettings();
                    
                    target.put(comboId, () -> {
                        VmdSlashEntityAnimation anim = new VmdSlashEntityAnimation(loc, start, end, loop)
                            .setBlendArms(blendArms)
                            .setBlendLegs(blendLegs)
                            .setBlendTorso(blendTorso)
                            .setBlendHead(blendHead)
                            .setSpeed(speed);
                        anim.configureRootMotion(rm);
                        return anim;
                    });
                }
            } catch (Exception e) {
                MrqxSlashBladeCore.LOGGER.warn("Failed to bridge player animation {} to SlashEntityAnimationRegistry", comboId, e);
            }
        });
    }
}
