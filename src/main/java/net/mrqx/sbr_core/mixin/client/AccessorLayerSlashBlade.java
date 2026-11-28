package net.mrqx.sbr_core.mixin.client;

import mods.flammpfeil.slashblade.client.renderer.CarryType;
import mods.flammpfeil.slashblade.client.renderer.CarryTypeRenderAction;
import mods.flammpfeil.slashblade.client.renderer.layers.LayerSlashBlade;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

import java.util.Map;

@Mixin(value = LayerSlashBlade.class, remap = false)
public interface AccessorLayerSlashBlade {
    @Accessor("CARRY_TYPE_RENDER_ACTION_MAP")
    static Map<CarryType, CarryTypeRenderAction> sbr_core$getCarryTypeRenderActionMap() {
        throw new AssertionError();
    }
}
