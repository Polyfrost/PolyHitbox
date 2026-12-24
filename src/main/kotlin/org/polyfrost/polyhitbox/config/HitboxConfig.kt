package org.polyfrost.polyhitbox.config

import org.polyfrost.compose.render.PolyColor

// Held by HitboxCategory and bound to the OneConfig tree in ModConfig so these fields track live edits
class HitboxConfig {
    companion object {
        const val NORMAL = 0
        const val DASHED = 1
        const val CORNERS = 2

        const val BLEND_NORMAL = 0
        const val BLEND_ADDITIVE = 1
        const val BLEND_MULTIPLY = 2
        const val BLEND_SCREEN = 3
        const val BLEND_INVERT = 4
        const val BLEND_SUBTRACT = 5
        const val BLEND_DARKEN = 6
        const val BLEND_LIGHTEN = 7

        const val FLAT_EXACT = 0
        const val FLAT_SURROUNDING = 1
        const val FLAT_FITTED = 2

        const val HOLDING = 4

        // Vanilla line width in framebuffer pixels which is what one thickness unit draws
        const val VANILLA_WIDTH = 2.5f
    }

    // 0 Always 1 Toggled 2 Hovered 3 Never 4 Holding
    var showCondition = 0

    var showGrounded = true

    var override = false

    var lineMode = NORMAL
    var dashFactor = 10

    val innerLineMode get() = if (lineMode == CORNERS) NORMAL else lineMode

    var drawOverEntity = false

    var blendMode = BLEND_NORMAL

    var flat = false
    var flatShape = FLAT_EXACT
    var flatKeepOnScreen = false

    var hoverColor = false

    var iframeColor = false

    var showSide = false
    var sideColor: PolyColor = PolyColor.rgba(255, 255, 255, 63)
    var sideHoverColor: PolyColor = PolyColor.rgba(255, 85, 85, 63)
    var sideIframeColor: PolyColor = PolyColor.rgba(85, 255, 85, 63)

    var showOutline = true
    var outlineColor: PolyColor = PolyColor.rgba(255, 255, 255, 255)
    var outlineHoverColor: PolyColor = PolyColor.rgba(255, 85, 85, 255)
    var outlineIframeColor: PolyColor = PolyColor.rgba(85, 255, 85, 255)
    var outlineThickness = 1f

    var showEyeHeight = true
    var eyeHeightColor: PolyColor = PolyColor.rgba(255, 0, 0, 255)
    var eyeHeightHoverColor: PolyColor = PolyColor.rgba(255, 0, 0, 255)
    var eyeHeightIframeColor: PolyColor = PolyColor.rgba(85, 255, 85, 255)
    var eyeHeightThickness = 1f

    var showViewRay = true
    var viewRayColor: PolyColor = PolyColor.rgba(0, 0, 255, 255)
    var viewRayHoverColor: PolyColor = PolyColor.rgba(0, 0, 255, 255)
    var viewRayIframeColor: PolyColor = PolyColor.rgba(85, 255, 85, 255)
    var viewRayThickness = 1f

    @JvmField var sideArgb = 0

    @JvmField var sideHoverArgb = 0

    @JvmField var sideIframeArgb = 0

    @JvmField var outlineArgb = 0

    @JvmField var outlineHoverArgb = 0

    @JvmField var outlineIframeArgb = 0

    @JvmField var eyeHeightArgb = 0

    @JvmField var eyeHeightHoverArgb = 0

    @JvmField var eyeHeightIframeArgb = 0

    @JvmField var viewRayArgb = 0

    @JvmField var viewRayHoverArgb = 0

    @JvmField var viewRayIframeArgb = 0

    fun copyVisualsFrom(other: HitboxConfig) {
        fun PolyColor.copy() = withChroma(chroma)
        lineMode = other.lineMode
        dashFactor = other.dashFactor
        drawOverEntity = other.drawOverEntity
        blendMode = other.blendMode
        flat = other.flat
        flatShape = other.flatShape
        flatKeepOnScreen = other.flatKeepOnScreen
        hoverColor = other.hoverColor
        iframeColor = other.iframeColor
        showSide = other.showSide
        sideColor = other.sideColor.copy()
        sideHoverColor = other.sideHoverColor.copy()
        sideIframeColor = other.sideIframeColor.copy()
        showOutline = other.showOutline
        outlineColor = other.outlineColor.copy()
        outlineHoverColor = other.outlineHoverColor.copy()
        outlineIframeColor = other.outlineIframeColor.copy()
        outlineThickness = other.outlineThickness
        showEyeHeight = other.showEyeHeight
        eyeHeightColor = other.eyeHeightColor.copy()
        eyeHeightHoverColor = other.eyeHeightHoverColor.copy()
        eyeHeightIframeColor = other.eyeHeightIframeColor.copy()
        eyeHeightThickness = other.eyeHeightThickness
        showViewRay = other.showViewRay
        viewRayColor = other.viewRayColor.copy()
        viewRayHoverColor = other.viewRayHoverColor.copy()
        viewRayIframeColor = other.viewRayIframeColor.copy()
        viewRayThickness = other.viewRayThickness
    }

    fun resolveColors() {
        if (showSide) {
            sideArgb = sideColor.argb
            if (hoverColor) sideHoverArgb = sideHoverColor.argb
            if (iframeColor) sideIframeArgb = sideIframeColor.argb
        }
        if (showOutline) {
            outlineArgb = outlineColor.argb
            if (hoverColor) outlineHoverArgb = outlineHoverColor.argb
            if (iframeColor) outlineIframeArgb = outlineIframeColor.argb
        }
        if (showEyeHeight) {
            eyeHeightArgb = eyeHeightColor.argb
            if (hoverColor) eyeHeightHoverArgb = eyeHeightHoverColor.argb
            if (iframeColor) eyeHeightIframeArgb = eyeHeightIframeColor.argb
        }
        if (showViewRay) {
            viewRayArgb = viewRayColor.argb
            if (hoverColor) viewRayHoverArgb = viewRayHoverColor.argb
            if (iframeColor) viewRayIframeArgb = viewRayIframeColor.argb
        }
    }
}
