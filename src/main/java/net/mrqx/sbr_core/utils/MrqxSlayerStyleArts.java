package net.mrqx.sbr_core.utils;

import mods.flammpfeil.slashblade.ability.SlayerStyleArts;
import mods.flammpfeil.slashblade.ability.Untouchable;
import mods.flammpfeil.slashblade.capability.mobeffect.CapabilityMobEffect;
import mods.flammpfeil.slashblade.capability.slashblade.BladeStateAccess;
import mods.flammpfeil.slashblade.registry.ComboStateRegistry;
import mods.flammpfeil.slashblade.util.AdvancementHelper;
import mods.flammpfeil.slashblade.util.NBTHelper;
import mods.flammpfeil.slashblade.util.VectorHelper;
import net.minecraft.core.BlockPos;
import net.minecraft.data.models.blockstates.PropertyDispatch;
import net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.TicketType;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.mrqx.sbr_core.MrqxSlashBladeCore;
import net.mrqx.sbr_core.entity.EntityAirTrickSummonedSword;
import net.mrqx.sbr_core.registry.MrqxEntityTypesRegistry;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.EntityTickEvent;
import org.apache.commons.lang3.function.TriFunction;

import java.util.Collections;
import java.util.Set;
import java.util.function.BiFunction;

/**
 * 自定义的拔刀剑移动/战斗风格动作系统。
 * <p>
 * 提供瞬步上行（Trick Up）、隔空瞬步（Air Trick）、瞬步退行（Trick Down）、
 * 瞬步回避（Trick Dodge）等动作的实现，并在常驻 Tick 中处理
 * 实体移动属性增强及瞬步相关计数器更新。
 */
@SuppressWarnings("unused")
@EventBusSubscriber
public class MrqxSlayerStyleArts {
    public final static int TRICK_ACTION_UNTOUCHABLE_TIME = 10;
    public static final String AVOID_TRICK_UP_KEY = "sb.avoid.trickup";
    public static final String AVOID_COUNTER_KEY = "sb.avoid.counter";
    public static final String AVOID_VEC_KEY = "sb.avoid.vec";
    public static final String AIR_TRICK_COUNTER_KEY = "sb.airtrick.counter";
    public static final String AIR_TRICK_TARGET_KEY = "sb.airtrick.target";
    
    public static final TriFunction<LivingEntity, Boolean, Boolean, Boolean> TRICK_UP = (livingEntity, shouldUntouchable, ignoreAvoid) ->
        BladeStateAccess.of(livingEntity.getMainHandItem()).map(state -> {
            if (!ignoreAvoid && livingEntity.getPersistentData().getInt(AVOID_TRICK_UP_KEY) != 0) {
                return false;
            }
            if (shouldUntouchable) {
                Untouchable.setUntouchable(livingEntity, TRICK_ACTION_UNTOUCHABLE_TIME);
            }
            Vec3 motion = new Vec3(0, 0.8, 0);
            livingEntity.move(MoverType.SELF, motion);
            livingEntity.getPersistentData().putInt(AVOID_TRICK_UP_KEY, 2);
            livingEntity.setOnGround(false);
            livingEntity.getPersistentData().putInt(AVOID_COUNTER_KEY, 2);
            NBTHelper.putVector3d(livingEntity.getPersistentData(), AVOID_VEC_KEY, livingEntity.position());
            AdvancementHelper.grantCriterion(livingEntity, SlayerStyleArts.ADVANCEMENT_TRICK_UP);
            livingEntity.playSound(SoundEvents.ENDERMAN_TELEPORT, 0.5f, 1.2f);
            
            return true;
        }).orElse(false);
    
