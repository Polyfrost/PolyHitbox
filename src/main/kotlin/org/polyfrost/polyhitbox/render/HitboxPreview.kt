package org.polyfrost.polyhitbox.render

import net.minecraft.client.Minecraft
//? if >=26.4 {
import com.mojang.renderpearl.api.pipeline.ColorTargetState
import net.minecraft.client.gui.GuiGraphicsExtractor
import net.minecraft.client.gui.GuiPipeline
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState
import net.minecraft.client.renderer.pipeline.variant.GuiRenderPipelineVariant
import org.joml.Quaternionf
import org.joml.Vector3f
//?} elif >=26.3 {
/*import com.mojang.renderpearl.api.pipeline.RenderPipeline
import net.minecraft.client.gui.GuiGraphicsExtractor
import net.minecraft.client.gui.screens.inventory.InventoryScreen
import net.minecraft.client.renderer.RenderPipelines
import net.minecraft.resources.Identifier
*///?} elif >=26.1 {
/*import com.mojang.blaze3d.pipeline.RenderPipeline
import net.minecraft.client.gui.GuiGraphicsExtractor
import net.minecraft.client.gui.screens.inventory.InventoryScreen
import net.minecraft.client.renderer.RenderPipelines
import net.minecraft.resources.Identifier
*///?} elif >=1.21.11 {
/*import com.mojang.blaze3d.pipeline.RenderPipeline
import net.minecraft.client.gui.GuiGraphics as GuiGraphicsExtractor
import net.minecraft.client.gui.screens.inventory.InventoryScreen
import net.minecraft.client.renderer.RenderPipelines
import net.minecraft.resources.Identifier
*///?} elif >1.8.9 {
/*import net.minecraft.client.gui.GuiGraphics as GuiGraphicsExtractor
import net.minecraft.client.gui.screens.inventory.InventoryScreen
import net.minecraft.client.renderer.RenderType
*///?} else {
/*import net.minecraft.client.gui.screen.game.inventory.SurvivalInventoryScreen
import com.mojang.blaze3d.platform.GlStateManager
import net.minecraft.client.render.vertex.DefaultVertexFormat
import net.minecraft.client.render.vertex.Tesselator
import org.lwjgl.opengl.GL11
*///?}
//? if >=1.21.6 {
import org.joml.Matrix3x2f
//?} elif >1.8.9 {
/*import org.joml.Matrix4f
*///?}
import org.polyfrost.compose.render.PolyColor
import org.polyfrost.oneconfig.api.ui.v1.ExperimentalOneConfigUiApi
import org.polyfrost.oneconfig.api.ui.v1.platform.ConfigPreview
import org.polyfrost.polyhitbox.config.HitboxCategory
import org.polyfrost.polyhitbox.config.HitboxConfig
import org.polyfrost.polyhitbox.config.ModConfig
import kotlin.math.atan
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.roundToInt
import kotlin.math.sin

// OneConfig only draws a preview next to the settings through ConfigPreview, which is still experimental
@OptIn(ExperimentalOneConfigUiApi::class)
internal object HitboxPreview : ConfigPreview {
    private const val HALF_WIDTH = 0.3
    private const val PLAYER_HEIGHT = 1.8
    private const val EYE_HEIGHT = 1.62

    private var turn = 0f
    private var tilt = 0f
    private var turnSin = 0.0
    private var turnCos = 1.0
    private var tiltSin = 0.0
    private var tiltCos = 1.0

    internal const val SIDE = 1
    internal const val TOP = 2
    internal const val FRONT = 4
    private val AXES = intArrayOf(SIDE, TOP, FRONT)
    private var closest = 0

    private const val NEVER = 3
    private const val VIEW_RAY_LENGTH = 2.0

    //? if >1.8.9 {
    private var graphics: GuiGraphicsExtractor? = null

    override fun render(ctx: GuiGraphicsExtractor, width: Int, height: Int, mouseX: Int, mouseY: Int, tickDelta: Float) {
        graphics = ctx
        val hitbox = layout(width, height, mouseX, mouseY)
        drawGradient(width, height, hitbox)
        if (hitbox) drawHitbox(false)
        drawPlayer(width, height, mouseX, mouseY)
        if (hitbox) drawHitbox(true)
    }
    //?} else {
    /*override fun render(width: Int, height: Int, mouseX: Int, mouseY: Int, tickDelta: Float) {
        GlStateManager.disableTexture()
        GlStateManager.enableBlend()
        val hitbox = layout(width, height, mouseX, mouseY)
        drawGradient(width, height, hitbox)
        if (hitbox) drawHitbox(false)
        HitboxBlend.apply(HitboxConfig.BLEND_NORMAL)
        GlStateManager.enableTexture()
        GlStateManager.enableDepthTest()
        drawPlayer(width, height, mouseX, mouseY)
        GlStateManager.disableDepthTest()
        GlStateManager.disableTexture()
        GlStateManager.enableBlend()
        if (hitbox) drawHitbox(true)
        HitboxBlend.apply(HitboxConfig.BLEND_NORMAL)
        GlStateManager.enableTexture()
        GlStateManager.enableDepthTest()
    }
    *///?}

