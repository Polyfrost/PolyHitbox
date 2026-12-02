package org.polyfrost.polyhitbox.render

//? if >1.8.9 {
import com.mojang.blaze3d.systems.RenderSystem
import com.mojang.blaze3d.vertex.PoseStack
//?}
import com.mojang.blaze3d.vertex.VertexConsumer
import net.minecraft.client.Camera
import net.minecraft.client.Minecraft
//? if <1.21.10 && >1.8.9
//import net.minecraft.client.renderer.MultiBufferSource
//? if >=26.2
import net.minecraft.client.renderer.SubmitNodeCollector
//? if = 26.1 {
/*import com.mojang.blaze3d.pipeline.BlendFunction
import com.mojang.blaze3d.pipeline.ColorTargetState
import com.mojang.blaze3d.pipeline.DepthStencilState
import com.mojang.blaze3d.pipeline.RenderPipeline
import com.mojang.blaze3d.shaders.UniformType
import com.mojang.blaze3d.vertex.DefaultVertexFormat
import com.mojang.blaze3d.vertex.VertexFormat
import net.minecraft.client.renderer.rendertype.RenderSetup
import net.minecraft.client.renderer.rendertype.RenderType
import net.minecraft.resources.Identifier
*///?} elif = 1.21.11 {
/*import com.mojang.blaze3d.pipeline.BlendFunction
import com.mojang.blaze3d.pipeline.RenderPipeline
import com.mojang.blaze3d.platform.DepthTestFunction
import com.mojang.blaze3d.shaders.UniformType
import com.mojang.blaze3d.vertex.DefaultVertexFormat
import com.mojang.blaze3d.vertex.VertexFormat
import net.minecraft.client.renderer.rendertype.RenderSetup
import net.minecraft.client.renderer.rendertype.RenderType
import net.minecraft.resources.Identifier
*///?}
import net.minecraft.client.renderer.culling.Frustum
//? if >=1.21.11 {
import net.minecraft.client.renderer.rendertype.RenderTypes
//?} elif >1.8.9 {
/*import net.minecraft.client.renderer.RenderType
*///?}
//? if >=26.2
import net.minecraft.client.renderer.state.level.CameraRenderState
import net.minecraft.core.BlockPos
//? if >1.8.9
import net.minecraft.core.Direction
import net.minecraft.util.Mth
import net.minecraft.world.entity.Entity
import net.minecraft.world.entity.LivingEntity
import net.minecraft.world.entity.player.Player
//? if >=1.21.11 {
import net.minecraft.world.entity.projectile.arrow.AbstractArrow
//?} else {
/*import net.minecraft.world.entity.projectile.AbstractArrow
*///?}
import net.minecraft.world.level.Level
import org.polyfrost.polyhitbox.api.HitboxColorContext
import org.polyfrost.polyhitbox.api.HitboxColorProvider
import org.polyfrost.polyhitbox.api.HitboxColors
import org.polyfrost.polyhitbox.api.HitboxCondition
import org.polyfrost.polyhitbox.api.HitboxElement
import org.polyfrost.polyhitbox.config.HitboxCategory
import org.polyfrost.polyhitbox.config.HitboxConfig
import org.polyfrost.polyhitbox.config.ModConfig
//? if <26.1
//import org.polyfrost.polyhitbox.mixin.FovAccessor
import java.lang.ref.WeakReference
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sqrt
import kotlin.math.tan

//? if >=26.3
import net.minecraft.util.Util
//? if = 1.8.9 {
/*import net.minecraft.client.render.platform.GlStateManager
import net.minecraft.client.render.platform.MemoryTracker
import net.minecraft.client.render.vertex.DefaultVertexFormat
import net.minecraft.client.render.vertex.Tesselator
import org.lwjgl.opengl.GL11
*///?}

object HitboxRenderer {
    private const val DASH_STEP = 0.005
    private const val MIN_DASH = 0.03
    private const val MAX_DASHES = 1024.0

    private const val VIEW_RAY_LENGTH = 2.0

    private const val CULL_MARGIN = 0.5

    private const val EPSILON = 1.0e-12

    private const val NEAR_PLANE = 0.05

    // Past this many blocks "Thin Lines with Distance" stops growing lines with depth
    private const val THIN_FROM = 4.0

    // Thinned lines stop at one framebuffer pixel since narrower ones can miss every pixel and drop out
    private const val MIN_THIN_PX = 1.0

    // How far a model may hang outside its hitbox, matching vanilla culling
    private const val MODEL_MARGIN = 0.5

    private const val CONTACT = 1.0e-4

    // The pulled path widens with distance, so a far box (e.g. one lerping across a teleport) would scan billions of blocks
    private const val MAX_PULL_SCAN = 1L shl 16

    private var camX = 0.0
    private var camY = 0.0
    private var camZ = 0.0

    private var fwdX = 0.0
    private var fwdY = 0.0
    private var fwdZ = 0.0

    private var partialTicks = 0f

    private var lastFrameKey = Double.NaN

    private var ribbonScale = 0.0
    private var lastFov = -1f
    private var lastViewportHeight = -1

    private var cullFrustum: Frustum? = null
    private var hovered: Entity? = null
    private var viewer: Player? = null
    private var selfInFirstPerson: Entity? = null
    private var toggled = false
    private var colorProviders: Array<HitboxColorProvider> = emptyArray()

    private var offX = 0.0
    private var offY = 0.0
    private var offZ = 0.0

    private var clamping = false
    private var clampInvTarget = 0.0
    private var clampInvFar = 0.0
    private var clampSquash = 1.0

    private fun active(): Boolean =
        ModConfig.enabled &&
        // reduced debug info hides vanilla hitboxes on Minecraft 1.10 and above
        //? if > 1.8.9
        !Minecraft.getInstance().showOnlyReducedInfo() &&
        !(ModConfig.hideInF1 && guiHidden())

    //? if >=26.2 {
    private fun guiHidden(): Boolean = Minecraft.getInstance().gui.hud.isHidden
    //?} else {
    /*private fun guiHidden(): Boolean = Minecraft.getInstance().options.hideGui
    *///?}

