package org.polyfrost.polyhitbox.mixin;

import net.minecraft.client.Camera;
import org.spongepowered.asm.mixin.Mixin;
//? if = 1.8.9 {
/*import org.spongepowered.asm.mixin.gen.Accessor;

import java.nio.FloatBuffer;
*///?}

// 1.8.9 Camera.setup reads both matrices each pass, so these copies spare a glGet
// Empty on newer versions, which keep one mixin config for every version
@Mixin(Camera.class)
public interface CameraMatricesAccessor {
    //? if = 1.8.9 {
    /*@Accessor("modelViewMatrix")
    static FloatBuffer polyhitbox$modelView() {
        throw new AssertionError();
    }

    @Accessor("projectionMatrix")
    static FloatBuffer polyhitbox$projection() {
        throw new AssertionError();
    }
    *///?}
}