    private fun drawGradient(width: Int, height: Int, hitbox: Boolean) {
        val alpha = gradient.alpha(hitbox && blend != HitboxConfig.BLEND_NORMAL, System.nanoTime())
        if (alpha == 0) return
        for (x in 0 until width) {
            val gray = x * 255 / max(width - 1, 1)
            quad(x.toDouble(), 0.0, 1.0, 0.0, 0.0, height.toDouble(), alpha shl 24 or gray * 0x010101, HitboxConfig.BLEND_NORMAL)
        }
    }

    private val gradient = GradientFade()

    private fun pixelsPerBlock(height: Int): Int = (height * 0.36f).toInt()

    // 26.4 turns the player by turn and tilt instead of the mouse position
    @Suppress("UnusedParameter")
    private fun drawPlayer(width: Int, height: Int, mouseX: Int, mouseY: Int) {
        val player = Minecraft.getInstance().player ?: return
        //? if >1.8.9
        val graphics = graphics ?: return
        val scale = pixelsPerBlock(height)
        //? if >=26.4 {
        val state = Minecraft.getInstance().entityRenderDispatcher.getRenderer(player).createRenderState(player, 1f)
        state.shadowPieces.clear()
        state.outlineColor = 0
        if (state is LivingEntityRenderState) {
            state.bodyRot = 180f + turn
            state.yRot = turn
            state.xRot = tilt
            state.boundingBoxWidth /= state.scale
            state.boundingBoxHeight /= state.scale
            state.scale = 1f
        }
        val camera = Quaternionf().rotateX(Math.toRadians(-tilt.toDouble()).toFloat())
        val rotation = Quaternionf().rotateZ(Math.PI.toFloat()).mul(camera)
        graphics.entity(state, scale.toFloat(), Vector3f(0f, state.boundingBoxHeight / 2, 0f), rotation, camera, 0, 0, width, height)
        //?} elif >=26.1 {
        /*InventoryScreen.extractEntityInInventoryFollowsMouse(graphics, 0, 0, width, height, scale, 0f, mouseX.toFloat(), mouseY.toFloat(), player)
        *///?} elif >1.8.9 {
        /*InventoryScreen.renderEntityInInventoryFollowsMouse(graphics, 0, 0, width, height, scale, 0f, mouseX.toFloat(), mouseY.toFloat(), player)
        //? if <1.21.6
        //graphics.pose().translate(0f, 0f, 50f + 2f * scale)
        *///?} else {
        /*GlStateManager.color4f(1f, 1f, 1f, 1f)
        SurvivalInventoryScreen.renderEntity(width / 2, groundY.roundToInt(), scale, width / 2f - mouseX, height / 2f - mouseY, player)
        *///?}
    }

    private var config = HitboxConfig()
    private var blend = HitboxConfig.BLEND_NORMAL
    private var scale = 0.0
    private var centerX = 0.0
    private var groundY = 0.0
    private var hover = false
    private var iframe = false
    private val cornerX = DoubleArray(8)
    private val cornerY = DoubleArray(8)
    private val shape = FlatShape()

    private fun screenX(side: Double, front: Double) = (side * turnCos - front * turnSin) * scale
    private fun screenY(side: Double, up: Double, front: Double) = ((side * turnSin + front * turnCos) * tiltSin - up * tiltCos) * scale

    internal fun closestCorner(turn: Float, tilt: Float): Int =
        FRONT or (if (turn > 0f) SIDE else 0) or (if (tilt > 0f) TOP else 0)

    private fun layout(width: Int, height: Int, mouseX: Int, mouseY: Int): Boolean {
        turn = atan((width / 2f - mouseX) / 40f) * 20f
        tilt = atan((mouseY - height / 2f) / 40f) * 20f
        turnSin = sin(Math.toRadians(turn.toDouble()))
        turnCos = cos(Math.toRadians(turn.toDouble()))
        tiltSin = sin(Math.toRadians(tilt.toDouble()))
        tiltCos = cos(Math.toRadians(tilt.toDouble()))
        closest = closestCorner(turn, tilt)
        config = HitboxCategory.effective(HitboxCategory.PLAYER.config)
        blend = config.blendMode
        scale = pixelsPerBlock(height).toDouble()
        centerX = width / 2.0
        groundY = height / 2.0 + PLAYER_HEIGHT / 2 * scale
        if (!ModConfig.enabled || config.showCondition == NEVER) return false
        shape.clear()
        for (i in 0 until 8) {
            val side = if (i and SIDE == 0) -HALF_WIDTH else HALF_WIDTH
            val up = if (i and TOP == 0) 0.0 else PLAYER_HEIGHT
            val front = if (i and FRONT == 0) -HALF_WIDTH else HALF_WIDTH
            cornerX[i] = centerX + screenX(side, front)
            cornerY[i] = groundY + screenY(side, up, front)
            shape.add(cornerX[i], cornerY[i])
        }
        if (!shape.build(HitboxConfig.FLAT_EXACT, 0.5)) return false
        hover = config.hoverColor && shape.chord(mouseY + 0.5) && mouseX + 0.5 in shape.chordStart..shape.chordEnd
        iframe = config.iframeColor && System.currentTimeMillis() % 2000 < 500
        return !config.flat || shape.build(config.flatShape, 0.5)
    }

