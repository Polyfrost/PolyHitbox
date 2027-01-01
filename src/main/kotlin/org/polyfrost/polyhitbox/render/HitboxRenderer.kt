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
import net.minecraft.client.renderer.culling.Frustum
//? if >=26.2
import net.minecraft.client.renderer.state.level.CameraRenderState
import net.minecraft.core.BlockPos
import net.minecraft.world.entity.Entity
import net.minecraft.world.entity.LivingEntity
import net.minecraft.world.entity.player.Player
//? if >=1.21.11 {
import net.minecraft.world.entity.projectile.arrow.AbstractArrow
//?} else {
/*import net.minecraft.world.entity.projectile.AbstractArrow
*///?}
import net.minecraft.world.level.Level
import net.minecraft.world.level.block.SignBlock
//? if >1.8.9 {
import net.minecraft.world.level.BlockGetter
import net.minecraft.world.level.block.AbstractBannerBlock
import net.minecraft.world.level.block.Blocks
import net.minecraft.world.level.block.ShulkerBoxBlock
import net.minecraft.world.level.block.piston.MovingPistonBlock
import net.minecraft.world.level.block.state.BlockState
import net.minecraft.world.phys.shapes.Shapes
import org.joml.Matrix4f
import org.joml.Vector3f
//?}
import org.polyfrost.polyhitbox.api.HitboxColorContext
import org.polyfrost.polyhitbox.api.HitboxColors
import org.polyfrost.polyhitbox.api.HitboxCondition
import org.polyfrost.polyhitbox.api.HitboxElement
import org.polyfrost.polyhitbox.config.HitboxCategory
import org.polyfrost.polyhitbox.config.HitboxConfig
import org.polyfrost.polyhitbox.config.ModConfig
import java.lang.ref.WeakReference
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sqrt
import kotlin.math.tan

//? if >=26.4
import net.minecraft.client.renderer.RenderPassLayouts
//? if >=26.3 {
import com.mojang.renderpearl.api.commands.RenderPass
import net.minecraft.client.renderer.StagedVertexBuffer
import net.minecraft.client.renderer.rendertype.PreparedRenderType
import net.minecraft.client.renderer.rendertype.RenderType
import net.minecraft.util.Util
import java.util.Optional
import java.util.OptionalDouble
//?}
//? if = 1.8.9 {
/*import com.mojang.blaze3d.platform.GlStateManager
import net.minecraft.block.MovingBlock
import net.minecraft.block.material.Material
import net.minecraft.client.render.platform.MemoryTracker
import net.minecraft.client.render.vertex.DefaultVertexFormat
import net.minecraft.client.render.vertex.Tesselator
import net.minecraft.world.level.block.BannerBlock
import net.minecraft.world.phys.AABB
import org.lwjgl.opengl.GL11
*///?}

object HitboxRenderer {
    private const val DASH_STEP = 0.005
    private const val MIN_DASH = 0.03
    private const val MAX_DASHES = 1024.0

    private const val VIEW_RAY_LENGTH = 2.0

    private const val CULL_MARGIN = 0.5

    private const val OPAQUE_PASS = 1
    private const val TRANSLUCENT_PASS = 2

    private const val BLEND_PASS = 4

    private const val EPSILON = 1.0e-12

    private const val NEAR_PLANE = 0.05

    private const val PULL_NEAR = NEAR_PLANE * 1.02

    // Past this many blocks "Thin Lines with Distance" stops growing lines with depth
    private const val THIN_FROM = 4.0

    // Thinned lines stop at one framebuffer pixel since narrower ones can miss every pixel and drop out
    private const val MIN_THIN_PX = 1.0

    private const val FLAT_NEAR = 0.1

    // How far a model may hang outside its hitbox, matching vanilla culling
    private const val MODEL_MARGIN = 0.5

    private const val CONTACT = 1.0e-4

    private const val MAX_MITER = 4.0

    private const val LINE_END = 1.0e-9

    // Matches vanilla rendertype_lines.vsh (VIEW_SHRINK = 1 - 1/256) + VIEW_OFFSET_Z_LAYERING (1 - 1/4096)
    internal const val VIEW_OFFSET_SCALE = (1.0 - 1.0 / 256.0) * (1.0 - 1.0 / 4096.0)

    // The pulled path widens with distance, so a far box (e.g. one lerping across a teleport) would scan billions of blocks
    private const val MAX_PULL_SCAN = 1L shl 16

    private const val BLOCKED_PIECE = 0.125
    private const val MAX_BLOCKED_PIECES = 64
    private const val BLOCKED_CELL = 0.25
    private const val MAX_BLOCKED_CELLS = 16

    private const val MAX_NEARBY = 1024

    private var camX = 0.0
    private var camY = 0.0
    private var camZ = 0.0

    private var fwdX = 0.0
    private var fwdY = 0.0
    private var fwdZ = 0.0

    private var rightX = 0.0
    private var rightY = 0.0
    private var rightZ = 0.0

    private var downX = 0.0
    private var downY = 0.0
    private var downZ = 0.0

    private val projection = FloatArray(16)

    private var eyeOffsetX = 0.0
    private var eyeOffsetY = 0.0
    private var eyeOffsetZ = 0.0

    private var partialTicks = 0f

    private var lastFrameKey = Double.NaN

    private var ribbonScale = 0.0
    private var lastFov = -1f
    private var lastViewportHeight = -1

    private var cullFrustum: Frustum? = null

    //? if >=26.3
    private var chunkFadeDuration = 0L
    private var hovered: Entity? = null
    private var viewer: Player? = null
    private var selfInFirstPerson: Entity? = null
    private var toggled = false
    private var hideAll = false
    private var holding = false

