package net.mrqx.sbr_core.client.effect.efx.attribute;

import net.mrqx.sbr_core.client.effect.efx.EfxAttribute;
import net.mrqx.sbr_core.client.effect.efx.EfxRange;

/**
 * GPU 实例化 billboard 类型属性（{@code EFXAttributeTypeGpuBillboard}，{@code type = 265}）。
 * <p>
 * 与 {@link EfxTypeBillboard3D} 的差别只有两处命名：本类型用 {@code instanceCount} 表示
 * <b>同时存在的实例数</b>（Billboard3D 走的是 {@code Spawn.MaxParticles}），
 * 用 {@code BlendFlags} 表示混合位（Billboard3D 叫 {@code Flags}）。
 * 颜色 / 配色幅度 / 色彩倍率 / 强度 / 边缘混合 / 旋转 / 尺寸 / 偏移这些字段两者完全同构，
 * 因此 {@link net.mrqx.sbr_core.client.effect.efx.EfxPolygonView} 会把本类型<b>折算成一个等价的
 * Billboard3D</b> 之后再摊平，整条面片渲染管线得以共用。
 * <p>
 * <b>未建模的字段</b>：{@code unkn3}、{@code ParticleNum}、{@code Flags}、{@code re4Ukn}
 * —— 现有数据的取值分别为 0 / 0 / 0 / 0，且语义未确认；{@code Offset} 是二维
 * （{@code {X, Y}}）而非 {@link EfxTypeBillboard3D} 的"沿视线方向的 {@link EfxRange}"，
 * 故本 record 用两个 {@code float} 承载。
 *
 * @param instanceCount  同时存在的实例数
 * @param blendFlags     混合标志位
 * @param color          主体颜色（常规 ARGB，已交换 R/B）
 * @param colorRange     配色抖动范围（常规 ARGB，alpha 为 0 表示不抖动）
 * @param colorRate      色彩倍率
 * @param intensity      自发光强度
 * @param edgeBlendRange 边缘混合范围
 * @param alphaRate      alpha 倍率
 * @param rotation       画面内滚转：{@code s} 为基准、{@code r} 为随机幅度（弧度）
 * @param sizeScalar     尺寸基准与随机幅度（格）
 * @param sizeX          宽度倍率的附加与随机幅度
 * @param sizeY          高度倍率的附加与随机幅度
 * @param offsetX        二维偏移 X（语义未确认）
 * @param offsetY        二维偏移 Y（语义未确认）
 */
public record EfxTypeGpuBillboard(
    int instanceCount,
    int blendFlags,
    int color,
    int colorRange,
    float colorRate,
    float intensity,
    float edgeBlendRange,
    float alphaRate,
    EfxRange rotation,
    EfxRange sizeScalar,
    EfxRange sizeX,
    EfxRange sizeY,
    float offsetX,
    float offsetY
) implements EfxAttribute {
    /**
     * EFX 属性类型编号。
     */
    public static final int TYPE = 265;
    
    /**
     * 默认值：不生成实例、加法外的一切取中性值。
     */
    public static final EfxTypeGpuBillboard DEFAULT = new EfxTypeGpuBillboard(
        0, 0, 0xFFFFFFFF, 0x00000000, 1.0F, 1.0F, 0.0F, 0.0F,
        EfxRange.ZERO, new EfxRange(1.0F, 0.0F), EfxRange.ZERO, EfxRange.ZERO,
        0.0F, 0.0F);
    
    @Override
    public int type() {
        return TYPE;
    }
    
    @Override
    public String attributeName() {
        return "EFXAttributeTypeGpuBillboard";
    }
    
    /**
     * 面片实际宽度（格）：{@code SizeScalar × (1 + SizeX)}，两个因子都只取区间下限 {@code s}。
     * <p>
     * 与 {@link EfxTypeBillboard3D#width()} 同为"区间下限"的便利算法，
     * 消费侧实际取的是区间<b>外缘</b> {@code s + r}。
     */
    public float width() {
        return this.sizeScalar.s() * (1.0F + this.sizeX.s());
    }
    
    /**
     * 面片实际高度（格）：{@code SizeScalar × (1 + SizeY)}，两个因子都只取区间下限 {@code s}。
     */
    public float height() {
        return this.sizeScalar.s() * (1.0F + this.sizeY.s());
    }
}
