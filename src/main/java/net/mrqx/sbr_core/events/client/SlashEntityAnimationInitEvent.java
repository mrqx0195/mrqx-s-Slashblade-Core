package net.mrqx.sbr_core.events.client;

import net.minecraft.resources.ResourceLocation;
import net.mrqx.sbr_core.client.animation.IClientEntityAnimation;
import net.neoforged.bus.api.Event;
import net.neoforged.fml.event.IModBusEvent;

import java.util.Map;
import java.util.function.Supplier;

/**
 * {@link net.mrqx.sbr_core.client.animation.SlashEntityAnimationRegistry} 初始化事件（{@link IModBusEvent}，由 {@code sbr_core} Mod 总线发布）。
 * <p>
 * 对标 {@code SlashBlade_Resharped} 的 {@link mods.flammpfeil.slashblade.event.client.PlayerAnimationInitEvent}，
 * 供附属 Mod 将 {@code ComboState} 注册 ID 绑定至与具体格式无关的 {@link IClientEntityAnimation} 工厂：
 * 每次实体启动动作时都会调用 {@link Supplier#get()} 获取全新实例，禁止跨实体共享可变播放状态。
 */
public class SlashEntityAnimationInitEvent extends Event implements IModBusEvent {
    private final Map<ResourceLocation, Supplier<IClientEntityAnimation>> animationMap;

    public SlashEntityAnimationInitEvent(Map<ResourceLocation, Supplier<IClientEntityAnimation>> animationMap) {
        this.animationMap = animationMap;
    }

    /**
     * 将 {@code ComboState} 注册至客户端实体动画工厂。
     *
     * @param comboStateId {@code ComboStateRegistry.REGISTRY} 的键
     * @param factory      每次触发返回独立实例的动画工厂
     */
    public void register(ResourceLocation comboStateId, Supplier<IClientEntityAnimation> factory) {
        this.animationMap.put(comboStateId, factory);
    }

    public Map<ResourceLocation, Supplier<IClientEntityAnimation>> getAnimationMap() {
        return this.animationMap;
    }
}
