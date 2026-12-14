package org.polyfrost.polyhitbox.render;

//? if = 1.8.9 {
/*import net.fabricmc.loader.api.FabricLoader;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;

public final class CeraCompat {
    private static final MethodHandle IS_MANAGED;
    private static final MethodHandle IS_SHADOW_PASS;
    private static final MethodHandle PUSH;
    private static final MethodHandle POP;
    private static final MethodHandle BIND_WHITE_TEXTURE;
    private static final MethodHandle FULL_BRIGHT_LIGHTMAP;
    private static final Object OUTLINE_STACK;

    static {
        MethodHandle managed = null, shadow = null, push = null, pop = null, white = null, fullBright = null;
        Object stack = null;
        if (FabricLoader.getInstance().isModLoaded("cera")) {
            try {
                ClassLoader loader = CeraCompat.class.getClassLoader();
                Class<?> render = Class.forName("dev.rdh.cera.modules.shaders.ShaderRender", false, loader);
                Class<?> stackClass = Class.forName("com.ventooth.swansong.shader.StateGraph$Stack", false, loader);
                MethodHandles.Lookup lookup = MethodHandles.publicLookup();
                MethodType bool = MethodType.methodType(boolean.class);
                MethodType none = MethodType.methodType(void.class);
                MethodType withStack = MethodType.methodType(void.class, stackClass);
                managed = lookup.findStatic(render, "isManaged", bool);
                shadow = lookup.findStatic(render, "isShadowPass", bool);
                push = lookup.findStatic(render, "push", withStack).asType(MethodType.methodType(void.class, Object.class));
                pop = lookup.findStatic(render, "pop", withStack).asType(MethodType.methodType(void.class, Object.class));
                white = lookup.findStatic(render, "bindWhiteTexture", none);
                fullBright = lookup.findStatic(render, "fullBrightLightmap", none);
                stack = stackClass.getField("AABBOutline").get(null);
            } catch (ReflectiveOperationException | LinkageError e) {
                managed = null;
            }
        }
        IS_MANAGED = managed;
        IS_SHADOW_PASS = shadow;
        PUSH = push;
        POP = pop;
        BIND_WHITE_TEXTURE = white;
        FULL_BRIGHT_LIGHTMAP = fullBright;
        OUTLINE_STACK = stack;
    }

    private CeraCompat() {
    }

    public static boolean managed() {
        if (IS_MANAGED == null) return false;
        try {
            return (boolean) IS_MANAGED.invokeExact();
        } catch (Throwable e) {
            throw rethrow(e);
        }
    }

    public static boolean shadowPass() {
        if (IS_MANAGED == null) return false;
        try {
            return (boolean) IS_SHADOW_PASS.invokeExact();
        } catch (Throwable e) {
            throw rethrow(e);
        }
    }

    public static void begin() {
        try {
            PUSH.invokeExact(OUTLINE_STACK);
        } catch (Throwable e) {
            throw rethrow(e);
        }
        try {
            BIND_WHITE_TEXTURE.invokeExact();
            FULL_BRIGHT_LIGHTMAP.invokeExact();
        } catch (Throwable e) {
            end();
            throw rethrow(e);
        }
    }

    public static void end() {
        try {
            POP.invokeExact(OUTLINE_STACK);
        } catch (Throwable e) {
            throw rethrow(e);
        }
    }

    private static RuntimeException rethrow(Throwable e) {
        if (e instanceof RuntimeException runtime) return runtime;
        if (e instanceof Error error) throw error;
        return new IllegalStateException("Cera shader call failed", e);
    }
}
*///?}