    private fun pick(iframeColor: PolyColor, hoverColor: PolyColor, color: PolyColor) =
        (if (iframe) iframeColor else if (hover) hoverColor else color).argb

    private fun drawHitbox(inFront: Boolean) {
        val sideColor = pick(config.sideIframeColor, config.sideHoverColor, config.sideColor)
        val outlineColor = pick(config.outlineIframeColor, config.outlineHoverColor, config.outlineColor)
        val eyeColor = pick(config.eyeHeightIframeColor, config.eyeHeightHoverColor, config.eyeHeightColor)
        val outline = thickness(config.outlineThickness)
        val eyeHeight = thickness(config.eyeHeightThickness)
        if (config.flat) {
            if (inFront == config.drawOverEntity) drawFlat(sideColor, outlineColor, eyeColor, outline, eyeHeight)
        } else {
            for (hidden in booleanArrayOf(true, false)) {
                if (inFront != (config.drawOverEntity || !hidden)) continue
                val furthest = closest xor (SIDE or TOP or FRONT)
                val corner = if (hidden) furthest else closest
                if (config.showSide && !(hidden && blend == HitboxConfig.BLEND_INVERT)) faces(corner, sideColor)
                if (config.showOutline) {
                    for (i in 0 until 7) for (axis in AXES) {
                        val j = i or axis
                        if (i == j || (i == furthest || j == furthest) != hidden) continue
                        line(config.lineMode, cornerX[i], cornerY[i], cornerX[j], cornerY[j], outline, outline / 2.0, outline / 2.0, outlineColor)
                    }
                }
                if (config.showEyeHeight) {
                    val from = corner and TOP.inv()
                    val up = screenY(0.0, EYE_HEIGHT, 0.0)
                    for (to in intArrayOf(from xor SIDE, from xor FRONT)) {
                        line(config.innerLineMode, cornerX[from], cornerY[from] + up, cornerX[to], cornerY[to] + up, eyeHeight, 0.0, 0.0, eyeColor)
                    }
                }
            }
        }
        if (config.showViewRay && inFront) {
            val side = -turnSin * tiltCos
            val front = turnCos * tiltCos
            val start = if (config.drawOverEntity) 0.0 else 0.25
            val eyeY = groundY + screenY(0.0, EYE_HEIGHT, 0.0)
            val x = screenX(side, front)
            val y = screenY(side, -tiltSin, front)
            val color = pick(config.viewRayIframeColor, config.viewRayHoverColor, config.viewRayColor)
            line(
                config.innerLineMode, centerX + x * start, eyeY + y * start, centerX + x * VIEW_RAY_LENGTH, eyeY + y * VIEW_RAY_LENGTH,
                thickness(config.viewRayThickness), 0.0, 0.0, color,
            )
        }
    }

    private fun drawFlat(sideColor: Int, outlineColor: Int, eyeColor: Int, outline: Int, eyeHeight: Int) {
        val x = shape.x
        val y = shape.y
        if (config.showSide) {
            if (config.flatShape == HitboxConfig.FLAT_EXACT) faces(closest, sideColor)
            else quad(x[0], y[0], x[1] - x[0], y[1] - y[0], x[3] - x[0], y[3] - y[0], sideColor, blend)
        }
        if (config.showOutline) {
            for (i in 0 until shape.n) {
                val j = (i + 1) % shape.n
                line(config.lineMode, x[i], y[i], x[j], y[j], outline, outline / 2.0, -outline / 2.0, outlineColor)
            }
        }
        val eyeY = groundY + screenY(0.0, EYE_HEIGHT, 0.0)
        if (config.showEyeHeight && shape.chord(eyeY)) {
            line(config.innerLineMode, shape.chordStart, eyeY, shape.chordEnd, eyeY, eyeHeight, 0.0, 0.0, eyeColor)
        }
    }