    //? if >=1.21.11 {
    private fun readCamera(camera: Camera) {
        val pos = camera.position()
        camX = pos.x
        camY = pos.y
        camZ = pos.z
        val forward = camera.forwardVector()
        fwdX = forward.x().toDouble()
        fwdY = forward.y().toDouble()
        fwdZ = forward.z().toDouble()
    }
    //?} elif >1.8.9 {
    /*private fun readCamera(camera: Camera) {
        val pos = camera.position
        camX = pos.x
        camY = pos.y
        camZ = pos.z
        val forward = camera.lookVector
        fwdX = forward.x.toDouble()
        fwdY = forward.y.toDouble()
        fwdZ = forward.z.toDouble()
    }
    *///?} else {
    /*private val modelView = MemoryTracker.createFloatBuffer(16)

    private var eyeOffsetX = 0.0
    private var eyeOffsetY = 0.0
    private var eyeOffsetZ = 0.0

    // 1.8.9 bakes the eye offset, third person and bobbing into the modelview
    private fun readCamera(camera: Entity) {
        GlStateManager.getFloat(GL11.GL_MODELVIEW_MATRIX, modelView)
        val m = modelView
        val tx = m.get(12).toDouble()
        val ty = m.get(13).toDouble()
        val tz = m.get(14).toDouble()
        eyeOffsetX = -(m.get(0) * tx + m.get(1) * ty + m.get(2) * tz)
        eyeOffsetY = -(m.get(4) * tx + m.get(5) * ty + m.get(6) * tz)
        eyeOffsetZ = -(m.get(8) * tx + m.get(9) * ty + m.get(10) * tz)
        val dispatcher = Minecraft.getInstance().entityRenderDispatcher
        camX = dispatcher.cameraX + eyeOffsetX
        camY = dispatcher.cameraY + eyeOffsetY
        camZ = dispatcher.cameraZ + eyeOffsetZ
        val fx = -m.get(2).toDouble()
        val fy = -m.get(6).toDouble()
        val fz = -m.get(10).toDouble()
        val length = sqrt(fx * fx + fy * fy + fz * fz)
        fwdX = fx / length
        fwdY = fy / length
        fwdZ = fz / length
    }
    *///?}

    //? if >=1.21.4 {
    private fun partialTick(): Float = Minecraft.getInstance().deltaTracker.getGameTimeDeltaPartialTick(false)
    //?} else {
    /*private fun partialTick(): Float = Minecraft.getInstance().timer.getGameTimeDeltaPartialTick(false)
    *///?}

    //? if >=26.1 {
    private fun effectiveFov(camera: Camera): Float = camera.fov
    //?} elif >=1.21.4 {
    /*private fun effectiveFov(camera: Camera): Float =
        (Minecraft.getInstance().gameRenderer as FovAccessor).`polyhitbox$fov`(camera, partialTicks, true)
    *///?} elif >1.8.9 {
    /*private fun effectiveFov(camera: Camera): Float =
        (Minecraft.getInstance().gameRenderer as FovAccessor).`polyhitbox$fov`(camera, partialTicks, true).toFloat()
    *///?} else {
    /*private fun effectiveFov(camera: Entity): Float =
        (Minecraft.getInstance().gameRenderer as FovAccessor).`polyhitbox$fov`(partialTicks, true)
    *///?}

    //? if >=1.21.11 && <26.2 {
    /*private fun quadsType() = hitboxQuads
    *///?} elif >=1.21.11 {
    private fun quadsType() = RenderTypes.debugQuads()
    //?} elif >1.8.9 {
    /*private fun quadsType() = RenderType.debugQuads()
    *///?}

    private fun beginFrame(cull: Frustum?): Boolean {
        if (!active()) return false
        if (!HitboxCategory.anythingVisible()) return false
        val mc = Minecraft.getInstance()
        val level = mc.level ?: return false
        val player = mc.player ?: return false
        val camera = mc.entityRenderDispatcher.camera ?: return false
        readCamera(camera)
        HitboxFog.beginFrame()
        partialTicks = partialTick()
        updateRibbonScale(effectiveFov(camera), mc.window.height)
        val frameKey = level.gameTime.toDouble() + partialTicks
        if (frameKey != lastFrameKey) {
            lastFrameKey = frameKey
            HitboxCategory.resolveColors()
        }
        cullFrustum = cull
        hovered = mc.crosshairPickEntity
        viewer = player
        selfInFirstPerson = if (mc.options.cameraType.isFirstPerson) mc.cameraEntity else null
        toggled = ModConfig.toggled
        colorProviders = HitboxColors.snapshot()
        return true
    }

    // Thickness multiplies vanilla line width so one unit is 2.5 framebuffer pixels wide
    // viewportHeight is the framebuffer height so GUI Scale does not enter into it
    private fun updateRibbonScale(fov: Float, viewportHeight: Int) {
        if (fov == lastFov && viewportHeight == lastViewportHeight) return
        lastFov = fov
        lastViewportHeight = viewportHeight
        val focal = 1.0 / tan(Math.toRadians(fov.toDouble()) * 0.5)
        val halfViewport = viewportHeight * 0.5
        ribbonScale = if (focal > 0.0 && halfViewport > 0.0) {
            0.5 * HitboxConfig.VANILLA_WIDTH / (focal * halfViewport)
        } else {
            0.0
        }
    }

    private fun hiddenGrounded(entity: Entity): Boolean {
        if (HitboxCategory.ARROW.config.showGrounded || entity !is AbstractArrow) return false
        //? if >1.21.1 {
        return entity.isInGround
        //?} else
        //return entity.inGround
    }

    private fun drawLevel(vc: VertexConsumer) {
        val level = Minecraft.getInstance().level ?: return
        val player = viewer ?: return
        for (entity in level.entitiesForRendering()) {
            if (entity === selfInFirstPerson || entity.isInvisible || hiddenGrounded(entity)) continue
            val matched = HitboxCategory.match(entity)
            val config = HitboxCategory.effective(matched)
            if (!config.showSide && !config.showOutline && !config.showEyeHeight && !config.showViewRay) continue
            when (config.showCondition) {
                0 -> {}
                1 -> if (!toggled) continue
                2 -> if (entity !== hovered) continue
                else -> continue
            }
            // Cull first because it is pure math while isInvisibleTo walks scoreboard teams
            if (culled(entity, config)) continue
            if (!vanillaVisible(entity, player)) continue
            if (entity.isInvisibleTo(player)) continue
            drawEntity(vc, entity, config)
        }
    }

