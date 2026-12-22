package org.polyfrost.polyhitbox.render

import org.polyfrost.polyhitbox.config.HitboxConfig
//? if >=26.4 {
import com.mojang.renderpearl.api.pipeline.BlendFactor as SrcFactor
import com.mojang.renderpearl.api.pipeline.BlendFactor as DstFactor
import com.mojang.renderpearl.api.pipeline.BlendFunction
import com.mojang.renderpearl.api.pipeline.BlendOp
//?} elif >=26.3 {
/*import com.mojang.renderpearl.api.pipeline.BlendFactor as SrcFactor
import com.mojang.renderpearl.api.pipeline.BlendFactor as DstFactor
import com.mojang.renderpearl.api.pipeline.BlendFunction
import com.mojang.renderpearl.api.pipeline.BlendOp
import com.mojang.renderpearl.api.pipeline.ColorTargetState
import com.mojang.renderpearl.api.pipeline.RenderPipeline
*///?} elif >=26.2 {
/*import com.mojang.blaze3d.platform.BlendFactor as SrcFactor
import com.mojang.blaze3d.platform.BlendFactor as DstFactor
import com.mojang.blaze3d.platform.BlendOp
import com.mojang.blaze3d.pipeline.BlendFunction
import com.mojang.blaze3d.pipeline.ColorTargetState
import com.mojang.blaze3d.pipeline.RenderPipeline
*///?} elif >=26.1 {
/*import com.mojang.blaze3d.platform.SourceFactor as SrcFactor
import com.mojang.blaze3d.platform.DestFactor as DstFactor
import com.mojang.blaze3d.pipeline.BlendFunction
import com.mojang.blaze3d.pipeline.ColorTargetState
import com.mojang.blaze3d.pipeline.RenderPipeline
*///?} elif >=1.21.11 {
/*import com.mojang.blaze3d.platform.SourceFactor as SrcFactor
import com.mojang.blaze3d.platform.DestFactor as DstFactor
import com.mojang.blaze3d.pipeline.BlendFunction
import com.mojang.blaze3d.pipeline.RenderPipeline
*///?} elif >1.8.9 {
/*import com.mojang.blaze3d.systems.RenderSystem
import net.fabricmc.loader.api.FabricLoader
import net.minecraft.client.renderer.RenderType
import org.lwjgl.opengl.GL11
import org.lwjgl.opengl.GL14
import org.lwjgl.opengl.GL20
*///?} else {
/*import com.mojang.blaze3d.platform.GlStateManager
import org.lwjgl.BufferUtils
import org.lwjgl.opengl.GL11
import org.lwjgl.opengl.GL14
import org.lwjgl.opengl.GL20
*///?}
import kotlin.math.max

internal object HitboxBlend {
    // an Int instead of null, since fade runs per vertex and Int? would box
    private const val NO_NEUTRAL = -1

    fun fade(argb: Int, mode: Int): Int {
        val neutral = neutral(mode)
        if (neutral == NO_NEUTRAL) return argb
        val opacity = argb ushr 24
        if (opacity == 255) return argb
        val red = fade(argb ushr 16 and 0xFF, neutral, opacity)
        val green = fade(argb ushr 8 and 0xFF, neutral, opacity)
        val blue = fade(argb and 0xFF, neutral, opacity)
        return (opacity shl 24) or (red shl 16) or (green shl 8) or blue
    }

    private fun neutral(mode: Int): Int = when (mode) {
        HitboxConfig.BLEND_MULTIPLY, HitboxConfig.BLEND_DARKEN -> 255
        HitboxConfig.BLEND_SCREEN, HitboxConfig.BLEND_INVERT, HitboxConfig.BLEND_LIGHTEN -> 0
        else -> NO_NEUTRAL
    }

    // Fog has to fade a blended hitbox to the color that leaves the world behind it unchanged
    fun fogNeutral(mode: Int): Float = max(neutral(mode), 0) / 255f

    private fun fade(channel: Int, neutral: Int, opacity: Int): Int = (channel * opacity + neutral * (255 - opacity) + 127) / 255

    //? if >=1.21.11 {
    fun function(mode: Int): BlendFunction = when (mode) {
        HitboxConfig.BLEND_ADDITIVE -> BlendFunction(SrcFactor.SRC_ALPHA, DstFactor.ONE, SrcFactor.ONE, DstFactor.ONE_MINUS_SRC_ALPHA)

        HitboxConfig.BLEND_MULTIPLY -> BlendFunction(SrcFactor.ZERO, DstFactor.SRC_COLOR, SrcFactor.ZERO, DstFactor.ONE)

        HitboxConfig.BLEND_SCREEN -> BlendFunction(SrcFactor.ONE, DstFactor.ONE_MINUS_SRC_COLOR, SrcFactor.ONE, DstFactor.ONE_MINUS_SRC_ALPHA)

        HitboxConfig.BLEND_INVERT -> BlendFunction(SrcFactor.ONE_MINUS_DST_COLOR, DstFactor.ONE_MINUS_SRC_COLOR, SrcFactor.ZERO, DstFactor.ONE)

        //? if >=26.2 {
        HitboxConfig.BLEND_SUBTRACT -> BlendFunction(SrcFactor.SRC_ALPHA, DstFactor.ONE, BlendOp.REVERSE_SUBTRACT, SrcFactor.ZERO, DstFactor.ONE, BlendOp.ADD)

        HitboxConfig.BLEND_DARKEN -> BlendFunction(SrcFactor.ONE, DstFactor.ONE, BlendOp.MIN, SrcFactor.ZERO, DstFactor.ONE, BlendOp.ADD)

        HitboxConfig.BLEND_LIGHTEN -> BlendFunction(SrcFactor.ONE, DstFactor.ONE, BlendOp.MAX, SrcFactor.ZERO, DstFactor.ONE, BlendOp.ADD)

        //?} else {
        /*HitboxConfig.BLEND_SUBTRACT -> BlendFunction(SrcFactor.SRC_ALPHA, DstFactor.ONE, SrcFactor.ZERO, DstFactor.ONE)
        HitboxConfig.BLEND_DARKEN, HitboxConfig.BLEND_LIGHTEN -> BlendFunction(SrcFactor.ONE, DstFactor.ONE, SrcFactor.ZERO, DstFactor.ONE)
        *///?}
        else -> BlendFunction.TRANSLUCENT
    }