    @SuppressWarnings("ConstantValue")
    public static final BiFunction<LivingEntity, Boolean, Boolean> AIR_TRICK = (livingEntity, shouldUntouchable) ->
        BladeStateAccess.of(livingEntity.getMainHandItem()).map(state -> {
            Entity tmpTarget = state.getTargetEntity(livingEntity.level());
            Entity target;
            if (tmpTarget != null && tmpTarget.getParts() != null && tmpTarget.getParts().length > 0) {
                target = tmpTarget.getParts()[0];
            } else {
                target = tmpTarget;
            }
            if (target == null) {
                return false;
            }
            
            if (target.equals(livingEntity.getLastHurtMob())
                && livingEntity.tickCount < livingEntity.getLastHurtMobTimestamp() + 100) {
                LivingEntity hitEntity = livingEntity.getLastHurtMob();
                if (hitEntity != null) {
                    doAirTrickTeleport(livingEntity, hitEntity);
                }
            } else {
                EntityAirTrickSummonedSword airTrickSummonedSword = new EntityAirTrickSummonedSword(MrqxEntityTypesRegistry.AIR_TRICK_SUMMONED_SWORD.get(), livingEntity.level());
                
                airTrickSummonedSword.setOwner(livingEntity);
                airTrickSummonedSword.setTarget(target);
                airTrickSummonedSword.setShouldUntouchable(shouldUntouchable);
                
                Vec3 lastPos = livingEntity.getEyePosition(1.0f);
                airTrickSummonedSword.xOld = lastPos.x;
                airTrickSummonedSword.yOld = lastPos.y;
                airTrickSummonedSword.zOld = lastPos.z;
                
                Vec3 targetPos = target.position().add(0, target.getBbHeight() / 2.0, 0)
                    .add(livingEntity.getLookAngle().scale(-2.0));
                airTrickSummonedSword.setPos(targetPos.x, targetPos.y, targetPos.z);
                
                Vec3 dir = livingEntity.getLookAngle();
                airTrickSummonedSword.shoot(dir.x, dir.y, dir.z, 1.0f, 0);
                
                airTrickSummonedSword.setOwner(livingEntity);
                
                airTrickSummonedSword.setDamage(0.01f);
                
                airTrickSummonedSword.setColor(state.getColorCode());
                
                airTrickSummonedSword.getPersistentData().putBoolean("doForceHit", true);
                
                livingEntity.level().addFreshEntity(airTrickSummonedSword);
                livingEntity.playSound(SoundEvents.CHORUS_FRUIT_TELEPORT, 0.2F, 1.45F);
            }
            
            return true;
        }).orElse(false);
    
    public static final BiFunction<LivingEntity, Boolean, Boolean> TRICK_DOWN = (livingEntity, shouldUntouchable) ->
        BladeStateAccess.of(livingEntity.getMainHandItem()).map(state -> {
            Vec3 oldPos = livingEntity.position();
            Vec3 motion = new Vec3(0.0F, -512.0F, 0.0F);
            livingEntity.move(MoverType.SELF, motion);
            if (livingEntity.onGround()) {
                if (shouldUntouchable) {
                    Untouchable.setUntouchable(livingEntity, TRICK_ACTION_UNTOUCHABLE_TIME);
                }
                livingEntity.getPersistentData().putInt("sb.avoid.counter", 2);
                NBTHelper.putVector3d(livingEntity.getPersistentData(), "sb.avoid.vec", livingEntity.position());
                state.updateComboSeq(livingEntity, ComboStateRegistry.NONE.getId());
                AdvancementHelper.grantCriterion(livingEntity, SlayerStyleArts.ADVANCEMENT_TRICK_DOWN);
                livingEntity.playSound(SoundEvents.ENDERMAN_TELEPORT, 0.5F, 1.2F);
            } else {
                livingEntity.setPos(oldPos);
            }
            return true;
        }).orElse(false);
    
    public static final PropertyDispatch.QuadFunction<LivingEntity, Boolean, Boolean, Vec3, Boolean> TRICK_DODGE = (livingEntity, shouldUntouchable, ignoreAvoid, position) ->
        BladeStateAccess.of(livingEntity.getMainHandItem()).map(state -> {
            Level level = livingEntity.level();
            if (ignoreAvoid || 0 < livingEntity.getData(CapabilityMobEffect.MOB_EFFECT).doAvoid(level.getGameTime())) {
                if (shouldUntouchable) {
                    Untouchable.setUntouchable(livingEntity, TRICK_ACTION_UNTOUCHABLE_TIME);
                }
                livingEntity.playSound(SoundEvents.ENDERMAN_TELEPORT, 0.5f, 1.2f);
                livingEntity.moveTo(position);
                livingEntity.getPersistentData().putInt("sb.avoid.counter", 2);
                NBTHelper.putVector3d(livingEntity.getPersistentData(), "sb.avoid.vec", livingEntity.position());
                AdvancementHelper.grantCriterion(livingEntity, SlayerStyleArts.ADVANCEMENT_TRICK_DODGE);
                state.updateComboSeq(livingEntity, state.getComboRoot());
                return true;
            }
            return false;
        }).orElse(false);
    