    //? if >=26.3 {
    private fun vanillaVisible(entity: Entity, player: Player): Boolean {
        val frustum = cullFrustum ?: return false
        val mc = Minecraft.getInstance()
        val chunkFadeDuration = Util.toMillis(mc.options.chunkSectionFadeInTime().get())
        return mc.levelExtractor.isEntityVisible(entity, frustum, camX, camY, camZ, partialTicks, chunkFadeDuration)
    }
    //?} elif >=26.2 {
    /*private fun vanillaVisible(entity: Entity, player: Player): Boolean {
        val frustum = cullFrustum ?: return false
        return Minecraft.getInstance().levelExtractor.isEntityVisible(entity, frustum, camX, camY, camZ)
    }
    *///?} elif >=1.21.11 {
    /*// The vanilla hitbox debug renderer only frustum culls here
    private fun vanillaVisible(entity: Entity, player: Player): Boolean = true
    *///?} else {
    /*private fun vanillaVisible(entity: Entity, player: Player): Boolean {
        val mc = Minecraft.getInstance()
        val frustum = cullFrustum ?: return false
        if (!mc.entityRenderDispatcher.shouldRender(entity, frustum, camX, camY, camZ) && !entity.hasIndirectPassenger(player)) return false
        //? if >1.8.9 {
        val pos = entity.blockPosition()
        //?} else
        //val pos = BlockPos(entity)
        return mc.level?.isOutsideBuildHeight(pos.y) == true || mc.levelRenderer.isSectionCompiled(pos)
    }
    *///?}

    // Cull where drawEntity draws, which can lag far behind after an interpolated teleport
    private fun culled(entity: Entity, config: HitboxConfig): Boolean {
        val delta = partialTicks.toDouble()
        val bb = entity.boundingBox.move(
            Mth.lerp(delta, entity.xo, entity.x) - entity.x,
            Mth.lerp(delta, entity.yo, entity.y) - entity.y,
            Mth.lerp(delta, entity.zo, entity.z) - entity.z,
        )
        if (bb.hasNaN()) return true
        val ex = (bb.minX + bb.maxX) * 0.5 - camX
        val ey = (bb.minY + bb.maxY) * 0.5 - camY
        val ez = (bb.minZ + bb.maxZ) * 0.5 - camZ
        if (!entity.shouldRenderAtSqrDistance(ex * ex + ey * ey + ez * ez)) return true
        val reach = CULL_MARGIN + if (config.showViewRay) VIEW_RAY_LENGTH else 0.0
        val rx = (bb.maxX - bb.minX) * 0.5
        val ry = (bb.maxY - bb.minY) * 0.5
        val rz = (bb.maxZ - bb.minZ) * 0.5
        val margin = sqrt(rx * rx + ry * ry + rz * rz) + reach
        if (ex * fwdX + ey * fwdY + ez * fwdZ < -margin) return true
        val frustum = cullFrustum
        return frustum != null && !frustum.isVisible(bb.inflate(reach))
    }

    private fun inIframes(entity: Entity): Boolean = entity is LivingEntity && entity.hurtTime > 0

    private fun pick(iframe: Boolean, hover: Boolean, iframeArgb: Int, hoverArgb: Int, baseArgb: Int): Int =
        if (iframe) iframeArgb else if (hover) hoverArgb else baseArgb

    private class Context(
        override val entity: Entity,
        override val element: HitboxElement,
        private val hovered: Boolean,
        private val iframe: Boolean,
    ) : HitboxColorContext {
        override fun has(condition: HitboxCondition): Boolean = when (condition) {
            HitboxCondition.HOVERED -> hovered
            HitboxCondition.IFRAME -> iframe
        }
    }

    private fun tint(entity: Entity, element: HitboxElement, hover: Boolean, iframe: Boolean, argb: Int): Int {
        val providers = colorProviders
        if (providers.isEmpty()) return argb
        val context = Context(entity, element, hover, iframe)
        var result = argb
        var failed = false
        for (provider in providers) {
            try {
                result = provider.color(context, result)
            } catch (error: Throwable) {
                HitboxColors.disable(provider, error)
                failed = true
            }
        }
        if (failed) colorProviders = HitboxColors.snapshot()
        return result
    }

    private fun drawEntity(vc: VertexConsumer, entity: Entity, config: HitboxConfig) {
        val delta = partialTicks.toDouble()
        val px = Mth.lerp(delta, entity.xo, entity.x)
        val py = Mth.lerp(delta, entity.yo, entity.y)
        val pz = Mth.lerp(delta, entity.zo, entity.z)
        //? if >1.8.9 {
        val bb = entity.boundingBox
        //?} else {
        /*val pickRadius = if (ModConfig.accurateHitboxes) entity.pickRadius.toDouble() else 0.0
        val bb = entity.boundingBox.inflate(pickRadius)
        *///?}
        val dx = px - entity.x - camX
        val dy = py - entity.y - camY
        val dz = pz - entity.z - camZ
        val minX = bb.minX + dx
        val minY = bb.minY + dy
        val minZ = bb.minZ + dz
        val maxX = bb.maxX + dx
        val maxY = bb.maxY + dy
        val maxZ = bb.maxZ + dz
        //? if >1.8.9 {
        val eyeY = minY + entity.eyeHeight
        //?} else {
        /*val eyeY = minY + pickRadius + entity.eyeHeight
        *///?}

        val hover = entity === hovered && config.hoverColor
        val iframe = config.iframeColor && inIframes(entity)

        clamping = config.drawOverEntity && setClamp(config, minX, minY, minZ, maxX, maxY, maxZ)

        if (config.showSide) {
            val c = tint(entity, HitboxElement.SIDE, hover, iframe, pick(iframe, hover, config.sideIframeArgb, config.sideHoverArgb, config.sideArgb))
            classifyFog(minX, minY, minZ, maxX, maxY, maxZ, 0f)
            fillBox(vc, minX, minY, minZ, maxX, maxY, maxZ, c)
        }
        if (config.showOutline) {
            val c = tint(entity, HitboxElement.OUTLINE, hover, iframe, pick(iframe, hover, config.outlineIframeArgb, config.outlineHoverArgb, config.outlineArgb))
            val thickness = config.outlineThickness
            classifyFog(minX, minY, minZ, maxX, maxY, maxZ, thickness)
            styledBox(vc, config, minX, minY, minZ, maxX, maxY, maxZ, c, thickness)
        }
        if (config.showEyeHeight) {
            val c = tint(entity, HitboxElement.EYE_HEIGHT, hover, iframe, pick(iframe, hover, config.eyeHeightIframeArgb, config.eyeHeightHoverArgb, config.eyeHeightArgb))
            val thickness = config.eyeHeightThickness
            classifyFog(minX, eyeY - 0.01, minZ, maxX, eyeY + 0.01, maxZ, thickness)
            styledBox(vc, config, minX, eyeY - 0.01, minZ, maxX, eyeY + 0.01, maxZ, c, thickness)
        }
        if (config.showViewRay) {
            clamping = false
            val c = tint(entity, HitboxElement.VIEW_RAY, hover, iframe, pick(iframe, hover, config.viewRayIframeArgb, config.viewRayHoverArgb, config.viewRayArgb))
            val view = entity.getViewVector(partialTicks)
            val ax = px - camX
            val az = pz - camZ
            viewRay(
                vc, config,
                ax, eyeY, az,
                ax + view.x * VIEW_RAY_LENGTH, eyeY + view.y * VIEW_RAY_LENGTH, az + view.z * VIEW_RAY_LENGTH,
                c, config.viewRayThickness,
            )
        }
    }

