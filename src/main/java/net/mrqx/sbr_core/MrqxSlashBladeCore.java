package net.mrqx.sbr_core;

import com.google.common.base.CaseFormat;
import com.mojang.logging.LogUtils;
import mods.flammpfeil.slashblade.client.renderer.entity.SummonedSwordRenderer;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.mrqx.sbr_core.client.renderer.RendererSlashString;
import net.mrqx.sbr_core.config.MrqxSlashBladeClientConfig;
import net.mrqx.sbr_core.config.MrqxSlashBladeCoreConfig;
import net.mrqx.sbr_core.entity.EntityAirTrickSummonedSword;
import net.mrqx.sbr_core.entity.EntitySlashString;
import net.mrqx.sbr_core.registry.MrqxParticleType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.registries.RegisterEvent;
import org.slf4j.Logger;

/**
 * MrqxSlashBladeCore 模组主类。
 */
@Mod(MrqxSlashBladeCore.MODID)
public class MrqxSlashBladeCore {
    public static final String MODID = "sbr_core";
    public static final Logger LOGGER = LogUtils.getLogger();
    
    /**
     * 将给定的字符串路径前缀化为此模组的命名空间路径。
     */
    public static ResourceLocation prefix(String s) {
        return ResourceLocation.fromNamespaceAndPath(MODID, s);
    }
    
    public MrqxSlashBladeCore(IEventBus modEventBus, ModContainer container) {
        MrqxParticleType.PARTICLE_TYPES.register((modEventBus));
        container.registerConfig(ModConfig.Type.COMMON, MrqxSlashBladeCoreConfig.COMMON_CONFIG);
        container.registerConfig(ModConfig.Type.CLIENT, MrqxSlashBladeClientConfig.CLIENT_CONFIG);
    }
    
    @SuppressWarnings("NotNullFieldNotInitialized")
    @EventBusSubscriber
    public static class RegistryEvents {
        public static final ResourceLocation ENTITY_AIR_TRICK_SUMMONED_SWORD_RESOURCE_LOCATION = MrqxSlashBladeCore.prefix(classToString(EntityAirTrickSummonedSword.class));
        public static EntityType<EntityAirTrickSummonedSword> AirTrickSummonedSword;
        public static final ResourceLocation ENTITY_SLASH_STRING_RESOURCE_LOCATION = MrqxSlashBladeCore.prefix(classToString(EntitySlashString.class));
        public static EntityType<EntitySlashString> SlashString;
        
        @SubscribeEvent
        public static void register(RegisterEvent event) {
            event.register(Registries.ENTITY_TYPE, (entityTypeRegisterHelper) -> {
                AirTrickSummonedSword = EntityType.Builder.of((EntityAirTrickSummonedSword::new), MobCategory.MISC).sized(0.5F, 0.5F).setTrackingRange(4).setUpdateInterval(20).build(ENTITY_AIR_TRICK_SUMMONED_SWORD_RESOURCE_LOCATION.toString());
                entityTypeRegisterHelper.register(ENTITY_AIR_TRICK_SUMMONED_SWORD_RESOURCE_LOCATION, AirTrickSummonedSword);
                
                SlashString = EntityType.Builder.of((EntitySlashString::new), MobCategory.MISC).sized(0.5F, 0.5F).setTrackingRange(4).setUpdateInterval(20).build(ENTITY_SLASH_STRING_RESOURCE_LOCATION.toString());
                entityTypeRegisterHelper.register(ENTITY_SLASH_STRING_RESOURCE_LOCATION, SlashString);
            });
        }
        
        @SubscribeEvent
        public static void onRegisterRenderers(EntityRenderersEvent.RegisterRenderers event) {
            event.registerEntityRenderer(AirTrickSummonedSword, SummonedSwordRenderer::new);
            event.registerEntityRenderer(SlashString, RendererSlashString::new);
        }
        
        /**
         * 将实体类名转换为小写下划线格式的资源路径后缀。
         */
        public static String classToString(Class<? extends Entity> entityClass) {
            return CaseFormat.UPPER_CAMEL.to(CaseFormat.LOWER_UNDERSCORE, entityClass.getSimpleName()).replace("entity_", "");
        }
    }
}