    /**
     * 执行隔空瞬步传送逻辑：标记实体并在服务端发送运动同步包。
     */
    public static void doAirTrickTeleport(Entity entityIn, LivingEntity target) {
        entityIn.getPersistentData().putInt(AIR_TRICK_COUNTER_KEY, 3);
        entityIn.getPersistentData().putInt(AIR_TRICK_TARGET_KEY, target.getId());
        
        if (entityIn instanceof ServerPlayer) {
            AdvancementHelper.grantCriterion((ServerPlayer) entityIn, SlayerStyleArts.ADVANCEMENT_AIR_TRICK);
            Vec3 motion = target.getPosition(1.0f).subtract(entityIn.getPosition(1.0f)).scale(0.5f);
            ((ServerPlayer) entityIn).connection.send(new ClientboundSetEntityMotionPacket(entityIn.getId(), motion));
        }
    }
    
    /**
     * 执行实际的实体传送：计算目标位置并处理不同实体类型（玩家/非玩家）的传送逻辑。
     */
    private static void executeTeleport(LivingEntity entityIn, LivingEntity target) {
        if (!(entityIn.level() instanceof ServerLevel worldIn)) {
            return;
        }
        
        entityIn.playSound(SoundEvents.ENDERMAN_TELEPORT, 0.75F, 1.25F);
        
        BladeStateAccess.of(entityIn.getMainHandItem()).ifPresent(state -> state.updateComboSeq(entityIn, state.getComboRoot()));
        
        Untouchable.setUntouchable(entityIn, TRICK_ACTION_UNTOUCHABLE_TIME);
        
        Vec3 teleportPos = target.position().add(0, target.getBbHeight() / 2.0, 0).add(entityIn.getLookAngle().scale(-2.0));
        
        double x = teleportPos.x;
        double y = teleportPos.y;
        double z = teleportPos.z;
        float yaw = entityIn.getYRot();
        float pitch = entityIn.getXRot();
        
        Set<RelativeMovement> relativeList = Collections.emptySet();
        BlockPos blockpos = new BlockPos((int) x, (int) y, (int) z);
        if (Level.isInSpawnableBounds(blockpos)) {
            if (entityIn instanceof ServerPlayer serverPlayer) {
                ChunkPos chunkpos = new ChunkPos(blockpos);
                worldIn.getChunkSource().addRegionTicket(TicketType.POST_TELEPORT, chunkpos, 1, entityIn.getId());
                entityIn.stopRiding();
                if (serverPlayer.isSleeping()) {
                    serverPlayer.stopSleepInBed(true, true);
                }
                
                if (worldIn.equals(entityIn.level())) {
                    serverPlayer.connection.teleport(x, y, z, yaw, pitch, relativeList);
                } else {
                    serverPlayer.teleportTo(worldIn, x, y, z, yaw, pitch);
                }
                
                entityIn.setYHeadRot(yaw);
            } else {
                float f1 = Mth.wrapDegrees(yaw);
                float f = Mth.wrapDegrees(pitch);
                f = Mth.clamp(f, -90.0F, 90.0F);
                if (!worldIn.equals(entityIn.level())) {
                    entityIn.unRide();
                    LivingEntity entity = (LivingEntity) entityIn.getType().create(worldIn);
                    if (entity == null) {
                        return;
                    }
                    
                    entity.restoreFrom(entityIn);
                    entity.moveTo(x, y, z, f1, f);
                    entity.setYHeadRot(f1);
                } else {
                    entityIn.moveTo(x, y, z, f1, f);
                    entityIn.setYHeadRot(f1);
                }
            }
            
            if (!entityIn.isFallFlying()) {
                entityIn.setDeltaMovement(entityIn.getDeltaMovement().multiply(1.0D, 0.0D, 1.0D));
                entityIn.setOnGround(false);
            }
            
            if (entityIn instanceof PathfinderMob) {
                ((PathfinderMob) entityIn).getNavigation().stop();
            }
            
        }
    }
    