    internal fun viewRay(
        vc: VertexConsumer, config: HitboxConfig,
        ax: Double, ay: Double, az: Double, bx: Double, by: Double, bz: Double,
        argb: Int, thickness: Float,
    ) {
        classifyFog(min(ax, bx), min(ay, by), min(az, bz), max(ax, bx), max(ay, by), max(az, bz), thickness)
        styledEdge(vc, config, ax, ay, az, bx, by, bz, argb, thickness)
    }

    private fun styledBox(
        vc: VertexConsumer, config: HitboxConfig,
        minX: Double, minY: Double, minZ: Double, maxX: Double, maxY: Double, maxZ: Double,
        argb: Int, thickness: Float,
    ) {
        styledEdge(vc, config, minX, minY, minZ, maxX, minY, minZ, argb, thickness)
        styledEdge(vc, config, maxX, minY, minZ, maxX, minY, maxZ, argb, thickness)
        styledEdge(vc, config, maxX, minY, maxZ, minX, minY, maxZ, argb, thickness)
        styledEdge(vc, config, minX, minY, maxZ, minX, minY, minZ, argb, thickness)
        styledEdge(vc, config, minX, maxY, minZ, maxX, maxY, minZ, argb, thickness)
        styledEdge(vc, config, maxX, maxY, minZ, maxX, maxY, maxZ, argb, thickness)
        styledEdge(vc, config, maxX, maxY, maxZ, minX, maxY, maxZ, argb, thickness)
        styledEdge(vc, config, minX, maxY, maxZ, minX, maxY, minZ, argb, thickness)
        styledEdge(vc, config, minX, minY, minZ, minX, maxY, minZ, argb, thickness)
        styledEdge(vc, config, maxX, minY, minZ, maxX, maxY, minZ, argb, thickness)
        styledEdge(vc, config, maxX, minY, maxZ, maxX, maxY, maxZ, argb, thickness)
        styledEdge(vc, config, minX, minY, maxZ, minX, maxY, maxZ, argb, thickness)
    }

    private fun styledEdge(
        vc: VertexConsumer, config: HitboxConfig,
        ax: Double, ay: Double, az: Double, bx: Double, by: Double, bz: Double,
        argb: Int, thickness: Float,
    ) {
        when (config.lineMode) {
            HitboxConfig.DASHED -> {
                val dx = bx - ax
                val dy = by - ay
                val dz = bz - az
                val total = sqrt(dx * dx + dy * dy + dz * dz)
                if (!total.isFinite() || total < 1.0e-6) return
                val dashLength = max(max(config.dashFactor * DASH_STEP, MIN_DASH), total / MAX_DASHES)
                val ux = dx / total
                val uy = dy / total
                val uz = dz / total
                var start = 0.0
                while (start < total) {
                    val end = min(start + dashLength, total)
                    ribbon(
                        vc,
                        ax + ux * start, ay + uy * start, az + uz * start,
                        ax + ux * end, ay + uy * end, az + uz * end,
                        thickness, argb,
                    )
                    start += dashLength * 2.0
                }
            }

            else -> ribbon(vc, ax, ay, az, bx, by, bz, thickness, argb)
        }
    }

    private fun ribbon(
        vc: VertexConsumer,
        startX: Double, startY: Double, startZ: Double, endX: Double, endY: Double, endZ: Double,
        thickness: Float, argb: Int,
    ) {
        val startDepth = startX * fwdX + startY * fwdY + startZ * fwdZ
        val endDepth = endX * fwdX + endY * fwdY + endZ * fwdZ
        if (startDepth < NEAR_PLANE && endDepth < NEAR_PLANE) return
        var ax = startX
        var ay = startY
        var az = startZ
        var bx = endX
        var by = endY
        var bz = endZ
        if (startDepth < NEAR_PLANE) {
            val t = (NEAR_PLANE - startDepth) / (endDepth - startDepth)
            ax = startX + (endX - startX) * t
            ay = startY + (endY - startY) * t
            az = startZ + (endZ - startZ) * t
        } else if (endDepth < NEAR_PLANE) {
            val t = (NEAR_PLANE - endDepth) / (startDepth - endDepth)
            bx = endX + (startX - endX) * t
            by = endY + (startY - endY) * t
            bz = endZ + (startZ - endZ) * t
        }

        val dx = bx - ax
        val dy = by - ay
        val dz = bz - az
        if (dx * dx + dy * dy + dz * dz < EPSILON) return

        billboardOffset(dx, dy, dz, ax, ay, az, thickness)
        val oax = offX
        val oay = offY
        val oaz = offZ
        billboardOffset(dx, dy, dz, bx, by, bz, thickness)
        quad(
            vc,
            ax + oax, ay + oay, az + oaz,
            bx + offX, by + offY, bz + offZ,
            bx - offX, by - offY, bz - offZ,
            ax - oax, ay - oay, az - oaz,
            argb,
        )
    }

    private fun billboardOffset(
        dx: Double, dy: Double, dz: Double,
        vx: Double, vy: Double, vz: Double,
        thickness: Float,
    ) {
        val nx = dy * vz - dz * vy
        val ny = dz * vx - dx * vz
        val nz = dx * vy - dy * vx
        val along = nx * fwdX + ny * fwdY + nz * fwdZ
        val cx = nx - along * fwdX
        val cy = ny - along * fwdY
        val cz = nz - along * fwdZ
        val lengthSq = cx * cx + cy * cy + cz * cz
        if (lengthSq < EPSILON) {
            offX = 0.0
            offY = 0.0
            offZ = 0.0
            return
        }
        var depth = max(vx * fwdX + vy * fwdY + vz * fwdZ, NEAR_PLANE)
        if (ModConfig.thinWithDistance) {
            val floor = min(1.0, MIN_THIN_PX / (thickness * HitboxConfig.VANILLA_WIDTH))
            depth = max(min(depth, THIN_FROM), depth * floor)
        }
        val scale = thickness * ribbonScale * depth / sqrt(lengthSq)
        offX = cx * scale
        offY = cy * scale
        offZ = cz * scale
    }

