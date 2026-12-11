package org.polyfrost.polyhitbox.mixin;

//? if >=1.21.8 {
import net.minecraft.client.renderer.fog.FogRenderer;
//?} elif >1.8.9 {
/*import net.minecraft.client.renderer.FogRenderer;
*///?} else {
/*import net.minecraft.client.render.GameRenderer;
import org.polyfrost.polyhitbox.render.CeraHitboxOverlay;
*///?}
//? if >1.8.9
import org.joml.Vector4f;
import org.polyfrost.polyhitbox.render.HitboxFog;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.nio.ByteBuffer;

//? if >=1.21.8 {
@Mixin(FogRenderer.class)
public class FogCaptureMixin {
    @Inject(method = "updateBuffer(Ljava/nio/ByteBuffer;ILorg/joml/Vector4f;FFFFFF)V", at = @At("HEAD"))
    private void polyhitbox$captureFog(
        ByteBuffer buffer, int offset, Vector4f color,
        float environmentalStart, float environmentalEnd, float renderDistanceStart, float renderDistanceEnd,
        float skyEnd, float cloudEnd,
        CallbackInfo ci
    ) {
        HitboxFog.capture(color.x, color.y, color.z, color.w, environmentalStart, environmentalEnd, renderDistanceStart, renderDistanceEnd);
    }
}
//?} elif >1.8.9 {
/*@Mixin(FogRenderer.class)
public class FogCaptureMixin {
}*/
//?} else {
/*@Mixin(GameRenderer.class)
public class FogCaptureMixin {
    @Inject(method = "render(IFJ)V", at = @At("HEAD"))
    private void polyhitbox$beginOverlayPass(CallbackInfo ci) {
        CeraHitboxOverlay.beginPass();
    }

    // Cera finishes its managed world passes at the hand profiler boundary.
    @Inject(method = "render(IFJ)V", at = @At(value = "INVOKE_STRING", target = "Lnet/minecraft/util/profiler/Profiler;swap(Ljava/lang/String;)V", args = "ldc=hand", shift = At.Shift.AFTER))
    private void polyhitbox$flushOverlay(CallbackInfo ci) {
        CeraHitboxOverlay.flush();
    }
}*/
//?}