    fun opSuffix(mode: Int): String = when (mode) {
        HitboxConfig.BLEND_SUBTRACT -> "_op_reverse_subtract"
        HitboxConfig.BLEND_DARKEN -> "_op_min"
        HitboxConfig.BLEND_LIGHTEN -> "_op_max"
        else -> ""
    }
    //?}

    //? if >=1.21.11 && <26.4 {
    /*fun withBlend(builder: RenderPipeline.Builder, mode: Int): RenderPipeline.Builder =
        //? if >=26.1 {
        builder.withColorTargetState(ColorTargetState(function(mode)))
        //?} else
        //builder.withBlend(function(mode))
    *///?}

    //? if <1.21.11 {
    /*fun apply(mode: Int) {
        val equation = when (mode) {
            HitboxConfig.BLEND_SUBTRACT -> GL14.GL_FUNC_REVERSE_SUBTRACT
            HitboxConfig.BLEND_DARKEN -> GL14.GL_MIN
            HitboxConfig.BLEND_LIGHTEN -> GL14.GL_MAX
            else -> GL14.GL_FUNC_ADD
        }
        //? if >1.8.9
        if (vulkan) RenderSystem.blendEquation(equation) else
        GL20.glBlendEquationSeparate(equation, GL14.GL_FUNC_ADD)
        val (src, dst, srcAlpha, dstAlpha) = when (mode) {
            HitboxConfig.BLEND_ADDITIVE -> intArrayOf(GL11.GL_SRC_ALPHA, GL11.GL_ONE, GL11.GL_ONE, GL11.GL_ONE_MINUS_SRC_ALPHA)
            HitboxConfig.BLEND_MULTIPLY -> intArrayOf(GL11.GL_ZERO, GL11.GL_SRC_COLOR, GL11.GL_ZERO, GL11.GL_ONE)
            HitboxConfig.BLEND_SCREEN -> intArrayOf(GL11.GL_ONE, GL11.GL_ONE_MINUS_SRC_COLOR, GL11.GL_ONE, GL11.GL_ONE_MINUS_SRC_ALPHA)
            HitboxConfig.BLEND_INVERT -> intArrayOf(GL11.GL_ONE_MINUS_DST_COLOR, GL11.GL_ONE_MINUS_SRC_COLOR, GL11.GL_ZERO, GL11.GL_ONE)
            HitboxConfig.BLEND_SUBTRACT -> intArrayOf(GL11.GL_SRC_ALPHA, GL11.GL_ONE, GL11.GL_ZERO, GL11.GL_ONE)
            HitboxConfig.BLEND_DARKEN, HitboxConfig.BLEND_LIGHTEN -> intArrayOf(GL11.GL_ONE, GL11.GL_ONE, GL11.GL_ZERO, GL11.GL_ONE)
            else -> intArrayOf(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA, GL11.GL_ONE, GL11.GL_ONE_MINUS_SRC_ALPHA)
        }
        //? if >1.8.9 {
        RenderSystem.blendFuncSeparate(src, dst, srcAlpha, dstAlpha)
        //?} else
        //GlStateManager.blendFuncSeparate(src, dst, srcAlpha, dstAlpha)
    }
    *///?}

    //? if 1.8.9 {
    /*private val fogColor = BufferUtils.createFloatBuffer(4)

    fun fog(mode: Int) {
        val neutral = fogNeutral(mode)
        for (i in 0 until 4) fogColor.put(i, neutral)
        GL11.glFog(GL11.GL_FOG_COLOR, fogColor)
    }
    *///?}

    //? if >1.8.9 && <1.21.11 {
    /*// VulkanMod has no OpenGL context, so a raw GL call crashes
    private val vulkan = FabricLoader.getInstance().isModLoaded("vulkanmod")

    fun renderType(name: String, base: RenderType, mode: Int): RenderType = object : RenderType(
        "polyhitbox_$name", base.format(), base.mode(), base.bufferSize(), false, false,
        { base.setupRenderState(); apply(mode) }, { apply(HitboxConfig.BLEND_NORMAL); base.clearRenderState() },
    ) {}
    *///?}
}