    private fun setClamp(
        config: HitboxConfig,
        minX: Double, minY: Double, minZ: Double, maxX: Double, maxY: Double, maxZ: Double,
    ): Boolean {
        var thickness = 0f
        if (config.showOutline) thickness = max(thickness, config.outlineThickness)
        if (config.showEyeHeight) thickness = max(thickness, config.eyeHeightThickness)
        val centerDepth = (minX + maxX) * 0.5 * fwdX + (minY + maxY) * 0.5 * fwdY + (minZ + maxZ) * 0.5 * fwdZ
        val extent = ((maxX - minX) * abs(fwdX) + (maxY - minY) * abs(fwdY) + (maxZ - minZ) * abs(fwdZ)) * 0.5
        val far = centerDepth + extent
        val margin = max(thickness * ribbonScale * far, 0.0)
        val boxFar = far + margin
        val boxNear = centerDepth - extent - margin
        val modelNear = boxNear - MODEL_MARGIN * (abs(fwdX) + abs(fwdY) + abs(fwdZ))
        val target = max(modelNear, NEAR_PLANE)
        if (boxFar <= target) return false
        clampInvTarget = 1.0 / target
        clampInvFar = 1.0 / boxFar
        val span = 1.0 / max(boxNear, NEAR_PLANE) - clampInvFar
        clampSquash = if (span > 0.0) min(1.0, (1.0 / NEAR_PLANE - clampInvTarget) / span) else 1.0
        return !pullCrossesBlock(minX, minY, minZ, maxX, maxY, maxZ, target / boxFar)
    }

    private val boxMin = DoubleArray(3)
    private val boxMax = DoubleArray(3)
    private val blockMin = DoubleArray(3)
    private val blockMax = DoubleArray(3)

    private fun pullCrossesBlock(
        minX: Double, minY: Double, minZ: Double, maxX: Double, maxY: Double, maxZ: Double,
        minScale: Double,
    ): Boolean {
        val level = Minecraft.getInstance().level ?: return true
        if (cacheLevel.get() !== level) {
            blockCache.clear()
            cacheLevel = WeakReference(level)
        }
        boxMin[0] = minX
        boxMin[1] = minY
        boxMin[2] = minZ
        boxMax[0] = maxX
        boxMax[1] = maxY
        boxMax[2] = maxZ
        val x0 = floor(min(minX, minX * minScale) + camX).toInt() - 1
        val y0 = floor(min(minY, minY * minScale) + camY).toInt() - 1
        val z0 = floor(min(minZ, minZ * minScale) + camZ).toInt() - 1
        val x1 = floor(max(maxX, maxX * minScale) + camX).toInt() + 1
        val y1 = floor(max(maxY, maxY * minScale) + camY).toInt() + 1
        val z1 = floor(max(maxZ, maxZ * minScale) + camZ).toInt() + 1
        if ((x1.toLong() - x0 + 1) * (y1.toLong() - y0 + 1) * (z1.toLong() - z0 + 1) > MAX_PULL_SCAN) return true
        for (x in x0..x1) for (y in y0..y1) for (z in z0..z1) {
            if (cachedBounds(level, x, y, z) && sweepHitsBlock(blockMin, blockMax, boxMin, boxMax, minScale)) return true
        }
        return false
    }

    private val blockCache = BlockBoundsCache()
    private val localBounds = DoubleArray(6)
    private var cacheLevel = WeakReference<Level>(null)
    private val blocksChanged = AtomicBoolean()

    @JvmStatic
    fun onBlocksChanged() = blocksChanged.set(true)

    fun refreshBlockCache() {
        if (blocksChanged.getAndSet(false)) blockCache.clear()
    }

    private fun cachedBounds(level: Level, x: Int, y: Int, z: Int): Boolean {
        val b = localBounds
        val cacheable = BlockBoundsCache.packable(x, y, z)
        val key = BlockBoundsCache.pack(x, y, z)
        if (!cacheable || !blockCache.get(key, b)) {
            blockBounds(level, x, y, z, b)
            if (cacheable) blockCache.put(key, b)
        }
        if (b[0].isNaN()) return false
        setBlockBounds(x, y, z, b[0], b[1], b[2], b[3], b[4], b[5])
        return true
    }

    //? if >1.8.9 {
    private val scanPos = BlockPos.MutableBlockPos()

    private fun blockBounds(level: Level, x: Int, y: Int, z: Int, out: DoubleArray) {
        val pos = scanPos.set(x, y, z)
        val state = level.getBlockState(pos)
        if (state.isAir) return setBounds(out, Double.NaN, 0.0, 0.0, 0.0, 0.0, 0.0)
        if (state.hasBlockEntity()) return setBounds(out, -1.0, -1.0, -1.0, 2.0, 2.0, 2.0)
        val shape = if (state.canOcclude() && state.fluidState.isEmpty) state.getShape(level, pos) else null
        if (shape == null || shape.isEmpty) return setBounds(out, 0.0, 0.0, 0.0, 1.0, 1.0, 1.0)
        setBounds(
            out,
            shape.min(Direction.Axis.X), shape.min(Direction.Axis.Y), shape.min(Direction.Axis.Z),
            shape.max(Direction.Axis.X), shape.max(Direction.Axis.Y), shape.max(Direction.Axis.Z),
        )
    }
    //?} else {
    /*private fun blockBounds(level: Level, x: Int, y: Int, z: Int, out: DoubleArray) {
        val pos = BlockPos(x, y, z)
        when {
            level.isAir(pos) -> setBounds(out, Double.NaN, 0.0, 0.0, 0.0, 0.0, 0.0)
            level.getBlockEntity(pos) != null -> setBounds(out, -1.0, -1.0, -1.0, 2.0, 2.0, 2.0)
            else -> setBounds(out, 0.0, 0.0, 0.0, 1.0, 1.0, 1.0)
        }
    }
    *///?}

