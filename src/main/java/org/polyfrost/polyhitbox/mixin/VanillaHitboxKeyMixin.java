package org.polyfrost.polyhitbox.mixin;

//? if = 1.8.9 {
/*import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
*///?} else {
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
//?}
//? if >1.8.9
import net.minecraft.client.KeyboardHandler;
//? if >=1.21.11 || = 1.8.9
import net.minecraft.client.Minecraft;
//? if >=1.21.10
import net.minecraft.client.input.KeyEvent;
//? if = 1.8.9
//import net.minecraft.client.render.entity.EntityRenderDispatcher;
//? if <1.21.11 && >1.8.9
//import org.lwjgl.glfw.GLFW;
import org.polyfrost.polyhitbox.config.ModConfig;
import org.spongepowered.asm.mixin.Mixin;
//? if = 1.8.9
//import org.spongepowered.asm.mixin.injection.At;

// The vanilla hitbox state is left exactly as the player set it while PolyHitbox is enabled
// so the vanilla bind must not flip it either, and PolyHitbox brings its own toggle instead
// Returning true reports the key as a handled debug action, which is what stops releasing the
// debug modifier from opening the debug overlay
//? if >=1.21.11 {
@Mixin(KeyboardHandler.class)
public class VanillaHitboxKeyMixin {
    @WrapMethod(method = "handleDebugKeys(Lnet/minecraft/client/input/KeyEvent;)Z")
    private boolean polyhitbox$suppressVanillaToggle(KeyEvent event, Operation<Boolean> original) {
        if (ModConfig.INSTANCE.getEnabled() && Minecraft.getInstance().options.keyDebugShowHitboxes.matches(event)) return true;
        return original.call(event);
    }
}
//?} elif >1.8.9 {
/*@Mixin(KeyboardHandler.class)
public class VanillaHitboxKeyMixin {
    @WrapMethod(method = "handleDebugKeys(I)Z")
    private boolean polyhitbox$suppressVanillaToggle(int key, Operation<Boolean> original) {
        if (ModConfig.INSTANCE.getEnabled() && key == GLFW.GLFW_KEY_B) return true;
        return original.call(key);
    }
}*/
//?} else {
/*@Mixin(Minecraft.class)
public class VanillaHitboxKeyMixin {
    @WrapWithCondition(
        method = "tick()V",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/client/render/entity/EntityRenderDispatcher;setRenderHitboxes(Z)V")
    )
    private boolean polyhitbox$suppressVanillaToggle(EntityRenderDispatcher dispatcher, boolean renderHitboxes) {
        return !ModConfig.INSTANCE.getEnabled();
    }
}*/
//?}