    private var clamping = false
    private var lineLayering = false
    private var clampInvTarget = 0.0
    private var clampInvFar = 0.0
    private var clampSquash = 1.0
    private var blockers = DoubleArray(0)
    private var blockerCount = 0
    private var lastBlocker = 0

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
        val left = camera.leftVector()
        setRight(-left.x().toDouble(), -left.y().toDouble(), -left.z().toDouble())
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
        val left = camera.leftVector
        setRight(-left.x.toDouble(), -left.y.toDouble(), -left.z.toDouble())
    }
    *///?} else {
    /*private val modelView = MemoryTracker.createFloatBuffer(16)
    private val projectionBuffer = MemoryTracker.createFloatBuffer(16)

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
        setRight(m.get(0) / length, m.get(4) / length, m.get(8) / length)
        GlStateManager.getFloat(GL11.GL_PROJECTION_MATRIX, projectionBuffer)
        for (i in 0 until 16) projection[i] = projectionBuffer.get(i)
    }
    *///?}

    //? if >1.8.9 {
    @JvmStatic
    fun captureProjection(matrix: Matrix4f) {
        matrix.get(projection)
        matrix.perspectiveOrigin(projectionEye)
    }

    private val projectionEye = Vector3f()

    internal fun moveToRealEye() {
        val x = projectionEye.x.toDouble()
        val y = projectionEye.y.toDouble()
        val z = projectionEye.z.toDouble()
        if (!(x + y + z).isFinite()) {
            eyeOffsetX = 0.0
            eyeOffsetY = 0.0
            eyeOffsetZ = 0.0
            return
        }
        eyeOffsetX = x * rightX - y * downX - z * fwdX
        eyeOffsetY = x * rightY - y * downY - z * fwdY
        eyeOffsetZ = x * rightZ - y * downZ - z * fwdZ
        camX += eyeOffsetX
        camY += eyeOffsetY
        camZ += eyeOffsetZ
        fun axis(row: Int, right: Double, down: Double, forward: Double) =
            (projection[row] * right - projection[row + 4] * down - projection[row + 8] * forward) / rowLength(row)
        val rx = axis(0, rightX, downX, fwdX)
        val ry = axis(0, rightY, downY, fwdY)
        val rz = axis(0, rightZ, downZ, fwdZ)
        val fx = axis(3, rightX, downX, fwdX)
        val fy = axis(3, rightY, downY, fwdY)
        val fz = axis(3, rightZ, downZ, fwdZ)
        fwdX = fx
        fwdY = fy
        fwdZ = fz
        setRight(rx, ry, rz)
    }
    //?}

    private fun rowLength(row: Int): Double {
        val x = projection[row].toDouble()
        val y = projection[row + 4].toDouble()
        val z = projection[row + 8].toDouble()
        return sqrt(x * x + y * y + z * z)
    }

    internal fun setRight(x: Double, y: Double, z: Double) {
        // Nausea shears the projection, so its right axis can lean into forward
        val along = x * fwdX + y * fwdY + z * fwdZ
        val length = sqrt(x * x + y * y + z * z - along * along)
        rightX = (x - along * fwdX) / length
        rightY = (y - along * fwdY) / length
        rightZ = (z - along * fwdZ) / length
        downX = fwdY * rightZ - fwdZ * rightY
        downY = fwdZ * rightX - fwdX * rightZ
        downZ = fwdX * rightY - fwdY * rightX
    }

    //? if >=1.21.4 {
    private fun partialTick(): Float = Minecraft.getInstance().deltaTracker.getGameTimeDeltaPartialTick(false)
    //?} else {
    /*private fun partialTick(): Float = Minecraft.getInstance().timer.getGameTimeDeltaPartialTick(false)
    *///?}

    // useFovSetting is what renderLevel passes for the level projection
    //? if >=26.1 {
    private fun effectiveFov(camera: Camera): Float = camera.fov
    //?} elif >=1.21.4 {
    /*private fun effectiveFov(camera: Camera): Float = Minecraft.getInstance().gameRenderer.getFov(camera, partialTicks, true)
    *///?} elif >1.8.9 {
    /*private fun effectiveFov(camera: Camera): Float = Minecraft.getInstance().gameRenderer.getFov(camera, partialTicks, true).toFloat()
    *///?} else {
    /*private fun effectiveFov(camera: Entity): Float = Minecraft.getInstance().gameRenderer.getFov(partialTicks, true)
    *///?}

    private fun beginFrame(cull: Frustum?): Boolean {
        if (!active()) return false
        val mc = Minecraft.getInstance()
        val level = mc.level ?: return false
        val player = mc.player ?: return false
        holding = HitboxCategory.anyHolding() && HeldItems.active(player)
        if (!HitboxCategory.anythingVisible(holding)) return false
        val camera = mc.entityRenderDispatcher.camera ?: return false
        readCamera(camera)
        //? if >1.8.9
        moveToRealEye()
        HitboxFog.beginFrame()
        partialTicks = partialTick()
        updateRibbonScale(effectiveFov(camera), mc.window.height)
        val frameKey = level.gameTime.toDouble() + partialTicks
        if (frameKey != lastFrameKey) {
            lastFrameKey = frameKey
            HitboxCategory.resolveColors()
        }
        cullFrustum = cull
        //? if >=26.3
        chunkFadeDuration = Util.toMillis(mc.options.chunkSectionFadeInTime().get())
        //? if = 1.8.9 {
        /*hovered = mc.hitResult?.entity
        *///?} else
        hovered = mc.crosshairPickEntity
        viewer = player
        selfInFirstPerson = if (mc.options.cameraType.isFirstPerson) mc.cameraEntity else null
        toggled = ModConfig.toggled
        hideAll = ModConfig.hideAll
        return true
    }

    // Entities hold on to their level, so keeping them here would keep the previous world in memory
    private fun forgetEntities() {
        hovered = null
        viewer = null
        selfInFirstPerson = null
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

    // Worked out once per frame so both passes agree on each element's alpha
    internal class Drawn(var config: HitboxConfig) {
        var entityId = 0
        var passes = 0

        var sideArgb = 0
        var outlineArgb = 0
        var eyeHeightArgb = 0
        var viewRayArgb = 0

        var minX = 0.0
        var minY = 0.0
        var minZ = 0.0
        var maxX = 0.0
        var maxY = 0.0
        var maxZ = 0.0
        var eyeY = 0.0

        var rayStartX = 0.0
        var rayStartZ = 0.0
        var rayEndX = 0.0
        var rayEndY = 0.0
        var rayEndZ = 0.0

        var clamps = false
        var clampInvTarget = 0.0
        var clampInvFar = 0.0
        var clampSquash = 0.0

        var blockers = DoubleArray(6 * 8)
        var blockerCount = 0

        fun addBlocker(block: DoubleArray) {
            val i = blockerCount++ * 6
            if (i == blockers.size) blockers = blockers.copyOf(i * 2)
            block.copyInto(blockers, i)
        }

        fun color(argb: Int): Int {
            passes = passes or passOf(argb, config.blendMode)
            return argb
        }
    }

    private val drawn = ArrayList<Drawn>()
    private var drawnCount = 0

    private var framePasses = 0

    private fun clearDrawn() {
        drawnCount = 0
        framePasses = 0
    }

    private fun addDrawn(entity: Entity, config: HitboxConfig) {
        if (drawnCount == drawn.size) drawn.add(Drawn(config))
        val d = drawn[drawnCount++]
        d.config = config
        d.entityId = entity.id
        d.passes = 0

        val hover = entity === hovered && config.hoverColor
        val iframe = config.iframeColor && inIframes(entity)
        if (config.showSide) d.sideArgb = d.color(tint(entity, HitboxElement.SIDE, hover, iframe, pick(iframe, hover, config.sideIframeArgb, config.sideHoverArgb, config.sideArgb)))
        if (config.showOutline) d.outlineArgb = d.color(tint(entity, HitboxElement.OUTLINE, hover, iframe, pick(iframe, hover, config.outlineIframeArgb, config.outlineHoverArgb, config.outlineArgb)))
        if (config.showEyeHeight) d.eyeHeightArgb = d.color(tint(entity, HitboxElement.EYE_HEIGHT, hover, iframe, pick(iframe, hover, config.eyeHeightIframeArgb, config.eyeHeightHoverArgb, config.eyeHeightArgb)))
        if (config.showViewRay) d.viewRayArgb = d.color(tint(entity, HitboxElement.VIEW_RAY, hover, iframe, pick(iframe, hover, config.viewRayIframeArgb, config.viewRayHoverArgb, config.viewRayArgb)))

        val delta = partialTicks.toDouble()
        val px = lerp(delta, entity.xo, entity.x)
        val py = lerp(delta, entity.yo, entity.y)
        val pz = lerp(delta, entity.zo, entity.z)
        //? if >1.8.9 {
        val bb = entity.boundingBox
        //?} else {
        /*val pickRadius = if (ModConfig.accurateHitboxes) entity.pickRadius.toDouble() else 0.0
        val bb = entity.boundingBox.inflate(pickRadius)
        *///?}
        val dx = px - entity.x - camX
        val dy = py - entity.y - camY
        val dz = pz - entity.z - camZ
        d.minX = bb.minX + dx
        d.minY = bb.minY + dy
        d.minZ = bb.minZ + dz
        d.maxX = bb.maxX + dx
        d.maxY = bb.maxY + dy
        d.maxZ = bb.maxZ + dz
        //? if >1.8.9 {
        d.eyeY = d.minY + entity.eyeHeight
        //?} else {
        /*d.eyeY = d.minY + pickRadius + entity.eyeHeight
        *///?}

        if (config.showViewRay) {
            val view = entity.getViewVector(partialTicks)
            d.rayStartX = px - camX
            d.rayStartZ = pz - camZ
            d.rayEndX = d.rayStartX + view.x * VIEW_RAY_LENGTH
            d.rayEndY = d.eyeY + view.y * VIEW_RAY_LENGTH
            d.rayEndZ = d.rayStartZ + view.z * VIEW_RAY_LENGTH
        }

        d.blockerCount = 0
        d.clamps = config.drawOverEntity && setClamp(config, d)
        d.clampInvTarget = clampInvTarget
        d.clampInvFar = clampInvFar
        d.clampSquash = clampSquash
        framePasses = framePasses or d.passes
    }

    private fun configFor(entity: Entity): HitboxConfig? {
        if (entity === selfInFirstPerson || entity.isInvisible || hiddenGrounded(entity)) return null
        val matched = HitboxCategory.match(entity)
        val config = HitboxCategory.effective(matched)
        if (!config.showSide && !config.showOutline && !config.showEyeHeight && !config.showViewRay) return null
        val shown = when (config.showCondition) {
            0 -> !hideAll
            1 -> toggled
            2 -> entity === hovered
            HitboxConfig.HOLDING -> holding
            else -> false
        }
        return if (shown) config else null
    }

    private fun collectLevel() {
        clearDrawn()
        val level = Minecraft.getInstance().level ?: return
        val player = viewer ?: return
        for (entity in level.entitiesForRendering()) {
            if (outOfView(entity)) continue
            val config = configFor(entity) ?: continue
            // Cull first because it is pure math while isInvisibleTo walks scoreboard teams
            if (culled(entity, config)) continue
            if (!vanillaVisible(entity)) continue
            if (entity.isInvisibleTo(player)) continue
            addDrawn(entity, config)
        }
        forgetEntities()
    }

    private fun drawLevel(vc: VertexConsumer, pass: Int) {
        for (i in 0 until drawnCount) {
            val d = drawn[i]
            if (d.passes and pass != 0) drawEntity(vc, d, pass)
        }
    }

    private fun passOf(argb: Int, blend: Int): Int = when {
        blend != HitboxConfig.BLEND_NORMAL -> blendPass(blend)
        argb ushr 24 == 255 -> OPAQUE_PASS
        else -> TRANSLUCENT_PASS
    }

    private fun blendPass(mode: Int): Int = BLEND_PASS shl (mode - HitboxConfig.BLEND_ADDITIVE)

    private fun drawsBlend(mode: Int): Boolean = framePasses and blendPass(mode) != 0

    //? if >=26.3 {
    private fun vanillaVisible(entity: Entity): Boolean {
        val frustum = cullFrustum ?: return false
        return Minecraft.getInstance().levelExtractor.isEntityVisible(entity, frustum, camX, camY, camZ, partialTicks, chunkFadeDuration)
    }
    //?} elif >=26.2 {
    /*private fun vanillaVisible(entity: Entity): Boolean {
        val frustum = cullFrustum ?: return false
        return Minecraft.getInstance().levelExtractor.isEntityVisible(entity, frustum, camX, camY, camZ)
    }
    *///?} elif >=1.21.11 {
    /*// The vanilla hitbox debug renderer only frustum culls here
    private fun vanillaVisible(entity: Entity): Boolean = true
    *///?} else {
    /*private fun vanillaVisible(entity: Entity): Boolean {
        val mc = Minecraft.getInstance()
        val frustum = cullFrustum ?: return false
        val player = viewer ?: return false
        if (!mc.entityRenderDispatcher.shouldRender(entity, frustum, camX, camY, camZ) && !entity.hasIndirectPassenger(player)) return false
        //? if >1.8.9 {
        val pos = entity.blockPosition()
        //?} else
        //val pos = BlockPos(entity)
        return mc.level?.isOutsideBuildHeight(pos.y) == true || mc.levelRenderer.isSectionCompiled(pos)
    }
    *///?}

    // Cull where drawEntity draws, which can lag far behind after an interpolated teleport
    private fun outOfView(entity: Entity): Boolean {
        val delta = partialTicks.toDouble()
        val bb = entity.boundingBox
        val ex = (bb.minX + bb.maxX) * 0.5 + lerp(delta, entity.xo, entity.x) - entity.x - camX
        val ey = (bb.minY + bb.maxY) * 0.5 + lerp(delta, entity.yo, entity.y) - entity.y - camY
        val ez = (bb.minZ + bb.maxZ) * 0.5 + lerp(delta, entity.zo, entity.z) - entity.z - camZ
        val distanceSq = ex * ex + ey * ey + ez * ez
        if (distanceSq.isNaN()) return true
        val rx = (bb.maxX - bb.minX) * 0.5
        val ry = (bb.maxY - bb.minY) * 0.5
        val rz = (bb.maxZ - bb.minZ) * 0.5
        val margin = sqrt(rx * rx + ry * ry + rz * rz) + CULL_MARGIN + VIEW_RAY_LENGTH
        return ex * fwdX + ey * fwdY + ez * fwdZ < -margin || !entity.shouldRenderAtSqrDistance(distanceSq)
    }

    private fun culled(entity: Entity, config: HitboxConfig): Boolean {
        val frustum = cullFrustum ?: return false
        val delta = partialTicks.toDouble()
        val reach = CULL_MARGIN + if (config.showViewRay) VIEW_RAY_LENGTH else 0.0
        val bb = entity.boundingBox.move(
            lerp(delta, entity.xo, entity.x) - entity.x,
            lerp(delta, entity.yo, entity.y) - entity.y,
            lerp(delta, entity.zo, entity.z) - entity.z,
        )
        return !frustum.isVisible(bb.inflate(reach))
    }

    private fun lerp(delta: Double, start: Double, end: Double): Double = start + delta * (end - start)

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
        val providers = HitboxColors.snapshot()
        if (providers.isEmpty()) return argb
        val context = Context(entity, element, hover, iframe)
        var result = argb
        for (provider in providers) {
            try {
                result = provider.color(context, result)
            } catch (error: Throwable) {
                HitboxColors.disable(provider, error)
            }
        }
        return result
    }

    private var blendMode = HitboxConfig.BLEND_NORMAL

    internal fun drawEntity(vc: VertexConsumer, d: Drawn, pass: Int) {
        val config = d.config
        blendMode = config.blendMode
        clamping = d.clamps
        clampInvTarget = d.clampInvTarget
        clampInvFar = d.clampInvFar
        clampSquash = d.clampSquash
        blockers = d.blockers
        blockerCount = if (d.clamps) d.blockerCount else 0
        lastBlocker = 0

        if (config.flat) {
            drawFlat(vc, d, pass)
            drawViewRay(vc, d, pass)
            return
        }
        if (config.showSide && passOf(d.sideArgb, config.blendMode) == pass) {
            lineLayering = false
            classifyFog(d.minX, d.minY, d.minZ, d.maxX, d.maxY, d.maxZ, 0f)
            fillBox(vc, d.minX, d.minY, d.minZ, d.maxX, d.maxY, d.maxZ, d.sideArgb, config.blendMode == HitboxConfig.BLEND_INVERT)
        }
        lineLayering = true
        if (config.showOutline && passOf(d.outlineArgb, config.blendMode) == pass) {
            val thickness = config.outlineThickness
            classifyFog(d.minX, d.minY, d.minZ, d.maxX, d.maxY, d.maxZ, thickness)
            styledBox(vc, config, config.lineMode, d.minX, d.minY, d.minZ, d.maxX, d.maxY, d.maxZ, d.outlineArgb, thickness)
        }
        if (config.showEyeHeight && passOf(d.eyeHeightArgb, config.blendMode) == pass) {
            val thickness = config.eyeHeightThickness
            classifyFog(d.minX, d.eyeY - 0.01, d.minZ, d.maxX, d.eyeY + 0.01, d.maxZ, thickness)
            styledBox(vc, config, config.innerLineMode, d.minX, d.eyeY - 0.01, d.minZ, d.maxX, d.eyeY + 0.01, d.maxZ, d.eyeHeightArgb, thickness)
        }
        drawViewRay(vc, d, pass)
    }

    private fun drawViewRay(vc: VertexConsumer, d: Drawn, pass: Int) {
        val config = d.config
        clamping = false
        blockerCount = 0
        if (config.showViewRay && passOf(d.viewRayArgb, config.blendMode) == pass) {
            viewRay(vc, config, d.rayStartX, d.eyeY, d.rayStartZ, d.rayEndX, d.rayEndY, d.rayEndZ, d.viewRayArgb, config.viewRayThickness)
        }
        lineLayering = false
    }

    private val flat = FlatShape()
    private val cornerRight = DoubleArray(8)
    private val cornerDown = DoubleArray(8)
    private val cornerDepth = DoubleArray(8)
    private var flatDepth = 0.0
    private var flatPulled = 0.0
    private var flatMiddle = 0.0
    private var flatFloor = 0.0

    internal fun drawFlat(vc: VertexConsumer, d: Drawn, pass: Int) {
        val config = d.config
        val blend = config.blendMode
        val side = config.showSide && passOf(d.sideArgb, blend) == pass
        val outline = config.showOutline && passOf(d.outlineArgb, blend) == pass
        val eyeHeight = config.showEyeHeight && passOf(d.eyeHeightArgb, blend) == pass
        if (!side && !outline && !eyeHeight) return
        if (!flatten(d)) return
        classifyFlatFog(4f * max(config.outlineThickness, config.eyeHeightThickness))
        if (side) {
            lineLayering = false
            var i = 1
            while (i + 1 < flat.n) {
                val last = min(i + 2, flat.n - 1)
                flatQuad(vc, flat.x[0], flat.y[0], flat.x[i], flat.y[i], flat.x[i + 1], flat.y[i + 1], flat.x[last], flat.y[last], d.sideArgb)
                i += 2
            }
        }
        lineLayering = true
        if (outline) flatOutline(vc, config, d.outlineArgb)
        if (eyeHeight) {
            val x = (d.minX + d.maxX) * 0.5
            val z = (d.minZ + d.maxZ) * 0.5
            val depth = x * fwdX + d.eyeY * fwdY + z * fwdZ
            val y = (x * downX + d.eyeY * downY + z * downZ) / depth
            if (depth >= NEAR_PLANE && flat.chord(y)) {
                val half = flatHalfWidth(config.eyeHeightThickness)
                val from = flat.chordStart
                val length = flat.chordEnd - from
                linePieces(config.innerLineMode, length, flatDash(config, length)) { start, end ->
                    flatQuad(vc, from + start, y - half, from + end, y - half, from + end, y + half, from + start, y + half, d.eyeHeightArgb)
                }
            }
        }
        lineLayering = false
    }

    private fun flatten(d: Drawn): Boolean {
        for (i in 0 until 8) {
            val x = if (i and 1 == 0) d.minX else d.maxX
            val y = if (i and 2 == 0) d.minY else d.maxY
            val z = if (i and 4 == 0) d.minZ else d.maxZ
            cornerRight[i] = x * rightX + y * rightY + z * rightZ
            cornerDown[i] = x * downX + y * downY + z * downZ
            cornerDepth[i] = x * fwdX + y * fwdY + z * fwdZ
        }
        flat.clear()
        val closest = flat.addBox(cornerRight, cornerDown, cornerDepth, NEAR_PLANE)
        if (closest.isNaN()) return false
        val config = d.config
        val middle = ((d.minX + d.maxX) * fwdX + (d.minY + d.maxY) * fwdY + (d.minZ + d.maxZ) * fwdZ) * 0.5
        flatPulled = max(closest, FLAT_NEAR)
        flatMiddle = max(middle, FLAT_NEAR)
        flatDepth = if (d.clamps) flatPulled else flatMiddle
        flatFloor = d.minY
        val pixel = 2.0 * ribbonScale / HitboxConfig.VANILLA_WIDTH
        if (!flat.build(config.flatShape, pixel * 0.5, screenEdge(0), screenEdge(1))) return false
        if (config.flatKeepOnScreen) {
            val inset = pixel * (config.outlineThickness * HitboxConfig.VANILLA_WIDTH * 0.5 + 1.0)
            for (axis in 0..1) {
                clipToScreen(axis, 1.0, inset)
                clipToScreen(axis, -1.0, inset)
            }
        }
        return flat.n >= 3
    }

    private fun clipToScreen(axis: Int, sign: Double, inset: Double) {
        flat.clip(if (axis == 0) sign else 0.0, if (axis == 1) sign else 0.0, screenEdge(axis) - inset)
    }

    private fun screenEdge(axis: Int): Double = rowLength(3) / rowLength(axis)

    private fun flatHalfWidth(thickness: Float): Double = thickness * ribbonScale * widthDepth(flatDepth, thickness) / flatDepth

    private fun flatDash(config: HitboxConfig, length: Double): Double =
        max(max(config.dashFactor * DASH_STEP, MIN_DASH) / flatDepth, length / MAX_DASHES)

    private fun flatOutline(vc: VertexConsumer, config: HitboxConfig, argb: Int) {
        val half = flatHalfWidth(config.outlineThickness)
        val n = flat.n
        val x = flat.x
        val y = flat.y
        for (i in 0 until n) {
            val j = (i + 1) % n
            val length = hypot(x[j] - x[i], y[j] - y[i])
            val ux = (x[j] - x[i]) / length
            val uy = (y[j] - y[i]) / length
            val startLean = lean((i + n - 1) % n, i, ux, uy) * half
            val endLean = -lean(j, (j + 1) % n, ux, uy) * half
            linePieces(config.lineMode, length, flatDash(config, length)) { start, end ->
                val from = if (start == 0.0) startLean else 0.0
                val to = if (end > length - LINE_END) endLean else 0.0
                // The inner edge stops where its two corners meet, so a short piece never folds over itself
                val inner = min(1.0, (end - start) / (from - to))
                flatQuad(
                    vc,
                    x[i] + ux * (start - from) + uy * half, y[i] + uy * (start - from) - ux * half,
                    x[i] + ux * (end - to) + uy * half, y[i] + uy * (end - to) - ux * half,
                    x[i] + ux * (end + to * inner) - uy * half, y[i] + uy * (end + to * inner) + ux * half,
                    x[i] + ux * (start + from * inner) - uy * half, y[i] + uy * (start + from * inner) + ux * half,
                    argb,
                )
            }
        }
    }

    private fun lean(from: Int, to: Int, ux: Double, uy: Double): Double {
        val dx = flat.x[to] - flat.x[from]
        val dy = flat.y[to] - flat.y[from]
        val length = hypot(dx, dy)
        val cross = (dx * uy - dy * ux) / length
        val dot = (dx * ux + dy * uy) / length
        return min(abs(cross) / max(1.0 + dot, EPSILON), MAX_MITER)
    }

    private fun flatDepthAt(x: Double, y: Double): Double {
        val slope = fwdY + x * rightY + y * downY
        if (flatFloor >= 0.0 || slope * flatDepth >= flatFloor) return flatDepth
        return max(flatFloor / slope * VIEW_OFFSET_SCALE, min(flatDepth, FLAT_NEAR))
    }

    private fun aboveFloor(x: Double, y: Double): Double =
        if (flatFloor >= 0.0) 1.0 else (fwdY + x * rightY + y * downY) * flatDepth - flatFloor

    private val quadX = DoubleArray(4)
    private val quadY = DoubleArray(4)
    private val quadAbove = DoubleArray(4)

    // Six fits a cut through all four sides, which rounding can cause on a nearly flat quad
    private val cutX = DoubleArray(6)
    private val cutY = DoubleArray(6)

    private fun flatQuad(
        vc: VertexConsumer,
        x1: Double, y1: Double, x2: Double, y2: Double, x3: Double, y3: Double, x4: Double, y4: Double,
        argb: Int,
    ) {
        if (blockerCount == 0) {
            flatCut(vc, x1, y1, x2, y2, x3, y3, x4, y4, argb)
            return
        }
        setCorner(0, x1, y1, 0.0)
        setCorner(1, x2, y2, 0.0)
        setCorner(2, x3, y3, 0.0)
        setCorner(3, x4, y4, 0.0)
        splitQuad((if (lineLayering) BLOCKED_PIECE else BLOCKED_CELL) / flatMiddle, if (lineLayering) MAX_BLOCKED_PIECES else MAX_BLOCKED_CELLS, ::flatCellBlocked) { blocked ->
            clamping = !blocked
            flatDepth = if (clamping) flatPulled else flatMiddle
            flatCut(vc, cell[0], cell[1], cell[3], cell[4], cell[6], cell[7], cell[9], cell[10], argb)
        }
        clamping = true
        flatDepth = flatPulled
    }

    private fun flatCellBlocked(): Boolean {
        clearBounds()
        var minScale = 1.0
        for (i in 0 until 12 step 3) {
            val x = cell[i]
            val y = cell[i + 1]
            val dirX = fwdX + x * rightX + y * downX
            val dirY = fwdY + x * rightY + y * downY
            val dirZ = fwdZ + x * rightZ + y * downZ
            flatDepth = flatPulled
            val pulled = flatDepthAt(x, y)
            flatDepth = flatMiddle
            val middle = flatDepthAt(x, y)
            minScale = min(minScale, depthScale(dirX * pulled, dirY * pulled, dirZ * pulled) * pulled / middle)
            addBounds(dirX * middle, dirY * middle, dirZ * middle)
            addFloorCut(dirX, dirY, dirZ)
        }
        return pathBlocked(minScale)
    }

    private fun flatCut(
        vc: VertexConsumer,
        x1: Double, y1: Double, x2: Double, y2: Double, x3: Double, y3: Double, x4: Double, y4: Double,
        argb: Int,
    ) {
        val a1 = aboveFloor(x1, y1)
        val a2 = aboveFloor(x2, y2)
        val a3 = aboveFloor(x3, y3)
        val a4 = aboveFloor(x4, y4)
        if (min(min(a1, a2), min(a3, a4)) >= 0.0 || max(max(a1, a2), max(a3, a4)) <= 0.0) {
            flatPiece(vc, x1, y1, x2, y2, x3, y3, x4, y4, argb)
            return
        }
        quadX[0] = x1; quadX[1] = x2; quadX[2] = x3; quadX[3] = x4
        quadY[0] = y1; quadY[1] = y2; quadY[2] = y3; quadY[3] = y4
        quadAbove[0] = a1; quadAbove[1] = a2; quadAbove[2] = a3; quadAbove[3] = a4
        for (above in 0..1) {
            var n = 0
            for (i in 0..3) {
                val j = (i + 1) % 4
                val inside = quadAbove[i] >= 0.0 == (above == 1)
                if (inside) {
                    cutX[n] = quadX[i]
                    cutY[n++] = quadY[i]
                }
                if (quadAbove[i] >= 0.0 != quadAbove[j] >= 0.0) {
                    val t = quadAbove[i] / (quadAbove[i] - quadAbove[j])
                    cutX[n] = quadX[i] + (quadX[j] - quadX[i]) * t
                    cutY[n++] = quadY[i] + (quadY[j] - quadY[i]) * t
                }
            }
            var i = 1
            while (i + 1 < n) {
                val last = min(i + 2, n - 1)
                flatPiece(vc, cutX[0], cutY[0], cutX[i], cutY[i], cutX[i + 1], cutY[i + 1], cutX[last], cutY[last], argb)
                i += 2
            }
        }
    }

    private fun flatPiece(
        vc: VertexConsumer,
        x1: Double, y1: Double, x2: Double, y2: Double, x3: Double, y3: Double, x4: Double, y4: Double,
        argb: Int,
    ) {
        val d1 = flatDepthAt(x1, y1)
        val d2 = flatDepthAt(x2, y2)
        val d3 = flatDepthAt(x3, y3)
        val d4 = flatDepthAt(x4, y4)
        quad(
            vc,
            (fwdX + x1 * rightX + y1 * downX) * d1, (fwdY + x1 * rightY + y1 * downY) * d1, (fwdZ + x1 * rightZ + y1 * downZ) * d1,
            (fwdX + x2 * rightX + y2 * downX) * d2, (fwdY + x2 * rightY + y2 * downY) * d2, (fwdZ + x2 * rightZ + y2 * downZ) * d2,
            (fwdX + x3 * rightX + y3 * downX) * d3, (fwdY + x3 * rightY + y3 * downY) * d3, (fwdZ + x3 * rightZ + y3 * downZ) * d3,
            (fwdX + x4 * rightX + y4 * downX) * d4, (fwdY + x4 * rightY + y4 * downY) * d4, (fwdZ + x4 * rightZ + y4 * downZ) * d4,
            argb,
        )
    }

    private fun classifyFlatFog(thickness: Float) {
        clearBounds()
        addFlatBounds()
        if (blockerCount > 0) {
            flatDepth = flatMiddle
            addFlatBounds()
            flatDepth = flatPulled
        }
        classifyFog(boxMin[0], boxMin[1], boxMin[2], boxMax[0], boxMax[1], boxMax[2], thickness)
    }

    private fun addFlatBounds() {
        for (i in 0 until flat.n) {
            val x = flat.x[i]
            val y = flat.y[i]
            val depth = flatDepthAt(x, y)
            val dirX = fwdX + x * rightX + y * downX
            val dirY = fwdY + x * rightY + y * downY
            val dirZ = fwdZ + x * rightZ + y * downZ
            addBounds(dirX * depth, dirY * depth, dirZ * depth)
            addFloorCut(dirX, dirY, dirZ)
        }
    }

    private fun addFloorCut(dirX: Double, dirY: Double, dirZ: Double) {
        if (flatFloor < 0.0 && dirY * flatDepth < flatFloor) addBounds(dirX * flatDepth, flatFloor, dirZ * flatDepth)
    }

    internal fun viewRay(
        vc: VertexConsumer, config: HitboxConfig,
        ax: Double, ay: Double, az: Double, bx: Double, by: Double, bz: Double,
        argb: Int, thickness: Float,
    ) {
        lineLayering = true
        classifyFog(min(ax, bx), min(ay, by), min(az, bz), max(ax, bx), max(ay, by), max(az, bz), thickness)
        styledEdge(vc, config, config.innerLineMode, ax, ay, az, bx, by, bz, argb, thickness)
        lineLayering = false
    }

    private fun styledBox(
        vc: VertexConsumer, config: HitboxConfig, mode: Int,
        minX: Double, minY: Double, minZ: Double, maxX: Double, maxY: Double, maxZ: Double,
        argb: Int, thickness: Float,
    ) {
        styledEdge(vc, config, mode, minX, minY, minZ, maxX, minY, minZ, argb, thickness)
        styledEdge(vc, config, mode, maxX, minY, minZ, maxX, minY, maxZ, argb, thickness)
        styledEdge(vc, config, mode, maxX, minY, maxZ, minX, minY, maxZ, argb, thickness)
        styledEdge(vc, config, mode, minX, minY, maxZ, minX, minY, minZ, argb, thickness)
        styledEdge(vc, config, mode, minX, maxY, minZ, maxX, maxY, minZ, argb, thickness)
        styledEdge(vc, config, mode, maxX, maxY, minZ, maxX, maxY, maxZ, argb, thickness)
        styledEdge(vc, config, mode, maxX, maxY, maxZ, minX, maxY, maxZ, argb, thickness)
        styledEdge(vc, config, mode, minX, maxY, maxZ, minX, maxY, minZ, argb, thickness)
        styledEdge(vc, config, mode, minX, minY, minZ, minX, maxY, minZ, argb, thickness)
        styledEdge(vc, config, mode, maxX, minY, minZ, maxX, maxY, minZ, argb, thickness)
        styledEdge(vc, config, mode, maxX, minY, maxZ, maxX, maxY, maxZ, argb, thickness)
        styledEdge(vc, config, mode, minX, minY, maxZ, minX, maxY, maxZ, argb, thickness)
    }

    private fun styledEdge(
        vc: VertexConsumer, config: HitboxConfig, mode: Int,
        ax: Double, ay: Double, az: Double, bx: Double, by: Double, bz: Double,
        argb: Int, thickness: Float,
    ) {
        val split = blockerCount > 0 && lineBlocked(ax, ay, az, bx, by, bz)
        if (mode == HitboxConfig.NORMAL && !split) {
            ribbon(vc, ax, ay, az, bx, by, bz, thickness, argb, false)
            return
        }
        val dx = bx - ax
        val dy = by - ay
        val dz = bz - az
        val total = sqrt(dx * dx + dy * dy + dz * dz)
        if (!total.isFinite() || total < 1.0e-6) return
        val dashLength = max(max(config.dashFactor * DASH_STEP, MIN_DASH), total / MAX_DASHES)
        val ux = dx / total
        val uy = dy / total
        val uz = dz / total
        linePieces(mode, total, dashLength) { start, end ->
            fun draw(from: Double, to: Double, blocked: Boolean) = ribbon(
                vc,
                ax + ux * from, ay + uy * from, az + uz * from,
                ax + ux * to, ay + uy * to, az + uz * to,
                thickness, argb, blocked,
            )
            if (!split) {
                draw(start, end, false)
            } else {
                val pieces = ceil((end - start) / BLOCKED_PIECE).toInt().coerceIn(1, MAX_BLOCKED_PIECES)
                var runStart = start
                var runBlocked = false
                for (i in 0 until pieces) {
                    val from = start + (end - start) * i / pieces
                    val to = start + (end - start) * (i + 1) / pieces
                    val blocked = lineBlocked(
                        ax + ux * from, ay + uy * from, az + uz * from,
                        ax + ux * to, ay + uy * to, az + uz * to,
                    )
                    if (i > 0 && blocked != runBlocked) {
                        draw(runStart, from, runBlocked)
                        runStart = from
                    }
                    runBlocked = blocked
                }
                draw(runStart, end, runBlocked)
            }
        }
    }

    private fun ribbon(
        vc: VertexConsumer,
        startX: Double, startY: Double, startZ: Double, endX: Double, endY: Double, endZ: Double,
        thickness: Float, argb: Int, blocked: Boolean,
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

        // both ends share one side vector because d × b = d × (a + d) = d × a
        val nx = dy * az - dz * ay
        val ny = dz * ax - dx * az
        val nz = dx * ay - dy * ax
        val along = nx * fwdX + ny * fwdY + nz * fwdZ
        val cx = nx - along * fwdX
        val cy = ny - along * fwdY
        val cz = nz - along * fwdZ
        val lengthSq = cx * cx + cy * cy + cz * cz
        val unit = if (lengthSq < EPSILON) 0.0 else thickness * ribbonScale / sqrt(lengthSq)
        val sa = unit * widthDepth(ax * fwdX + ay * fwdY + az * fwdZ, thickness)
        val sb = unit * widthDepth(bx * fwdX + by * fwdY + bz * fwdZ, thickness)
        val pulled = clamping
        clamping = pulled && !blocked
        quad(
            vc,
            ax + cx * sa, ay + cy * sa, az + cz * sa,
            bx + cx * sb, by + cy * sb, bz + cz * sb,
            bx - cx * sb, by - cy * sb, bz - cz * sb,
            ax - cx * sa, ay - cy * sa, az - cz * sa,
            argb,
        )
        clamping = pulled
    }

    // world-space width grows with depth so the ribbon keeps a constant on-screen width
    private fun widthDepth(depth: Double, thickness: Float): Double {
        val clamped = max(depth, NEAR_PLANE)
        if (!ModConfig.thinWithDistance) return clamped
        val floor = min(1.0, MIN_THIN_PX / (thickness * HitboxConfig.VANILLA_WIDTH))
        return max(min(clamped, THIN_FROM), clamped * floor)
    }

    private fun setClamp(config: HitboxConfig, d: Drawn): Boolean {
        val minX = d.minX
        val minY = d.minY
        val minZ = d.minZ
        val maxX = d.maxX
        val maxY = d.maxY
        val maxZ = d.maxZ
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
        val target = max(modelNear, PULL_NEAR)
        if (boxFar <= target) return false
        clampInvTarget = 1.0 / target
        clampInvFar = 1.0 / boxFar
        val span = 1.0 / max(boxNear, NEAR_PLANE) - clampInvFar
        clampSquash = if (span > 0.0) min(1.0, (1.0 / PULL_NEAR - clampInvTarget) / span) else 1.0
        clearBounds()
        if (config.flat) {
            if (!flatten(d)) return false
            flatDepth = flatMiddle
            addFlatBounds()
            return findBlockers(d, min(1.0, depthScaleAt(flatPulled) * flatPulled / flatMiddle))
        }
        addBounds(minX, minY, minZ)
        addBounds(maxX, maxY, maxZ)
        return findBlockers(d, target / boxFar)
    }

    private val boxMin = DoubleArray(3)
    private val boxMax = DoubleArray(3)
    private val block = DoubleArray(6)

    private fun clearBounds() {
        for (i in 0..2) {
            boxMin[i] = Double.MAX_VALUE
            boxMax[i] = -Double.MAX_VALUE
        }
    }

    private fun addBounds(x: Double, y: Double, z: Double) {
        boxMin[0] = min(boxMin[0], x)
        boxMin[1] = min(boxMin[1], y)
        boxMin[2] = min(boxMin[2], z)
        boxMax[0] = max(boxMax[0], x)
        boxMax[1] = max(boxMax[1], y)
        boxMax[2] = max(boxMax[2], z)
    }

    private fun findBlockers(d: Drawn, minScale: Double): Boolean {
        val level = Minecraft.getInstance().level ?: return false
        if (cacheLevel.get() !== level) {
            blockCache.clear()
            nearbyBlocks.clear()
            cacheLevel = WeakReference(level)
        }
        val x0 = floor(min(boxMin[0], boxMin[0] * minScale) + camX).toInt() - 1
        val y0 = floor(min(boxMin[1], boxMin[1] * minScale) + camY).toInt() - 1
        val z0 = floor(min(boxMin[2], boxMin[2] * minScale) + camZ).toInt() - 1
        val x1 = floor(max(boxMax[0], boxMax[0] * minScale) + camX).toInt() + 1
        val y1 = floor(max(boxMax[1], boxMax[1] * minScale) + camY).toInt() + 1
        val z1 = floor(max(boxMax[2], boxMax[2] * minScale) + camZ).toInt() + 1
        if ((x1.toLong() - x0 + 1) * (y1.toLong() - y0 + 1) * (z1.toLong() - z0 + 1) > MAX_PULL_SCAN) return false
        var nearby = nearbyBlocks[d.entityId]
        if (nearby == null || !nearby.covers(x0, y0, z0, x1, y1, z1)) {
            nearby = scanBlocks(level, x0, y0, z0, x1, y1, z1)
            if (nearbyBlocks.size >= MAX_NEARBY) nearbyBlocks.clear()
            if (nearby.reusable) nearbyBlocks[d.entityId] = nearby else nearbyBlocks.remove(d.entityId)
        }
        val boxes = nearby.boxes
        for (i in 0 until nearby.size step 6) {
            block[0] = boxes[i] - camX + CONTACT
            block[1] = boxes[i + 1] - camY + CONTACT
            block[2] = boxes[i + 2] - camZ + CONTACT
            block[3] = boxes[i + 3] - camX - CONTACT
            block[4] = boxes[i + 4] - camY - CONTACT
            block[5] = boxes[i + 5] - camZ - CONTACT
            if (sweepHitsBlock(block, 0, boxMin, boxMax, minScale)) d.addBlocker(block)
        }
        return true
    }

    private class NearbyBlocks(
        private val x0: Int, private val y0: Int, private val z0: Int,
        private val x1: Int, private val y1: Int, private val z1: Int,
        val boxes: DoubleArray, val size: Int, val reusable: Boolean,
    ) {
        fun covers(x0: Int, y0: Int, z0: Int, x1: Int, y1: Int, z1: Int): Boolean =
            x0 >= this.x0 && y0 >= this.y0 && z0 >= this.z0 && x1 <= this.x1 && y1 <= this.y1 && z1 <= this.z1
    }

    private fun scanBlocks(level: Level, x0: Int, y0: Int, z0: Int, x1: Int, y1: Int, z1: Int): NearbyBlocks {
        scanUncached = false
        var size = 0
        for (x in x0..x1) for (y in y0..y1) for (z in z0..z1) {
            val boxes = cachedBoxes(level, x, y, z)
            for (i in boxes.indices step 6) {
                if (x + boxes[i] >= x1 || x + boxes[i + 3] <= x0 + 1) continue
                if (y + boxes[i + 1] >= y1 || y + boxes[i + 4] <= y0 + 1) continue
                if (z + boxes[i + 2] >= z1 || z + boxes[i + 5] <= z0 + 1) continue
                if (size == found.size) found = found.copyOf(size * 2)
                for (axis in 0..2) {
                    val origin = if (axis == 0) x else if (axis == 1) y else z
                    found[size + axis] = origin + boxes[i + axis]
                    found[size + 3 + axis] = origin + boxes[i + 3 + axis]
                }
                size += 6
            }
        }
        val reusable = !scanUncached
        return NearbyBlocks(x0, y0, z0, x1, y1, z1, if (reusable) found.copyOf(size) else found, size, reusable)
    }

    private fun lineBlocked(
        ax: Double, ay: Double, az: Double, bx: Double, by: Double, bz: Double,
    ): Boolean {
        clearBounds()
        addBounds(ax, ay, az)
        addBounds(bx, by, bz)
        return pathBlocked(min(1.0, min(depthScale(ax, ay, az), depthScale(bx, by, bz))))
    }

    private fun pathBlocked(minScale: Double): Boolean {
        var i = lastBlocker
        repeat(blockerCount) {
            if (sweepHitsBlock(blockers, i * 6, boxMin, boxMax, minScale)) {
                lastBlocker = i
                return true
            }
            if (++i == blockerCount) i = 0
        }
        return false
    }

    private val blockCache = BlockBoundsCache()

    private val nearbyBlocks = HashMap<Int, NearbyBlocks>()
    private var scanUncached = false
    private var found = DoubleArray(6 * 8)
    private val noBoxes = DoubleArray(0)
    private val fullBox = doubleArrayOf(0.0, 0.0, 0.0, 1.0, 1.0, 1.0)
    private val bannerBox = doubleArrayOf(0.0, -1.0, 0.0, 1.0, 2.0, 1.0)
    private val movingBox = doubleArrayOf(-1.0, -1.0, -1.0, 2.0, 2.0, 2.0)
    private var cacheLevel = WeakReference<Level>(null)
    private val blocksChanged = AtomicBoolean()

    @JvmStatic
    fun onBlocksChanged() = blocksChanged.set(true)

    fun refreshBlockCache() {
        if (!blocksChanged.getAndSet(false)) return
        blockCache.clear()
        nearbyBlocks.clear()
    }

    private fun cachedBoxes(level: Level, x: Int, y: Int, z: Int): DoubleArray {
        if (!BlockBoundsCache.packable(x, y, z)) {
            scanUncached = true
            return blockBoxes(level, x, y, z)
        }
        val key = BlockBoundsCache.pack(x, y, z)
        blockCache.get(key)?.let { return it }
        val boxes = blockBoxes(level, x, y, z)
        //? if >1.8.9 {
        if (level.getBlockState(scanPos).block is ShulkerBoxBlock) {
            scanUncached = true
            return boxes
        }
        //?}
        blockCache.put(key, boxes)
        return boxes
    }

    //? if >1.8.9 {
    private val scanPos = BlockPos.MutableBlockPos()

    private fun blockBoxes(level: Level, x: Int, y: Int, z: Int): DoubleArray {
        val pos = scanPos.set(x, y, z)
        return blockBoxes(level, pos, level.getBlockState(pos))
    }

    internal fun blockBoxes(level: BlockGetter, pos: BlockPos, state: BlockState): DoubleArray {
        if (state.isAir) return noBoxes
        if (state.block is AbstractBannerBlock) return bannerBox
        if (state.block is MovingPistonBlock) return movingBox
        if (state.block === Blocks.LAVA || state.block === Blocks.POWDER_SNOW || state.block === Blocks.COBWEB || state.block is SignBlock) return fullBox
        if (!state.hasBlockEntity() && !state.canOcclude() && state.getCollisionShape(level, pos).isEmpty) return noBoxes
        val shape = state.getShape(level, pos)
        if (shape.isEmpty || shape === Shapes.block()) return fullBox
        return shape.toAabbs().flatMap { listOf(it.minX, it.minY, it.minZ, it.maxX, it.maxY, it.maxZ) }.toDoubleArray()
    }
    //?} else {
    /*private fun blockBoxes(level: Level, x: Int, y: Int, z: Int): DoubleArray {
        val pos = BlockPos(x, y, z)
        if (level.isAir(pos)) return noBoxes
        val state = level.getBlockState(pos)
        val block = state.block
        if (block.isOpaque) return fullBox
        if (block is BannerBlock) return bannerBox
        if (block is MovingBlock) return movingBox
        if (block.material === Material.LAVA || block is SignBlock) return fullBox
        if (block.getCollisionShape(level, pos, state) == null && !block.material.isSolid) return noBoxes
        val cell = AABB(x.toDouble(), y.toDouble(), z.toDouble(), x + 1.0, y + 1.0, z + 1.0)
        val boxes = ArrayList<AABB>()
        block.addCollisions(level, pos, state, cell, boxes, null)
        if (boxes.size > 1) {
            return boxes.flatMap { listOf(it.minX - x, it.minY - y, it.minZ - z, it.maxX - x, min(it.maxY - y, 1.0), it.maxZ - z) }.toDoubleArray()
        }
        block.updateShape(level, pos)
        return doubleArrayOf(block.minX, block.minY, block.minZ, block.maxX, block.maxY, block.maxZ)
    }
    *///?}

    private fun depthScale(x: Double, y: Double, z: Double): Double = depthScaleAt(x * fwdX + y * fwdY + z * fwdZ)

    private fun depthScaleAt(depth: Double): Double {
        if (depth < NEAR_PLANE - EPSILON) return 1.0
        return 1.0 / ((clampInvTarget + (1.0 / depth - clampInvFar) * clampSquash) * depth)
    }

    internal fun fillBox(
        vc: VertexConsumer,
        minX: Double, minY: Double, minZ: Double, maxX: Double, maxY: Double, maxZ: Double,
        argb: Int, once: Boolean = false,
    ) {
        val all = !once || (minX <= 0.0 && minY <= 0.0 && minZ <= 0.0 && maxX >= 0.0 && maxY >= 0.0 && maxZ >= 0.0)
        if (all || minY > 0.0) sideQuad(vc, minX, minY, minZ, maxX, minY, minZ, maxX, minY, maxZ, minX, minY, maxZ, argb)
        if (all || maxY < 0.0) sideQuad(vc, minX, maxY, minZ, minX, maxY, maxZ, maxX, maxY, maxZ, maxX, maxY, minZ, argb)
        if (all || minZ > 0.0) sideQuad(vc, minX, minY, minZ, minX, maxY, minZ, maxX, maxY, minZ, maxX, minY, minZ, argb)
        if (all || maxZ < 0.0) sideQuad(vc, minX, minY, maxZ, maxX, minY, maxZ, maxX, maxY, maxZ, minX, maxY, maxZ, argb)
        if (all || minX > 0.0) sideQuad(vc, minX, minY, minZ, minX, minY, maxZ, minX, maxY, maxZ, minX, maxY, minZ, argb)
        if (all || maxX < 0.0) sideQuad(vc, maxX, minY, minZ, maxX, maxY, minZ, maxX, maxY, maxZ, maxX, minY, maxZ, argb)
    }

    // Unboxed corners keep this per-frame path free of allocations
    @Suppress("LongParameterList")
    private fun sideQuad(
        vc: VertexConsumer,
        x1: Double, y1: Double, z1: Double,
        x2: Double, y2: Double, z2: Double,
        x3: Double, y3: Double, z3: Double,
        x4: Double, y4: Double, z4: Double,
        argb: Int,
    ) {
        if (blockerCount == 0) {
            quad(vc, x1, y1, z1, x2, y2, z2, x3, y3, z3, x4, y4, z4, argb)
            return
        }
        setCorner(0, x1, y1, z1)
        setCorner(1, x2, y2, z2)
        setCorner(2, x3, y3, z3)
        setCorner(3, x4, y4, z4)
        splitQuad(BLOCKED_CELL, MAX_BLOCKED_CELLS, ::sideCellBlocked) { blocked ->
            clamping = !blocked
            quad(vc, cell[0], cell[1], cell[2], cell[3], cell[4], cell[5], cell[6], cell[7], cell[8], cell[9], cell[10], cell[11], argb)
        }
        clamping = true
    }

    private fun sideCellBlocked(): Boolean {
        clearBounds()
        var minScale = 1.0
        for (i in 0 until 12 step 3) {
            addBounds(cell[i], cell[i + 1], cell[i + 2])
            minScale = min(minScale, depthScale(cell[i], cell[i + 1], cell[i + 2]))
        }
        return pathBlocked(minScale)
    }

    private val corners = DoubleArray(12)
    private val cell = DoubleArray(12)

    private fun setCorner(corner: Int, x: Double, y: Double, z: Double) {
        corners[corner * 3] = x
        corners[corner * 3 + 1] = y
        corners[corner * 3 + 2] = z
    }

    private fun cornerGap(a: Int, b: Int): Double {
        val x = corners[a * 3] - corners[b * 3]
        val y = corners[a * 3 + 1] - corners[b * 3 + 1]
        val z = corners[a * 3 + 2] - corners[b * 3 + 2]
        return sqrt(x * x + y * y + z * z)
    }

    private inline fun splitQuad(size: Double, most: Int, blocked: () -> Boolean, draw: (Boolean) -> Unit) {
        corners.copyInto(cell)
        if (!blocked()) {
            draw(false)
            return
        }
        val columns = ceil(max(cornerGap(0, 1), cornerGap(3, 2)) / size).toInt().coerceIn(1, most)
        val rows = ceil(max(cornerGap(0, 3), cornerGap(1, 2)) / size).toInt().coerceIn(1, most)
        for (column in 0 until columns) for (row in 0 until rows) {
            val left = column.toDouble() / columns
            val right = (column + 1.0) / columns
            val top = row.toDouble() / rows
            val bottom = (row + 1.0) / rows
            setCell(0, left, top)
            setCell(1, right, top)
            setCell(2, right, bottom)
            setCell(3, left, bottom)
            draw(blocked())
        }
    }

    private fun setCell(point: Int, u: Double, v: Double) {
        for (axis in 0..2) {
            val top = corners[axis] + (corners[3 + axis] - corners[axis]) * u
            val bottom = corners[9 + axis] + (corners[6 + axis] - corners[9 + axis]) * u
            cell[point * 3 + axis] = top + (bottom - top) * v
        }
    }

    private val poly = FogPoly()
    private val pieces = ArrayList<FogPoly>()
    private val nextPieces = ArrayList<FogPoly>()
    private val spare = ArrayList<FogPoly>()

    // Unboxed corners keep this per-frame path free of allocations
    @Suppress("LongParameterList")
    private fun quad(
        vc: VertexConsumer,
        x1: Double, y1: Double, z1: Double,
        x2: Double, y2: Double, z2: Double,
        x3: Double, y3: Double, z3: Double,
        x4: Double, y4: Double, z4: Double,
        argb: Int,
    ) {
        val flat = when (fogMode) {
            HitboxFog.CLEAR -> true
            HitboxFog.UNCUT -> uniformFog(argb)
            else -> false
        }
        if (flat) {
            val color = if (fogMode == HitboxFog.CLEAR) argb else uniformColor
            emit(vc, x1, y1, z1, color)
            emit(vc, x2, y2, z2, color)
            emit(vc, x3, y3, z3, color)
            emit(vc, x4, y4, z4, color)
            //? if = 1.8.9
            //vc.vertices(quadData)
            return
        }
        poly.n = 0
        if (fogMode == HitboxFog.UNCUT) {
            poly.add(x1, y1, z1, HitboxFog.distanceA(x1, y1, z1), HitboxFog.distanceB(x1, y1, z1), 0.0)
            poly.add(x2, y2, z2, HitboxFog.distanceA(x2, y2, z2), HitboxFog.distanceB(x2, y2, z2), 0.0)
            poly.add(x3, y3, z3, HitboxFog.distanceA(x3, y3, z3), HitboxFog.distanceB(x3, y3, z3), 0.0)
            poly.add(x4, y4, z4, HitboxFog.distanceA(x4, y4, z4), HitboxFog.distanceB(x4, y4, z4), 0.0)
            fan(vc, poly, argb)
            return
        }
        poly.add(x1, y1, z1, HitboxFog.distanceA(x1, y1, z1), HitboxFog.distanceB(x1, y1, z1))
        poly.add(x2, y2, z2, HitboxFog.distanceA(x2, y2, z2), HitboxFog.distanceB(x2, y2, z2))
        poly.add(x3, y3, z3, HitboxFog.distanceA(x3, y3, z3), HitboxFog.distanceB(x3, y3, z3))
        poly.add(x4, y4, z4, HitboxFog.distanceA(x4, y4, z4), HitboxFog.distanceB(x4, y4, z4))
        if (!crossesFogCut(poly)) {
            fan(vc, poly, argb)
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
            fan(vc, piece, argb)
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
            uniformColor = HitboxFog.apply(fogLoA, fogLoB, argb, blendMode)
            uniformHit = withinOneStep(uniformColor, HitboxFog.apply(fogHiA, fogHiB, argb, blendMode))
        }
        return uniformHit
    }

    // fog is monotonic in distance, so every vertex lies between the near and far colors and stays within one step of either
    private fun withinOneStep(a: Int, b: Int): Boolean =
        abs((a ushr 16 and 0xFF) - (b ushr 16 and 0xFF)) <= 1 &&
            abs((a ushr 8 and 0xFF) - (b ushr 8 and 0xFF)) <= 1 &&
            abs((a and 0xFF) - (b and 0xFF)) <= 1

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

    //? if = 1.8.9 {
    /*private val quadData = IntArray(16)

    // Every flush sends exactly four vertices, so the slot wraps back to 0 right before it
    private var quadSlot = 0
    *///?}

    private fun fan(vc: VertexConsumer, poly: FogPoly, argb: Int) {
        var i = 1
        while (i + 1 < poly.n) {
            vertex(vc, poly, 0, argb)
            vertex(vc, poly, i, argb)
            vertex(vc, poly, i + 1, argb)
            vertex(vc, poly, min(i + 2, poly.n - 1), argb)
            //? if = 1.8.9
            //vc.vertices(quadData)
            i += 2
        }
    }

    private fun vertex(vc: VertexConsumer, poly: FogPoly, i: Int, argb: Int) {
        // Fog uses the true position to make sure drawing over the entity doesn't bypass fog
        val color = HitboxFog.apply(poly.a[i], poly.b[i], argb, blendMode)
        emit(vc, poly.x[i], poly.y[i], poly.z[i], color)
    }

    private fun emit(vc: VertexConsumer, x: Double, y: Double, z: Double, argb: Int) {
        val color = HitboxBlend.fade(argb, blendMode)
        val baseScale = if (clamping) depthScale(x, y, z) else 1.0
        val scale = if (lineLayering) min(baseScale, VIEW_OFFSET_SCALE) else baseScale
        //? if > 1.8.9 {
        vc.addVertex((x * scale + eyeOffsetX).toFloat(), (y * scale + eyeOffsetY).toFloat(), (z * scale + eyeOffsetZ).toFloat()).setColor(color)
        //?} else {
        /*val o = quadSlot * 4
        quadSlot = (quadSlot + 1) and 3
        quadData[o] = (x * scale).toFloat().toRawBits()
        quadData[o + 1] = (y * scale).toFloat().toRawBits()
        quadData[o + 2] = (z * scale).toFloat().toRawBits()
        // Convert ARGB to ABGR like BufferBuilder.color
        quadData[o + 3] = (color and 0xFF00FF00.toInt()) or (color ushr 16 and 0xFF) or (color and 0xFF shl 16)
        *///?}
    }

    //? if >=26.2 {
    private val identityPose = PoseStack()

    private val opaqueGeometry = SubmitNodeCollector.CustomGeometryRenderer { _, buffer -> drawLevel(buffer, OPAQUE_PASS) }

    private val translucentGeometry = SubmitNodeCollector.CustomGeometryRenderer { _, buffer -> drawLevel(buffer, TRANSLUCENT_PASS) }

    private val blendGeometry = HitboxRenderTypes.BLEND_MODES.map { mode -> SubmitNodeCollector.CustomGeometryRenderer { _, buffer -> drawLevel(buffer, blendPass(mode)) } }

    fun submitHitboxes(camera: CameraRenderState, collector: SubmitNodeCollector) {
        //? if >=26.3
        blendWaiting = false
        refreshBlockCache()
        if (!beginFrame(camera.cullFrustum)) return
        collectLevel()
        if (drawnCount == 0) return
        // Without blending the opaque type lands in the solid phase, which always runs first
        collector.submitCustomGeometry(identityPose, HitboxRenderTypes.opaque, opaqueGeometry)
        collector.submitCustomGeometry(identityPose, HitboxRenderTypes.translucent, translucentGeometry)
        //? if >=26.3 {
        blendWaiting = Minecraft.getInstance().gameRenderer.useImprovedTransparency()
        if (blendWaiting) return
        //?}
        for ((i, mode) in HitboxRenderTypes.BLEND_MODES.withIndex()) {
            if (drawsBlend(mode)) collector.submitCustomGeometry(identityPose, HitboxRenderTypes.blended(mode), blendGeometry[i])
        }
    }

    //? if >=26.3 {
    private class WaitingBlend(val behind: PreparedRenderType, val inFront: PreparedRenderType, val draw: StagedVertexBuffer.Draw)

    private var blendWaiting = false
    private var waitingBlends = emptyList<WaitingBlend>()
    private val blendBuffer by lazy { StagedVertexBuffer({ "PolyHitbox blended" }, RenderType.SMALL_BUFFER_SIZE) }

    fun prepareWaitingBlends() {
        if (!blendWaiting) return
        blendWaiting = false
        waitingBlends = HitboxRenderTypes.BLEND_MODES.filter(::drawsBlend).map { mode ->
            val type = HitboxRenderTypes.blended(mode)
            val draw = blendBuffer.appendDraw(type.format(), type.primitiveTopology())
            drawLevel(blendBuffer.getVertexBuilder(draw), blendPass(mode))
            WaitingBlend(HitboxRenderTypes.blendedBehind(mode).prepare(), type.prepare(), draw)
        }
        if (waitingBlends.isNotEmpty()) blendBuffer.upload()
    }

    fun drawBlendsBehind(pass: RenderPass) {
        for (blend in waitingBlends) blend.behind.drawFromBuffer(blendBuffer.getExecuteInfo(blend.draw) ?: continue, pass)
    }

    fun drawBlendsInFront() {
        if (waitingBlends.isEmpty()) return
        val blends = waitingBlends
        waitingBlends = emptyList()
        try {
            val target = Minecraft.getInstance().gameRenderer.mainRenderTarget()
            val color = target.colorTextureView ?: return
            val depth = target.depthTextureView ?: return
            //~ if <26.4 'RenderPassLayouts.COLOR_DEPTH, color' -> 'color'
            RenderSystem.getDevice().createCommandEncoder().createRenderPass({ "PolyHitbox blended" }, RenderPassLayouts.COLOR_DEPTH, color, Optional.empty(), depth, OptionalDouble.empty()).use { pass ->
                for (blend in blends) blend.inFront.drawFromBuffer(blendBuffer.getExecuteInfo(blend.draw) ?: continue, pass)
            }
        } finally {
            blendBuffer.endFrame()
        }
    }
    //?}
    //?} elif >=1.21.10 {

    /*fun renderHitboxes(cull: Frustum?) {
        refreshBlockCache()
        if (!drawTargetUsable()) return
        if (!beginFrame(cull)) return
        collectLevel()
        if (drawnCount == 0) return
        val buffer = Minecraft.getInstance().renderBuffers().bufferSource()
        val opaque = HitboxRenderTypes.opaque
        drawLevel(buffer.getBuffer(opaque), OPAQUE_PASS)
        buffer.endBatch(opaque)
        val translucent = HitboxRenderTypes.translucent
        drawLevel(buffer.getBuffer(translucent), TRANSLUCENT_PASS)
        buffer.endBatch(translucent)
        for (mode in HitboxRenderTypes.BLEND_MODES) {
            if (!drawsBlend(mode)) continue
            val blended = HitboxRenderTypes.blended(mode)
            drawLevel(buffer.getBuffer(blended), blendPass(mode))
            buffer.endBatch(blended)
        }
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
    private var collecting = false

    // Iris also calls renderEntity for its shadow pass
    fun beginEntities() {
        clearDrawn()
        collecting = beginFrame(null)
    }

    fun collectEntity(entity: Entity) {
        if (!collecting) return
        val player = viewer ?: return
        val config = configFor(entity) ?: return
        if (entity.isInvisibleTo(player)) return
        addDrawn(entity, config)
    }

    fun renderHitboxes(buffer: MultiBufferSource.BufferSource) {
        collecting = false
        forgetEntities()
        if (drawnCount == 0) return
        val opaque = HitboxRenderTypes.opaque
        drawLevel(buffer.getBuffer(opaque), OPAQUE_PASS)
        buffer.endBatch(opaque)
        val translucent = HitboxRenderTypes.translucent
        drawLevel(buffer.getBuffer(translucent), TRANSLUCENT_PASS)
        buffer.endBatch(translucent)
        for (mode in HitboxRenderTypes.BLEND_MODES) {
            if (!drawsBlend(mode)) continue
            val blended = HitboxRenderTypes.blended(mode)
            drawLevel(buffer.getBuffer(blended), blendPass(mode))
            buffer.endBatch(blended)
        }
        clearDrawn()
    }
    *///?} else {
    /*fun renderHitboxes(cull: Frustum?) {
        if (CeraShaders.shadowPass()) return
        refreshBlockCache()
        if (!beginFrame(cull)) return
        collectLevel()
        if (drawnCount == 0) return
        val tesselator = Tesselator.getInstance()
        val buffer = tesselator.buffer
        GlStateManager.pushMatrix()
        GlStateManager.translated(eyeOffsetX, eyeOffsetY, eyeOffsetZ)
        GlStateManager.enableDepthTest()
        GlStateManager.depthFunc(GL11.GL_LEQUAL)
        GlStateManager.depthMask(true)
        GlStateManager.disableTexture()
        CeraShaders.beginOutline()
        GlStateManager.disableLighting()
        GlStateManager.disableCull()
        GlStateManager.disableAlphaTest()
        GlStateManager.enableBlend()
        GlStateManager.blendFuncSeparate(770, 771, 1, 0)
        buffer.begin(GL11.GL_QUADS, DefaultVertexFormat.POSITION_COLOR)
        drawLevel(buffer, OPAQUE_PASS)
        tesselator.end()
        GlStateManager.depthMask(false)
        CeraShaders.endOutline()
        CeraShaders.prepareFill()
        buffer.begin(GL11.GL_QUADS, DefaultVertexFormat.POSITION_COLOR)
        drawLevel(buffer, TRANSLUCENT_PASS)
        tesselator.end()
        for (mode in HitboxRenderTypes.BLEND_MODES) {
            if (!drawsBlend(mode)) continue
            HitboxBlend.apply(mode)
            GL11.glPushAttrib(GL11.GL_FOG_BIT)
            HitboxBlend.fog(mode)
            buffer.begin(GL11.GL_QUADS, DefaultVertexFormat.POSITION_COLOR)
            drawLevel(buffer, blendPass(mode))
            tesselator.end()
            GL11.glPopAttrib()
        }
        HitboxBlend.apply(HitboxConfig.BLEND_NORMAL)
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
    blocks: DoubleArray, at: Int, boxMin: DoubleArray, boxMax: DoubleArray, minScale: Double,
): Boolean {
    var lo = 1.0
    var hi = 1.0 / minScale
    for (i in 0..2) {
        val a = blocks[at + i]
        val b = blocks[at + 3 + i]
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
    private var values = arrayOfNulls<DoubleArray>(INITIAL_CAPACITY)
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

    fun get(key: Long): DoubleArray? {
        val i = find(key)
        return if (stamps[i] == stamp) values[i] else null
    }

    fun put(key: Long, boxes: DoubleArray) {
        if (size >= MAX_SIZE) clear()
        if ((size + 1) * 2 > keys.size) grow()
        val i = find(key)
        if (stamps[i] != stamp) {
            stamps[i] = stamp
            keys[i] = key
            size++
        }
        values[i] = boxes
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
        val newValues = arrayOfNulls<DoubleArray>(oldValues.size * 2)
        keys = newKeys
        stamps = newStamps
        values = newValues
        shift--
        for (j in oldKeys.indices) {
            if (oldStamps[j] != stamp) continue
            val i = find(oldKeys[j])
            keys[i] = oldKeys[j]
            stamps[i] = stamp
            values[i] = oldValues[j]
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