    private fun setBounds(out: DoubleArray, minX: Double, minY: Double, minZ: Double, maxX: Double, maxY: Double, maxZ: Double) {
        out[0] = minX
        out[1] = minY
        out[2] = minZ
        out[3] = maxX
        out[4] = maxY
        out[5] = maxZ
    }

    private fun setBlockBounds(
        x: Int, y: Int, z: Int,
        minX: Double, minY: Double, minZ: Double, maxX: Double, maxY: Double, maxZ: Double,
    ) {
        blockMin[0] = x + minX - camX + CONTACT
        blockMin[1] = y + minY - camY + CONTACT
        blockMin[2] = z + minZ - camZ + CONTACT
        blockMax[0] = x + maxX - camX - CONTACT
        blockMax[1] = y + maxY - camY - CONTACT
        blockMax[2] = z + maxZ - camZ - CONTACT
    }

    private fun depthScale(x: Double, y: Double, z: Double): Double {
        val depth = x * fwdX + y * fwdY + z * fwdZ
        if (depth <= NEAR_PLANE) return 1.0
        return 1.0 / ((clampInvTarget + (1.0 / depth - clampInvFar) * clampSquash) * depth)
    }

    internal fun fillBox(
        vc: VertexConsumer,
        minX: Double, minY: Double, minZ: Double, maxX: Double, maxY: Double, maxZ: Double,
        argb: Int,
    ) {
        quad(vc, minX, minY, minZ, maxX, minY, minZ, maxX, minY, maxZ, minX, minY, maxZ, argb)
        quad(vc, minX, maxY, minZ, minX, maxY, maxZ, maxX, maxY, maxZ, maxX, maxY, minZ, argb)
        quad(vc, minX, minY, minZ, minX, maxY, minZ, maxX, maxY, minZ, maxX, minY, minZ, argb)
        quad(vc, minX, minY, maxZ, maxX, minY, maxZ, maxX, maxY, maxZ, minX, maxY, maxZ, argb)
        quad(vc, minX, minY, minZ, minX, minY, maxZ, minX, maxY, maxZ, minX, maxY, minZ, argb)
        quad(vc, maxX, minY, minZ, maxX, maxY, minZ, maxX, maxY, maxZ, maxX, minY, maxZ, argb)
    }

    private val poly = FogPoly()
    private val pieces = ArrayList<FogPoly>()
    private val nextPieces = ArrayList<FogPoly>()
    private val spare = ArrayList<FogPoly>()

    private fun quad(
        vc: VertexConsumer,
        x1: Double, y1: Double, z1: Double,
        x2: Double, y2: Double, z2: Double,
        x3: Double, y3: Double, z3: Double,
        x4: Double, y4: Double, z4: Double,
        argb: Int,
    ) {
        poly.n = 0
        val flat = when (fogMode) {
            HitboxFog.CLEAR -> true
            HitboxFog.UNCUT -> uniformFog(argb)
            else -> false
        }
        if (flat) {
            poly.add(x1, y1, z1, 0.0, 0.0, 0.0)
            poly.add(x2, y2, z2, 0.0, 0.0, 0.0)
            poly.add(x3, y3, z3, 0.0, 0.0, 0.0)
            poly.add(x4, y4, z4, 0.0, 0.0, 0.0)
            fan(vc, poly, if (fogMode == HitboxFog.CLEAR) argb else uniformColor, false)
            return
        }
        if (fogMode == HitboxFog.UNCUT) {
            poly.add(x1, y1, z1, HitboxFog.distanceA(x1, y1, z1), HitboxFog.distanceB(x1, y1, z1), 0.0)
            poly.add(x2, y2, z2, HitboxFog.distanceA(x2, y2, z2), HitboxFog.distanceB(x2, y2, z2), 0.0)
            poly.add(x3, y3, z3, HitboxFog.distanceA(x3, y3, z3), HitboxFog.distanceB(x3, y3, z3), 0.0)
            poly.add(x4, y4, z4, HitboxFog.distanceA(x4, y4, z4), HitboxFog.distanceB(x4, y4, z4), 0.0)
            fan(vc, poly, argb, true)
            return
        }
        poly.add(x1, y1, z1, HitboxFog.distanceA(x1, y1, z1), HitboxFog.distanceB(x1, y1, z1))
        poly.add(x2, y2, z2, HitboxFog.distanceA(x2, y2, z2), HitboxFog.distanceB(x2, y2, z2))
        poly.add(x3, y3, z3, HitboxFog.distanceA(x3, y3, z3), HitboxFog.distanceB(x3, y3, z3))
        poly.add(x4, y4, z4, HitboxFog.distanceA(x4, y4, z4), HitboxFog.distanceB(x4, y4, z4))
        if (!crossesFogCut(poly)) {
            fan(vc, poly, argb, true)
            return
        }
        triangle(vc, 0, 1, 2, argb)
        triangle(vc, 2, 3, 0, argb)
    }

    private fun triangle(vc: VertexConsumer, i: Int, j: Int, k: Int, argb: Int) {
        val tri = take()
        tri.n = 0
        tri.add(poly, i)
        tri.add(poly, j)
        tri.add(poly, k)
        pieces.add(tri)
        for (channel in 0..1) for (cut in fogCuts(channel)) cutPieces(channel, cut)
        for (piece in pieces) piece.refreshDominance()
        cutPieces(FogPoly.DOMINANCE, 0.0)
        for (piece in pieces) {
            fan(vc, piece, argb, true)
            spare.add(piece)
        }
        pieces.clear()
    }

    private fun cutPieces(channel: Int, cut: Double) {
        nextPieces.clear()
        for (piece in pieces) {
            if (piece.straddles(channel, cut)) {
                val below = take()
                val above = take()
                piece.split(channel, cut, below, above)
                nextPieces.add(below)
                nextPieces.add(above)
                spare.add(piece)
            } else {
                nextPieces.add(piece)
            }
        }
        pieces.clear()
        pieces.addAll(nextPieces)
    }

    private fun fogCuts(channel: Int): DoubleArray = if (channel == 0) HitboxFog.cutsA else HitboxFog.cutsB

    private fun crossesFogCut(poly: FogPoly): Boolean =
        poly.straddlesAny(0, HitboxFog.cutsA) || poly.straddlesAny(1, HitboxFog.cutsB) || poly.straddles(FogPoly.DOMINANCE, 0.0)

    private var fogMode = HitboxFog.SPLIT

