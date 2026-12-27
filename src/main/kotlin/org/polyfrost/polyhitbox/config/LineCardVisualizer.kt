package org.polyfrost.polyhitbox.config

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.unit.dp
import org.polyfrost.compose.render.PolyColor
import org.polyfrost.design.ui.ExperimentalDesignUiApi
import org.polyfrost.design.ui.components.Checkbox
import org.polyfrost.design.ui.components.TooltipBox
import org.polyfrost.design.ui.theme.PolySpacing
import org.polyfrost.oneconfig.api.config.v1.Property
import org.polyfrost.oneconfig.api.config.v1.Visualizer
import org.polyfrost.oneconfig.api.platform.v1.Platform
import org.polyfrost.oneconfig.internal.ui.components.settings.Option
import java.util.function.Predicate

class LineCard(
    val color: Property<PolyColor>,
    val hoverColor: Property<PolyColor>,
    val iframeColor: Property<PolyColor>,
    val thickness: Property<Float>?,
    val hoverToggle: Property<Boolean>,
    val iframeToggle: Property<Boolean>,
) {
    companion object {
        const val KEY = "polyhitbox_lineCard"
    }
}

class LineCardVisualizer : Visualizer {
    // design-ui is what OneConfig's own settings are drawn with
    @OptIn(ExperimentalDesignUiApi::class)
    @Composable
    override fun visualize(prop: Property<*>) {
        val card = prop.getMetadata<LineCard>(LineCard.KEY) ?: return

        // ModConfig only attaches a line card to boolean toggles
        @Suppress("UNCHECKED_CAST")
        val toggle = prop as Property<Boolean>
        val shown = observe(toggle) == true
        val hover = observe(card.hoverToggle) == true
        val iframe = observe(card.iframeToggle) == true
        val contentAlpha = if (shown) 1f else 0.4f

        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(GROUP_GAP)) {
            Row(Modifier.alpha(contentAlpha), horizontalArrangement = Arrangement.spacedBy(SWATCH_GAP)) {
                Swatch("polyhitbox.config.line_card.color", card.color)
                if (hover) Swatch("polyhitbox.config.line_card.hovered_color", card.hoverColor)
                if (iframe) Swatch("polyhitbox.config.line_card.after_hit_color", card.iframeColor)
            }
            Box(Modifier.width(SPINNER_WIDTH).alpha(contentAlpha), contentAlignment = Alignment.CenterEnd) {
                val thickness = card.thickness
                if (thickness != null) {
                    Visualizer[Visualizer.NumberVisualizer::class.java]?.visualize(thickness)
                } else {
                    Spacer(Modifier.width(SPINNER_WIDTH))
                }
            }
            Checkbox(shown, { toggle.set(it) }, label = toggle.title?.toString()?.let(::localized))
        }
    }

    // design-ui is what OneConfig's own settings are drawn with
    @OptIn(ExperimentalDesignUiApi::class)
    @Composable
    private fun Swatch(label: String, prop: Property<PolyColor>) {
        TooltipBox(localized(label)) {
            Option(prop)
        }
    }

    // Titles and labels arrive as translation keys, which the design-ui
    // components would otherwise show raw
    private fun localized(text: String): String =
        if (Platform.i18n().hasTranslation(text)) Platform.i18n().translateString(text) else text

    @Composable
    private fun <T> observe(prop: Property<T>): T? {
        var value by remember(prop) { mutableStateOf(prop.get()) }
        DisposableEffect(prop) {
            val listener = Predicate<T> { value = it; false }
            prop.addCallback(listener)
            onDispose { prop.removeCallback(listener) }
        }
        return value
    }

    companion object {
        private val SPINNER_WIDTH = 96.dp

        // design-ui is what OneConfig's own settings are drawn with
        @OptIn(ExperimentalDesignUiApi::class)
        private val SWATCH_GAP = PolySpacing.Default.s

        // design-ui is what OneConfig's own settings are drawn with
        @OptIn(ExperimentalDesignUiApi::class)
        private val GROUP_GAP = PolySpacing.Default.l

        private val CONTROL_SIZE = 24.dp

        val MAX_WIDTH = CONTROL_SIZE * 3 + SWATCH_GAP * 2 + GROUP_GAP + SPINNER_WIDTH + GROUP_GAP + CONTROL_SIZE
    }
}