    private fun faces(corner: Int, argb: Int) {
        for (skipped in AXES) {
            val a = corner xor if (skipped == SIDE) TOP else SIDE
            val b = corner xor if (skipped == FRONT) TOP else FRONT
            val x = cornerX[corner]
            val y = cornerY[corner]
            quad(x, y, cornerX[a] - x, cornerY[a] - y, cornerX[b] - x, cornerY[b] - y, argb, blend)
        }
    }

    private fun thickness(value: Float): Int = max(1, value.roundToInt())

    private fun line(mode: Int, ax: Double, ay: Double, bx: Double, by: Double, thickness: Int, before: Double, after: Double, argb: Int) {
        val length = hypot(bx - ax, by - ay)
        if (length < 0.5) return
        val ux = (bx - ax) / length
        val uy = (by - ay) / length
        val half = thickness / 2.0
        val dash = max(max(config.dashFactor * 0.005, 0.03) * scale, 1.0)
        linePieces(mode, length + before + after, dash) { start, end ->
            val from = start - before
            quad(ax + ux * from + uy * half, ay + uy * from - ux * half, ux * (end - start), uy * (end - start), -uy * thickness, ux * thickness, argb, blend)
        }
    }

    private fun quad(x: Double, y: Double, ux: Double, uy: Double, vx: Double, vy: Double, argb: Int, blend: Int) {
        if (ux * vy - uy * vx < 0.0) return quad(x, y, vx, vy, ux, uy, argb, blend)
        //? if >=1.21.6 {
        val graphics = graphics ?: return
        val pose = graphics.pose()
        pose.pushMatrix()
        pose.mul(Matrix3x2f(ux.toFloat(), uy.toFloat(), vx.toFloat(), vy.toFloat(), x.toFloat(), y.toFloat()))
        fill(graphics, argb, blend)
        pose.popMatrix()
        //?} elif >1.8.9 {
        /*val graphics = graphics ?: return
        val pose = graphics.pose()
        pose.pushPose()
        pose.mulPose(Matrix4f(
            ux.toFloat(), uy.toFloat(), 0f, 0f,
            vx.toFloat(), vy.toFloat(), 0f, 0f,
            0f, 0f, 1f, 0f,
            x.toFloat(), y.toFloat(), 0f, 1f,
        ))
        fill(graphics, argb, blend)
        pose.popPose()
        *///?} else {
        /*HitboxBlend.apply(blend)
        val color = HitboxBlend.fade(argb, blend)
        val tesselator = Tesselator.getInstance()
        val buffer = tesselator.buffer
        buffer.begin(GL11.GL_QUADS, DefaultVertexFormat.POSITION_COLOR)
        buffer.addVertex((x + vx).toFloat(), (y + vy).toFloat(), 0f).setColor(color)
        buffer.addVertex((x + ux + vx).toFloat(), (y + uy + vy).toFloat(), 0f).setColor(color)
        buffer.addVertex((x + ux).toFloat(), (y + uy).toFloat(), 0f).setColor(color)
        buffer.addVertex(x.toFloat(), y.toFloat(), 0f).setColor(color)
        tesselator.end()
        *///?}
    }

    //? if >=26.4 {
    private val pipelines by lazy {
        HitboxRenderTypes.BLEND_MODES.map { GuiPipeline.of(GuiRenderPipelineVariant("polyhitbox_preview_$it", false, ColorTargetState(HitboxBlend.function(it)))) }
    }

    private fun fill(graphics: GuiGraphicsExtractor, argb: Int, blend: Int) =
        graphics.fill(if (blend == HitboxConfig.BLEND_NORMAL) GuiPipeline.DEFAULT else pipelines[blend - 1], 0, 0, 1, 1, HitboxBlend.fade(argb, blend))
    //?} elif >=1.21.11 {
    /*private val pipelines by lazy {
        HitboxRenderTypes.BLEND_MODES.map {
            val builder = RenderPipeline.builder(RenderPipelines.GUI_SNIPPET).withLocation(Identifier.fromNamespaceAndPath("polyhitbox", "pipeline/preview_$it" + HitboxBlend.opSuffix(it)))
            HitboxBlend.withBlend(builder, it).build()
        }
    }

    private fun fill(graphics: GuiGraphicsExtractor, argb: Int, blend: Int) =
        graphics.fill(if (blend == HitboxConfig.BLEND_NORMAL) RenderPipelines.GUI else pipelines[blend - 1], 0, 0, 1, 1, HitboxBlend.fade(argb, blend))
    *///?} elif >1.8.9 {
    /*private val types by lazy { HitboxRenderTypes.BLEND_MODES.map { HitboxBlend.renderType("preview_$it", RenderType.gui(), it) } }

    private fun fill(graphics: GuiGraphicsExtractor, argb: Int, blend: Int) =
        graphics.fill(if (blend == HitboxConfig.BLEND_NORMAL) RenderType.gui() else types[blend - 1], 0, 0, 1, 1, HitboxBlend.fade(argb, blend))
    *///?}
}