    private var fogLoA = 0.0
    private var fogLoB = 0.0
    private var fogHiA = 0.0
    private var fogHiB = 0.0
    private var uniformKnown = false
    private var uniformArgb = 0
    private var uniformHit = false
    private var uniformColor = 0

    private fun uniformFog(argb: Int): Boolean {
        if (!uniformKnown || argb != uniformArgb) {
            uniformKnown = true
            uniformArgb = argb
            uniformColor = HitboxFog.apply(fogLoA, fogLoB, argb)
            uniformHit = uniformColor == HitboxFog.apply(fogHiA, fogHiB, argb)
        }
        return uniformHit
    }

    internal fun classifyFog(
        minX: Double, minY: Double, minZ: Double, maxX: Double, maxY: Double, maxZ: Double,
        thickness: Float,
    ) {
        val farX = max(abs(minX), abs(maxX))
        val farY = max(abs(minY), abs(maxY))
        val farZ = max(abs(minZ), abs(maxZ))
        val forward = sqrt(fwdX * fwdX + fwdY * fwdY + fwdZ * fwdZ)
        val reach = max(sqrt(farX * farX + farY * farY + farZ * farZ) * forward, NEAR_PLANE)
        val m = abs(thickness * ribbonScale) * reach * 1.01 + 1.0e-3
        if (!(farX + farY + farZ + m).isFinite()) {
            fogMode = HitboxFog.SPLIT
            return
        }
        val nearX = nearest(minX - m, maxX + m)
        val nearY = nearest(minY - m, maxY + m)
        val nearZ = nearest(minZ - m, maxZ + m)
        val loA = HitboxFog.distanceA(nearX, nearY, nearZ)
        val loB = HitboxFog.distanceB(nearX, nearY, nearZ)
        val hiA = HitboxFog.distanceA(farX + m, farY + m, farZ + m)
        val hiB = HitboxFog.distanceB(farX + m, farY + m, farZ + m)
        fogMode = HitboxFog.classify(loA, loB, hiA, hiB)
        fogLoA = loA
        fogLoB = loB
        fogHiA = hiA
        fogHiB = hiB
        uniformKnown = false
    }

    private fun nearest(lo: Double, hi: Double): Double = if (lo > 0.0) lo else if (hi < 0.0) -hi else 0.0

    private fun take(): FogPoly = if (spare.isEmpty()) FogPoly() else spare.removeAt(spare.size - 1)

    //? if = 1.8.9
    //private val quadData = IntArray(16)

    private fun fan(vc: VertexConsumer, poly: FogPoly, argb: Int, fogged: Boolean) {
        var i = 1
        while (i + 1 < poly.n) {
            vertex(vc, poly, 0, argb, 0, fogged)
            vertex(vc, poly, i, argb, 1, fogged)
            vertex(vc, poly, i + 1, argb, 2, fogged)
            vertex(vc, poly, min(i + 2, poly.n - 1), argb, 3, fogged)
            //? if = 1.8.9
            //vc.vertices(quadData)
            i += 2
        }
    }

    private fun vertex(vc: VertexConsumer, poly: FogPoly, i: Int, argb: Int, slot: Int, fogged: Boolean) {
        val x = poly.x[i]
        val y = poly.y[i]
        val z = poly.z[i]
        // Fog uses the true position to make sure drawing over the entity doesn't bypass fog
        val color = if (fogged) HitboxFog.apply(poly.a[i], poly.b[i], argb) else argb
        val scale = if (clamping) depthScale(x, y, z) else 1.0
        //? if > 1.8.9 {
        vc.addVertex((x * scale).toFloat(), (y * scale).toFloat(), (z * scale).toFloat()).setColor(color)
        //?} else {
        /*val o = slot * 4
        quadData[o] = (x * scale).toFloat().toRawBits()
        quadData[o + 1] = (y * scale).toFloat().toRawBits()
        quadData[o + 2] = (z * scale).toFloat().toRawBits()
        // Convert ARGB to ABGR like BufferBuilder.color
        quadData[o + 3] = (color and 0xFF00FF00.toInt()) or (color ushr 16 and 0xFF) or (color and 0xFF shl 16)
        *///?}
    }

    //? if = 26.1 {
    /*private val hitboxQuads: RenderType = RenderType.create(
        "polyhitbox_quads",
        RenderSetup.builder(
            RenderPipeline.builder()
                .withUniform("DynamicTransforms", UniformType.UNIFORM_BUFFER)
                .withUniform("Projection", UniformType.UNIFORM_BUFFER)
                .withLocation(Identifier.fromNamespaceAndPath("polyhitbox", "pipeline/hitbox_quads"))
                .withVertexShader("core/position_color")
                .withFragmentShader("core/position_color")
                .withColorTargetState(ColorTargetState(BlendFunction.TRANSLUCENT))
                .withVertexFormat(DefaultVertexFormat.POSITION_COLOR, VertexFormat.Mode.QUADS)
                .withDepthStencilState(DepthStencilState.DEFAULT)
                .withCull(false)
                .build()
        ).sortOnUpload().createRenderSetup()
    )
    *///?} elif = 1.21.11 {
    /*private val hitboxQuads: RenderType = RenderType.create(
        "polyhitbox_quads",
        RenderSetup.builder(
            RenderPipeline.builder()
                .withUniform("DynamicTransforms", UniformType.UNIFORM_BUFFER)
                .withUniform("Projection", UniformType.UNIFORM_BUFFER)
                .withLocation(Identifier.fromNamespaceAndPath("polyhitbox", "pipeline/hitbox_quads"))
                .withVertexShader("core/position_color")
                .withFragmentShader("core/position_color")
                .withBlend(BlendFunction.TRANSLUCENT)
                .withVertexFormat(DefaultVertexFormat.POSITION_COLOR, VertexFormat.Mode.QUADS)
                .withDepthTestFunction(DepthTestFunction.LEQUAL_DEPTH_TEST)
                .withDepthWrite(true)
                .withCull(false)
                .build()
        ).sortOnUpload().createRenderSetup()
    )
    *///?}

    //? if >=26.2 {
    private val identityPose = PoseStack()

    private val geometry = SubmitNodeCollector.CustomGeometryRenderer { _, buffer -> drawLevel(buffer) }

    fun submitHitboxes(camera: CameraRenderState, collector: SubmitNodeCollector) {
        refreshBlockCache()
        if (!beginFrame(camera.cullFrustum)) return
        collector.submitCustomGeometry(identityPose, quadsType(), geometry)
    }
    //?} elif >=1.21.10 {
    
