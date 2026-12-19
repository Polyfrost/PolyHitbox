package org.polyfrost.polyhitbox.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
//? if >=1.21.11 {
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.debug.EntityHitboxDebugRenderer;
import net.minecraft.util.debug.DebugValueAccess;
//?} elif >1.8.9 {
/*import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
*///?} else {
/*import net.minecraft.client.render.entity.EntityRenderDispatcher;
*///?}
//? if <1.21.5
//import net.minecraft.world.entity.Entity;
import org.polyfrost.polyhitbox.config.ModConfig;
import org.spongepowered.asm.mixin.Mixin;

// PolyHitbox replaces the vanilla debug hitbox instead of layering over it
// so skip the vanilla draw while enabled and stop the two boxes z-fighting
//? if >=1.21.11 {
@Mixin(EntityHitboxDebugRenderer.class)
public class VanillaHitboxMixin {
    @WrapMethod(method = "emitGizmos")
    private void polyhitbox$inline$suppressVanillaHitbox(double camX, double camY, double camZ, DebugValueAccess debugValues, Frustum frustum, float partialTicks, Operation<Void> original) {
        if (!ModConfig.INSTANCE.getEnabled()) original.call(camX, camY, camZ, debugValues, frustum, partialTicks);
    }
}
//?} elif >1.8.9 {
/*@Mixin(EntityRenderDispatcher.class)
public class VanillaHitboxMixin {
    @WrapMethod(method = "renderHitbox")
    private static void polyhitbox$inline$suppressVanillaHitbox(PoseStack pose, VertexConsumer vc, Entity entity, float a, float b, float c, float d, Operation<Void> original) {
        if (!ModConfig.INSTANCE.getEnabled()) original.call(pose, vc, entity, a, b, c, d);
    }
}*/
//?} else {
/*@Mixin(EntityRenderDispatcher.class)
public class VanillaHitboxMixin {
    @WrapMethod(method = "renderHitbox")
    private void polyhitbox$inline$suppressVanillaHitbox(Entity entity, double x, double y, double z, float yaw, float partialTicks, Operation<Void> original) {
        if (!ModConfig.INSTANCE.getEnabled()) original.call(entity, x, y, z, yaw, partialTicks);
    }
}*/
//?}
