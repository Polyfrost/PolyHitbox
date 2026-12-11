package org.polyfrost.polyhitbox.render;

//? if = 1.8.9 {
/*import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.culling.Frustum;
import org.polyfrost.polyhitbox.mixin.CameraMatricesAccessor;
import org.lwjgl.opengl.GL11;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.FloatBuffer;

public final class CeraHitboxOverlay {
    private static final CeraHooks CERA = CeraHooks.find();
    private static final FloatBuffer MODEL = matrix();
    private static final FloatBuffer PROJECTION = matrix();
    private static Frustum pending;
    private static boolean queued;

    private CeraHitboxOverlay() {
    }

    private static FloatBuffer matrix() {
        return ByteBuffer.allocateDirect(16 * Float.BYTES)
            .order(ByteOrder.nativeOrder()).asFloatBuffer();
    }

    public static void beginPass() {
        queued = false;
        pending = null;
    }

    public static void submit(Frustum frustum) {
        if (CERA == null || !CERA.isManaged()) {
            HitboxRenderer.INSTANCE.renderHitboxes(frustum);
            return;
        }
        if (CERA.isShadowPass()) return;

        // Copied now because Cera's shadow pass runs Camera.setup again with its own matrices
        copy(CameraMatricesAccessor.polyhitbox$modelView(), MODEL);
        if (Minecraft.getInstance().options.anaglyph) {
            // Vanilla rebuilds the projection without the eye shift after Camera.setup
            PROJECTION.clear();
            GL11.glGetFloatv(GL11.GL_PROJECTION_MATRIX, PROJECTION);
        } else {
            copy(CameraMatricesAccessor.polyhitbox$projection(), PROJECTION);
        }
        pending = frustum;
        queued = true;
    }

    private static void copy(FloatBuffer from, FloatBuffer to) {
        to.clear();
        to.put(from.duplicate().clear());
    }

    // Vanilla is in modelview mode at the hand boundary and expects to stay there
    public static void flush() {
        if (!queued) return;
        Frustum frustum = pending;
        beginPass();

        GL11.glMatrixMode(GL11.GL_PROJECTION);
        GL11.glPushMatrix();
        try {
            PROJECTION.position(0);
            GL11.glLoadMatrixf(PROJECTION);
            GL11.glMatrixMode(GL11.GL_MODELVIEW);
            GL11.glPushMatrix();
            try {
                MODEL.position(0);
                GL11.glLoadMatrixf(MODEL);
                HitboxRenderer.INSTANCE.renderHitboxes(frustum);
            } finally {
                GL11.glMatrixMode(GL11.GL_MODELVIEW);
                GL11.glPopMatrix();
            }
        } finally {
            GL11.glMatrixMode(GL11.GL_PROJECTION);
            GL11.glPopMatrix();
            GL11.glMatrixMode(GL11.GL_MODELVIEW);
        }
    }

    // Resolve the optional integration once rather than require Cera at compile time.
    private record CeraHooks(MethodHandle managed, MethodHandle shadow) {
        static CeraHooks find() {
            if (!FabricLoader.getInstance().isModLoaded("cera")) return null;
            try {
                Class<?> shaderRender = Class.forName("dev.rdh.cera.modules.shaders.ShaderRender", false, CeraHitboxOverlay.class.getClassLoader());
                MethodHandles.Lookup lookup = MethodHandles.publicLookup();
                MethodType type = MethodType.methodType(boolean.class);
                return new CeraHooks(lookup.findStatic(shaderRender, "isManaged", type),
                    lookup.findStatic(shaderRender, "isShadowPass", type));
            } catch (ReflectiveOperationException | LinkageError ignored) {
                return null;
            }
        }

        boolean isManaged() {
            return read(managed);
        }

        boolean isShadowPass() {
            return read(shadow);
        }

        private static boolean read(MethodHandle handle) {
            try {
                return (boolean) handle.invokeExact();
            } catch (RuntimeException | Error e) {
                throw e;
            } catch (Throwable e) {
                throw new IllegalStateException("Could not read Cera shader state", e);
            }
        }
    }
}
*///?}
