package org.polyfrost.polyhitbox.mixin;

import com.llamalad7.mixinextras.sugar.Local;
//? if >=26.3
import com.mojang.renderpearl.api.commands.RenderPass;
//? if <1.21.11 && >1.8.9
//import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.LevelRenderer;
//? if <1.21.11 && >1.8.9 {
/*import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderBuffers;
*///?}
//? if >=26.2
import net.minecraft.client.renderer.SubmitNodeCollector;
//? if <=1.21.11
//import net.minecraft.client.renderer.culling.Frustum;
//? if >=26.1
import net.minecraft.client.renderer.state.level.LevelRenderState;
//? if <1.21.10
//import net.minecraft.world.entity.Entity;
//? if = 1.21.11
//import org.jspecify.annotations.Nullable;
import org.polyfrost.polyhitbox.render.HitboxRenderer;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

//? if >=26.2 {
@Mixin(LevelRenderer.class)
public class HitboxRenderMixin {
    @Inject(
            method = "submitFeatures(Lnet/minecraft/client/renderer/state/level/LevelRenderState;Lnet/minecraft/client/renderer/SubmitNodeCollector;Z)V",
            at = @At("TAIL")
    )
    private void polyhitbox$submit(LevelRenderState levelRenderState, SubmitNodeCollector collector, boolean renderOutline, CallbackInfo ci) {
        HitboxRenderer.INSTANCE.submitHitboxes(levelRenderState.cameraRenderState, collector);
    }

    //? if >=26.3 {
    @Inject(method = "executeOit", at = @At("HEAD"))
    private void polyhitbox$prepareWaitingBlends(CallbackInfo ci) {
        HitboxRenderer.INSTANCE.prepareWaitingBlends();
    }

    @Inject(
            method = "executeOit",
            //? if >=26.4 {
            at = @At(value = "FIELD", target = "Lnet/minecraft/client/renderer/pipeline/RenderPipelines;OIT_COMPOSITE:Lcom/mojang/blaze3d/pipeline/RenderPipeline;")
            //?} else
            //at = @At(value = "FIELD", target = "Lnet/minecraft/client/renderer/RenderPipelines;OIT_COMPOSITE:Lcom/mojang/renderpearl/api/pipeline/RenderPipeline;")
    )
    private void polyhitbox$drawBlendsBehind(CallbackInfo ci, @Local RenderPass pass) {
        HitboxRenderer.INSTANCE.drawBlendsBehind(pass);
    }

    @Inject(method = "executeOutline", at = @At("HEAD"))
    private void polyhitbox$drawBlendsInFront(CallbackInfo ci) {
        HitboxRenderer.INSTANCE.drawBlendsInFront();
    }
    //?}
}
//?} elif >=26.1 {
/*@Mixin(LevelRenderer.class)
public class HitboxRenderMixin {
    @Shadow @Final private LevelRenderState levelRenderState;

    @Inject(method = "finalizeGizmoCollection()V", at = @At("HEAD"))
    private void polyhitbox$render(CallbackInfo ci) {
        HitboxRenderer.INSTANCE.renderHitboxes(this.levelRenderState.cameraRenderState.cullFrustum);
    }
}*/
//?} elif >=1.21.11 {
/*@Mixin(LevelRenderer.class)
public class HitboxRenderMixin {
    // the main pass lambda that renders gizmos doesn't capture the frustum
    @Unique @Nullable private Frustum polyhitbox$frustum;

    @Inject(method = "addMainPass", at = @At("HEAD"))
    private void polyhitbox$captureFrustum(CallbackInfo ci, @Local(argsOnly = true) Frustum frustum) {
        this.polyhitbox$frustum = frustum;
    }

    @Inject(method = "finalizeGizmoCollection()V", at = @At("HEAD"))
    private void polyhitbox$render(CallbackInfo ci) {
        HitboxRenderer.INSTANCE.renderHitboxes(this.polyhitbox$frustum);
    }
}
*///?} elif >1.8.9 {
/*@Mixin(LevelRenderer.class)
public class HitboxRenderMixin {
    @Shadow @Final private RenderBuffers renderBuffers;

    @Inject(method = "renderLevel", at = @At("HEAD"))
    private void polyhitbox$beginLevel(CallbackInfo ci) {
        HitboxRenderer.INSTANCE.refreshBlockCache();
    }

    @Inject(
        method = "renderLevel",
        at = @At(value = "INVOKE_STRING", target = "Lnet/minecraft/util/profiling/ProfilerFiller;popPush(Ljava/lang/String;)V", args = "ldc=entities")
    )
    private void polyhitbox$beginEntities(CallbackInfo ci, @Local Frustum frustum) {
        HitboxRenderer.INSTANCE.beginEntities(frustum);
    }

    @Inject(method = "renderEntity(Lnet/minecraft/world/entity/Entity;DDDFLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;)V", at = @At("TAIL"))
    private void polyhitbox$collect(Entity entity, double camX, double camY, double camZ, float partialTicks, PoseStack poseStack, MultiBufferSource buffer, CallbackInfo ci) {
        HitboxRenderer.INSTANCE.collectEntity(entity);
    }

    // After entities and block entities are flushed, so neither paints over translucent elements
    @Inject(
        method = "renderLevel",
        at = @At(value = "INVOKE_STRING", target = "Lnet/minecraft/util/profiling/ProfilerFiller;popPush(Ljava/lang/String;)V", args = "ldc=destroyProgress")
    )
    private void polyhitbox$render(CallbackInfo ci) {
        HitboxRenderer.INSTANCE.renderHitboxes(this.renderBuffers.bufferSource());
    }
}*/
//?} else {
/*@Mixin(LevelRenderer.class)
public class HitboxRenderMixin {
    @Inject(method = "renderEntities(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/client/renderer/culling/Frustum;F)V", at = @At("TAIL"))
    private void polyhitbox$render(Entity camera, Frustum frustum, float partialTicks, CallbackInfo ci) {
        HitboxRenderer.INSTANCE.renderHitboxes(frustum);
    }
}*/
//?}
