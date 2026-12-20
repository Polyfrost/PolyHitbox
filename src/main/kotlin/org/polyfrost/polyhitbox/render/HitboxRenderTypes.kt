package org.polyfrost.polyhitbox.render

//? if >=26.4 {
import com.mojang.blaze3d.pipeline.RenderPipeline
import com.mojang.blaze3d.vertex.DefaultVertexFormat
import com.mojang.renderpearl.api.pipeline.ColorTargetState
import com.mojang.renderpearl.api.pipeline.CompareOp
import com.mojang.renderpearl.api.pipeline.DepthStencilState
import com.mojang.renderpearl.api.pipeline.PrimitiveTopology
import net.minecraft.client.renderer.BindGroupLayouts
import net.minecraft.client.renderer.pipeline.RenderPipelines
import net.minecraft.client.renderer.pipeline.variant.DebugPrimitiveRenderPipelineVariant
//?} elif >=26.3 {
/*import com.mojang.renderpearl.api.pipeline.ColorTargetState
import com.mojang.renderpearl.api.pipeline.DepthStencilState
import com.mojang.renderpearl.api.pipeline.RenderPipeline
import net.minecraft.client.renderer.BindGroupLayouts
import net.minecraft.client.renderer.RenderPipelines
*///?} elif >=26.1 {
/*import com.mojang.blaze3d.pipeline.ColorTargetState
import com.mojang.blaze3d.pipeline.DepthStencilState
import com.mojang.blaze3d.pipeline.RenderPipeline
import net.minecraft.client.renderer.RenderPipelines
*///?} elif >=1.21.11 {
/*import com.mojang.blaze3d.pipeline.RenderPipeline
import net.minecraft.client.renderer.RenderPipelines
*///?}
//? if >=1.21.11 {
import net.fabricmc.loader.api.FabricLoader
import net.irisshaders.iris.api.v0.IrisApi
import net.irisshaders.iris.api.v0.IrisProgram
import net.minecraft.client.renderer.rendertype.RenderSetup
import net.minecraft.client.renderer.rendertype.RenderType
import net.minecraft.resources.Identifier
//?} elif >1.8.9 {
/*import net.minecraft.client.renderer.RenderType
*///?}
import org.polyfrost.polyhitbox.config.HitboxConfig

// Opaque elements write depth so translucent things drawn later can't wash over them
internal object HitboxRenderTypes {
    val BLEND_MODES = HitboxConfig.BLEND_ADDITIVE..HitboxConfig.BLEND_LIGHTEN

    //? if >=1.21.11 {
    val opaque: RenderType by lazy { create("opaque", true) }

    val translucent: RenderType by lazy { create("translucent", false) }

    private val blended: List<RenderType> by lazy { BLEND_MODES.map { create("blend_$it" + HitboxBlend.opSuffix(it), false, it) } }

    //? if >=26.3
    private val blendedBehind: List<RenderType> by lazy { BLEND_MODES.map { create("blend_behind_$it", false, it, behind = true) } }

    private val irisLoaded = FabricLoader.getInstance().isModLoaded("iris")

    private fun create(name: String, opaque: Boolean, blend: Int = HitboxConfig.BLEND_NORMAL, behind: Boolean = false): RenderType {
        val pipeline = pipeline(Identifier.fromNamespaceAndPath("polyhitbox", "pipeline/$name"), opaque, blend, behind)
        assignToIris(pipeline)
        val plainTranslucent = !opaque && blend == HitboxConfig.BLEND_NORMAL
        // Order independent transparency keeps vanilla's debug quads
        //? if >=26.4 {
        val setup = if (!plainTranslucent) RenderSetup.nonOitBuilder(pipeline) else RenderSetup.builder { stage ->
            if (stage == null) pipeline else RenderPipelines.debugPrimitive(RenderPipelines.DebugPrimitiveParameters(DebugPrimitiveRenderPipelineVariant.QUADS, stage))
        }
        //?} else {
        /*val setup = RenderSetup.builder(pipeline)
        //? if =26.3
        //if (plainTranslucent) setup.setOitPipelines(RenderPipelines.OIT_DEBUG_QUADS)
        *///?}
        if (plainTranslucent) setup.sortOnUpload()
        return RenderType.create("polyhitbox_$name", setup.createRenderSetup())
    }

    private fun assignToIris(pipeline: RenderPipeline) {
        if (!irisLoaded) return
        val api = IrisApi.getInstance()
        if (api.minorApiRevision >= 3) api.assignPipeline(pipeline, IrisProgram.BASIC)
    }
    //?} elif >1.8.9 {
    /*val opaque: RenderType get() = RenderType.debugQuads()

    val translucent: RenderType get() = RenderType.debugStructureQuads()

    private val blended: List<RenderType> by lazy { BLEND_MODES.map { HitboxBlend.renderType("blend_$it", translucent, it) } }
    *///?}

    //? if >1.8.9 {
    fun blended(mode: Int): RenderType = blended[mode - 1]
    //?}

    //? if >=26.3 {
    fun blendedBehind(mode: Int): RenderType = blendedBehind[mode - 1]

    private fun RenderPipeline.Builder.onlyBehind() = this
        .withFragmentShader(Identifier.fromNamespaceAndPath("polyhitbox", "core/hitbox_behind"))
        .withBindGroupLayout(BindGroupLayouts.DEPTH_BOUNDS_SAMPLER)
        //? if >=26.4
        .withShaderDefine("DEPTH_BOUNDS_ATTACHMENT")
    //?}

    //? if >=26.4 {
    // Copies the plain stage of vanilla's debug quads
    private fun pipeline(location: Identifier, opaque: Boolean, blend: Int, behind: Boolean): RenderPipeline =
        RenderPipeline.builder(RenderPipelines.GLOBALS_SNIPPET)
            .withBindGroupLayout(BindGroupLayouts.PROJECTION)
            .withBindGroupLayout(BindGroupLayouts.DYNAMIC_TRANSFORMS)
            .withVertexShader("core/position_color")
            .withFragmentShader("core/position_color")
            .withVertexBinding(0, DefaultVertexFormat.POSITION_COLOR)
            .withPrimitiveTopology(PrimitiveTopology.QUADS)
            .withCull(false)
            .withColorTargetState(if (opaque) ColorTargetState.DEFAULT else ColorTargetState(HitboxBlend.function(blend)))
            .withDepthStencilState(if (opaque) DepthStencilState.DEFAULT else DepthStencilState(CompareOp.GREATER_THAN_OR_EQUAL, false))
            .withLocation(location)
            .apply { if (behind) onlyBehind() }
            .build()
    //?} elif >=1.21.11 {
    /*private fun pipeline(location: Identifier, opaque: Boolean, blend: Int, behind: Boolean): RenderPipeline {
        val builder = RenderPipeline.builder(RenderPipelines.DEBUG_FILLED_SNIPPET).withLocation(location).withCull(false)
        if (blend != HitboxConfig.BLEND_NORMAL) HitboxBlend.withBlend(builder, blend)
        //? if >=26.1 {
        if (opaque) builder.withColorTargetState(ColorTargetState.DEFAULT).withDepthStencilState(DepthStencilState.DEFAULT)
        //?} else
        //if (opaque) builder.withoutBlend().withDepthWrite(true)
        //? if =26.3
        //if (behind) builder.onlyBehind()
        return builder.build()
    }
    *///?}
}