    /*fun renderHitboxes(cull: Frustum?) {
        refreshBlockCache()
        if (!drawTargetUsable()) return
        if (!beginFrame(cull)) return
        val type = quadsType()
        val buffer = Minecraft.getInstance().renderBuffers().bufferSource()
        drawLevel(buffer.getBuffer(type))
        buffer.endBatch(type)
    }

    private fun drawTargetUsable(): Boolean {
        val target = Minecraft.getInstance().mainRenderTarget
        val color = RenderSystem.outputColorTextureOverride ?: target.colorTextureView ?: return false
        if (color.isClosed) return false
        if (!target.useDepth) return true
        val depth = RenderSystem.outputDepthTextureOverride ?: target.depthTextureView ?: return false
        return !depth.isClosed
    }
    *///?} elif >1.8.9 {
    /*
    fun renderEntity(entity: Entity, buffer: MultiBufferSource) {
        if (!beginFrame(null)) return
        val player = viewer ?: return
        if (entity === selfInFirstPerson || entity.isInvisible || hiddenGrounded(entity)) return
        val matched = HitboxCategory.match(entity)
        val config = HitboxCategory.effective(matched)
        if (!config.showSide && !config.showOutline && !config.showEyeHeight && !config.showViewRay) return
        when (config.showCondition) {
            0 -> {}
            1 -> if (!toggled) return
            2 -> if (entity !== hovered) return
            else -> return
        }
        if (entity.isInvisibleTo(player)) return
        drawEntity(buffer.getBuffer(quadsType()), entity, config)
    }
    *///?} else {
    /*fun renderHitboxes(cull: Frustum?) {
        refreshBlockCache()
        if (!beginFrame(cull)) return
        val tesselator = Tesselator.getInstance()
        val buffer = tesselator.buffer
        GlStateManager.pushMatrix()
        GlStateManager.translated(eyeOffsetX, eyeOffsetY, eyeOffsetZ)
        GlStateManager.enableDepthTest()
        GlStateManager.depthFunc(GL11.GL_LEQUAL)
        GlStateManager.depthMask(false)
        GlStateManager.disableTexture()
        GlStateManager.disableLighting()
        GlStateManager.disableCull()
        GlStateManager.disableAlphaTest()
        GlStateManager.enableBlend()
        GlStateManager.blendFuncSeparate(770, 771, 1, 0)
        buffer.begin(GL11.GL_QUADS, DefaultVertexFormat.POSITION_COLOR)
        drawLevel(buffer)
        tesselator.end()
        GlStateManager.disableBlend()
        GlStateManager.enableAlphaTest()
        GlStateManager.enableCull()
        GlStateManager.enableLighting()
        GlStateManager.enableTexture()
        GlStateManager.depthMask(true)
        GlStateManager.popMatrix()
    }
    *///?}
}

internal fun sweepHitsBlock(
    blockMin: DoubleArray, blockMax: DoubleArray, boxMin: DoubleArray, boxMax: DoubleArray, minScale: Double,
): Boolean {
    var lo = 1.0
    var hi = 1.0 / minScale
    for (i in 0..2) {
        val a = blockMin[i]
        val b = blockMax[i]
        when {
            a > 0.0 -> hi = min(hi, boxMax[i] / a)
            a < 0.0 -> lo = max(lo, boxMax[i] / a)
            boxMax[i] <= 0.0 -> return false
        }
        when {
            b > 0.0 -> lo = max(lo, boxMin[i] / b)
            b < 0.0 -> hi = min(hi, boxMin[i] / b)
            boxMin[i] >= 0.0 -> return false
        }
    }
    return lo < hi
}

internal class BlockBoundsCache {
    private var keys = LongArray(INITIAL_CAPACITY)
    private var stamps = IntArray(INITIAL_CAPACITY)
    private var values = DoubleArray(INITIAL_CAPACITY * 6)
    private var shift = 64 - Integer.numberOfTrailingZeros(INITIAL_CAPACITY)
    private var stamp = 1
    private var size = 0

    fun clear() {
        size = 0
        if (++stamp == 0) {
            stamps.fill(0)
            stamp = 1
        }
    }

    fun get(key: Long, out: DoubleArray): Boolean {
        val i = find(key)
        if (stamps[i] != stamp) return false
        values.copyInto(out, 0, i * 6, i * 6 + 6)
        return true
    }

    fun put(key: Long, bounds: DoubleArray) {
        if (size >= MAX_SIZE) clear()
        if ((size + 1) * 2 > keys.size) grow()
        val i = find(key)
        if (stamps[i] != stamp) {
            stamps[i] = stamp
            keys[i] = key
            size++
        }
        bounds.copyInto(values, i * 6, 0, 6)
    }

    private fun find(key: Long): Int {
        val mask = keys.size - 1
        var i = (key * -7046029254386353131L ushr shift).toInt()
        while (stamps[i] == stamp && keys[i] != key) i = (i + 1) and mask
        return i
    }

    private fun grow() {
        val oldKeys = keys
        val oldStamps = stamps
        val oldValues = values
        // Allocate before assigning so an OOM can't leave the arrays mismatched
        val newKeys = LongArray(oldKeys.size * 2)
        val newStamps = IntArray(oldKeys.size * 2)
        val newValues = DoubleArray(oldValues.size * 2)
        keys = newKeys
        stamps = newStamps
        values = newValues
        shift--
        for (j in oldKeys.indices) {
            if (oldStamps[j] != stamp) continue
            val i = find(oldKeys[j])
            keys[i] = oldKeys[j]
            stamps[i] = stamp
            oldValues.copyInto(values, i * 6, j * 6, j * 6 + 6)
        }
    }

    companion object {
        private const val INITIAL_CAPACITY = 1024

        private const val MAX_SIZE = 1 shl 16

        private const val HORIZONTAL_LIMIT = 1 shl 25
        private const val VERTICAL_LIMIT = 1 shl 11

        fun packable(x: Int, y: Int, z: Int): Boolean =
            x >= -HORIZONTAL_LIMIT && x < HORIZONTAL_LIMIT && z >= -HORIZONTAL_LIMIT && z < HORIZONTAL_LIMIT &&
                y >= -VERTICAL_LIMIT && y < VERTICAL_LIMIT

        fun pack(x: Int, y: Int, z: Int): Long =
            (x.toLong() and 0x3FFFFFF shl 38) or (z.toLong() and 0x3FFFFFF shl 12) or (y.toLong() and 0xFFF)
    }
}
