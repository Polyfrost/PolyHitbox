package org.polyfrost.polyhitbox.render

//? if >=26.4 {
import com.mojang.blaze3d.pipeline.RenderPipeline
import com.mojang.blaze3d.vertex.DefaultVertexFormat
import com.mojang.renderpearl.api.pipeline.BlendFunction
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

// Opaque elements write depth so translucent things drawn later can't wash over them
internal object HitboxRenderTypes {
    //? if >=1.21.11 {
    val opaque: RenderType by lazy { create("opaque", true) }

    val translucent: RenderType by lazy { create("translucent", false) }

    private val irisLoaded = FabricLoader.getInstance().isModLoaded("iris")

    private fun create(name: String, opaque: Boolean): RenderType {
        val pipeline = pipeline(Identifier.fromNamespaceAndPath("polyhitbox", "pipeline/$name"), opaque)
        assignToIris(pipeline)
        // Order independent transparency keeps vanilla's debug quads
        //? if >=26.4 {
        val setup = RenderSetup.builder { stage ->
            if (opaque || stage == null) pipeline else RenderPipelines.debugPrimitive(RenderPipelines.DebugPrimitiveParameters(DebugPrimitiveRenderPipelineVariant.QUADS, stage))
        }
        //?} else {
        /*val setup = RenderSetup.builder(pipeline)
        //? if =26.3
        //if (!opaque) setup.setOitPipelines(RenderPipelines.OIT_DEBUG_QUADS)
        *///?}
        if (!opaque) setup.sortOnUpload()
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
    *///?}

    //? if >=26.4 {
    // Copies the plain stage of vanilla's debug quads
    private fun pipeline(location: Identifier, opaque: Boolean): RenderPipeline =
        RenderPipeline.builder(RenderPipelines.GLOBALS_SNIPPET)
            .withBindGroupLayout(BindGroupLayouts.PROJECTION)
            .withBindGroupLayout(BindGroupLayouts.DYNAMIC_TRANSFORMS)
            .withVertexShader("core/position_color")
            .withFragmentShader("core/position_color")
            .withVertexBinding(0, DefaultVertexFormat.POSITION_COLOR)
            .withPrimitiveTopology(PrimitiveTopology.QUADS)
            .withCull(false)
            .withColorTargetState(if (opaque) ColorTargetState.DEFAULT else ColorTargetState(BlendFunction.TRANSLUCENT))
            .withDepthStencilState(if (opaque) DepthStencilState.DEFAULT else DepthStencilState(CompareOp.GREATER_THAN_OR_EQUAL, false))
            .withLocation(location)
            .build()
    //?} elif >=1.21.11 {
    /*private fun pipeline(location: Identifier, opaque: Boolean): RenderPipeline {
        val builder = RenderPipeline.builder(RenderPipelines.DEBUG_FILLED_SNIPPET).withLocation(location).withCull(false)
        //? if >=26.1 {
        if (opaque) builder.withColorTargetState(ColorTargetState.DEFAULT).withDepthStencilState(DepthStencilState.DEFAULT)
        //?} else
        //if (opaque) builder.withoutBlend().withDepthWrite(true)
        return builder.build()
    }
    *///?}
}