    /**
     * 常驻 Tick 处理：
     * <ul>
     *   <li>控制非玩家持有拔刀剑实体的移动属性增强（跨步高度加成）</li>
     *   <li>更新瞬步上行、回避、隔空瞬步等计数器</li>
     * </ul>
     */
    @SuppressWarnings("deprecation")
    @SubscribeEvent
    public static void onLivingTickEvent(EntityTickEvent.Post event) {
        Entity entity = event.getEntity();
        if (entity instanceof Player || !(entity instanceof LivingEntity livingEntity)) {
            return;
        }
        
        Vec3 deltaMovement;
        
        Vec3 input = new Vec3(livingEntity.xxa, livingEntity.yya, livingEntity.zza);
        double scale = 1.0;
        float yRot = livingEntity.getYRot();
        double d0 = input.lengthSqr();
        if (d0 < 1.0E-7D) {
            deltaMovement = Vec3.ZERO;
        } else {
            Vec3 vec3 = (d0 > 1.0D ? input.normalize() : input).scale(scale);
            float f = Mth.sin(yRot * ((float) Math.PI / 180F));
            float f1 = Mth.cos(yRot * ((float) Math.PI / 180F));
            deltaMovement = new Vec3(vec3.x * (double) f1 - vec3.z * (double) f, vec3.y,
                vec3.z * (double) f1 + vec3.x * (double) f);
        }
        
        
        boolean doStepUpBoost = true;
        
        Vec3 offset = deltaMovement.normalize().scale(0.5f).add(0, 0.25, 0);
        BlockPos offsetPos = new BlockPos(VectorHelper.f2i(livingEntity.position().add(offset))).below();
        BlockState blockState = livingEntity.level().getBlockState(offsetPos);
        if (blockState.liquid()) {
            doStepUpBoost = false;
        }
        AttributeInstance stepHeightAttribute = livingEntity.getAttribute(Attributes.STEP_HEIGHT);
        if (stepHeightAttribute != null) {
            AttributeModifier stepUpBonus = new AttributeModifier(MrqxSlashBladeCore.prefix("step_up_bonus"), 0.5, AttributeModifier.Operation.ADD_VALUE);
            stepHeightAttribute.removeModifier(stepUpBonus);
            if (doStepUpBoost && (BladeStateAccess.of(livingEntity.getMainHandItem()).isPresent())) {
                stepHeightAttribute.addPermanentModifier(stepUpBonus);
            }
        }
        
        if (livingEntity.onGround() && 0 < livingEntity.getPersistentData().getInt(AVOID_TRICK_UP_KEY)) {
            
            int count = livingEntity.getPersistentData().getInt(AVOID_TRICK_UP_KEY);
            count--;
            
            if (count <= 0) {
                livingEntity.getPersistentData().remove(AVOID_TRICK_UP_KEY);
                
                if (livingEntity instanceof ServerPlayer) {
                    ((ServerPlayer) livingEntity).hasChangedDimension();
                }
            } else {
                livingEntity.getPersistentData().putInt(AVOID_TRICK_UP_KEY, count);
            }
        }
        
        if (livingEntity.getPersistentData().contains(AVOID_COUNTER_KEY)) {
            int count = livingEntity.getPersistentData().getInt(AVOID_COUNTER_KEY);
            count--;
            
            if (count <= 0) {
                if (livingEntity.getPersistentData().contains(AVOID_VEC_KEY)) {
                    Vec3 pos = NBTHelper.getVector3d(livingEntity.getPersistentData(), AVOID_VEC_KEY);
                    livingEntity.moveTo(pos);
                    livingEntity.level().broadcastEntityEvent(livingEntity, (byte) 46);
                }
                
                livingEntity.getPersistentData().remove(AVOID_COUNTER_KEY);
                livingEntity.getPersistentData().remove(AVOID_VEC_KEY);
                
                if (livingEntity instanceof ServerPlayer) {
                    ((ServerPlayer) livingEntity).hasChangedDimension();
                }
            } else {
                livingEntity.getPersistentData().putInt(AVOID_COUNTER_KEY, count);
            }
        }
        
        if (livingEntity.getPersistentData().contains(AIR_TRICK_COUNTER_KEY)) {
            int count = livingEntity.getPersistentData().getInt(AIR_TRICK_COUNTER_KEY);
            count--;
            
            if (count <= 0) {
                if (livingEntity.getPersistentData().contains(AIR_TRICK_TARGET_KEY)) {
                    int id = livingEntity.getPersistentData().getInt(AIR_TRICK_TARGET_KEY);
                    
                    if (livingEntity.level().getEntity(id) instanceof LivingEntity living) {
                        executeTeleport(livingEntity, living);
                    }
                }
                
                livingEntity.getPersistentData().remove(AIR_TRICK_COUNTER_KEY);
                livingEntity.getPersistentData().remove(AIR_TRICK_TARGET_KEY);
                if (livingEntity instanceof ServerPlayer) {
                    ((ServerPlayer) livingEntity).hasChangedDimension();
                }
            } else {
                livingEntity.getPersistentData().putInt(AIR_TRICK_COUNTER_KEY, count);
            }
        }
        
        
    }
}
