package org.polyfrost.polyhitbox.config

import com.mojang.blaze3d.platform.InputConstants
import org.polyfrost.compose.render.PolyColor
import org.polyfrost.oneconfig.api.config.v1.Config
import org.polyfrost.oneconfig.api.config.v1.Properties
import org.polyfrost.oneconfig.api.config.v1.Property
import org.polyfrost.oneconfig.api.config.v1.Property.Display
import org.polyfrost.oneconfig.api.config.v1.Tree
import org.polyfrost.oneconfig.api.config.v1.Visualizer
import org.polyfrost.oneconfig.api.platform.v1.Platform
import org.polyfrost.oneconfig.api.ui.v1.keybind.KeybindHelper
import org.polyfrost.oneconfig.api.ui.v1.keybind.OneConfigKeybind
import org.polyfrost.polyhitbox.render.HitboxPreview
import java.util.function.Consumer
import java.util.function.Predicate
import java.util.function.Supplier

object ModConfig : Config(
    "polyhitbox.json",
    "/assets/polyhitbox/polyhitbox.svg",
    "PolyHitbox",
    Config.Category.COMBAT,
) {
    // One framebuffer pixel; narrower lines can miss every pixel and drop out
    private const val THICKNESS_MIN = 1f / HitboxConfig.VANILLA_WIDTH
    private const val THICKNESS_MAX = 3f
    private const val THICKNESS_STEP = 0.05f
    private const val LEGACY_THICKNESS_STEP = 0.25f
    private const val THICKNESS_DESC = "polyhitbox.config.thickness.description"

    var enabled = false

    var hideInF1 = true

    var thinWithDistance = true

    var accurateHitboxes = true

    var toggled = false

    var retainToggle = true

    var hideAll = false

    var holdingItems: List<String> = emptyList()

    var keepShowingFor = 0f

    var includeOffhand = true

    var toggleKeybind: OneConfigKeybind = defaultToggleKeybind()

    private fun defaultToggleKeybind(): OneConfigKeybind = KeybindHelper.builder()
        .key(InputConstants.KEY_F3, InputConstants.KEY_B)
        .action { pressed: Boolean ->
            // Rebinding through the settings UI swaps in a keybind that is not screen aware
            // so we check here instead of in the keybind itself
            if (pressed && enabled && Platform.screen().current<Any?>() == null) {
                toggled = !toggled
                hideAll = !hideAll
            }
            true
        }
        .build()

    private val holdingProps = ArrayList<Property<*>>()

    init {
        preload()
        if (!retainToggle) toggled = false
    }

    override fun onInitialized(tree: Tree) {
        val legacy = tree.map.keys.filter { key -> tree.get(key) is Property<*> && HitboxCategory.entries.any { key.startsWith("${it.name}_") } }
        if (legacy.isEmpty()) return
        migrateFlatCategories(tree)
        migrateLegacyStyle(tree)
        migrateSplitOverride(tree)
        legacy.forEach { tree.remove(it) }
        save()
        revaluateDisplays(tree)
    }

    // Saves from 1.3.9 or earlier keep every category's settings at the root instead of in its accordion
    private fun migrateFlatCategories(root: Tree) {
        for (category in HitboxCategory.entries) {
            root.getChild(category.name)?.onAllProps { id, prop ->
                root.getProp(id)?.let { prop.overwrite(it, false) }
            }
        }
    }

    private fun migrateSplitOverride(root: Tree) {
        val general = HitboxCategory.DEFAULT.config
        for (category in HitboxCategory.entries) {
            if (category == HitboxCategory.DEFAULT) continue
            val key = category.name
            val legacy = root.getProp("${key}_overwriteDefault")?.get() as? Boolean
            val logic = root.getProp("${key}_overwriteLogic")?.get() as? Boolean ?: legacy
            val visuals = root.getProp("${key}_overwriteVisuals")?.get() as? Boolean ?: legacy
            if (logic == null && visuals == null) continue
            val cfg = category.config
            cfg.override = logic == true || visuals == true
            if (logic == true && visuals != true) cfg.copyVisualsFrom(general)
            if (visuals == true && logic != true) cfg.showCondition = general.showCondition
        }
    }

    // Migrates line settings from 1.1.2 or earlier which are identified by the old lineStyle property
    private fun migrateLegacyStyle(root: Tree) {
        for (category in HitboxCategory.entries) {
            val key = category.name
            val legacy = (root.getProp("${key}_lineStyle")?.get() as? Number)?.toInt() ?: continue
            val cfg = category.config
            // Old order was Normal Proportioned Dashed so Proportioned collapses onto Normal
            cfg.lineMode = if (legacy == 2) HitboxConfig.DASHED else HitboxConfig.NORMAL
            cfg.outlineThickness = legacyThickness(root, "${key}_outlineThickness", cfg.outlineThickness)
            cfg.eyeHeightThickness = legacyThickness(root, "${key}_eyeHeightThickness", cfg.eyeHeightThickness)
            cfg.viewRayThickness = legacyThickness(root, "${key}_viewRayThickness", cfg.viewRayThickness)
        }
    }

    // Old thickness was a pixel count that drew 1.4x wider than asked so convert and snap to a step
    private fun legacyThickness(saved: Tree, key: String, current: Float): Float {
        val legacy = (saved.getProp(key)?.get() as? Number)?.toFloat() ?: return current
        val multiplier = legacy * 1.4f / HitboxConfig.VANILLA_WIDTH
        return (Math.round(multiplier / LEGACY_THICKNESS_STEP) * LEGACY_THICKNESS_STEP).coerceIn(THICKNESS_MIN, THICKNESS_MAX)
    }

    override fun makeTree(): Tree {
        val tree = Tree.tree(id)
        holdingProps.clear()
        val enableProp = addGeneral(tree)
        for (category in HitboxCategory.entries) {
            addCategory(tree, category, enableProp.takeIf { category == HitboxCategory.DEFAULT })
        }
        tree.addMetadata("preview", HitboxPreview)
        tree.addMetadata("previewHeight", 240)
        return tree
    }

    private fun addGeneral(root: Tree): Property<Boolean> {
        val tab = "General"
        val sub = "General"
        val enableProp = switch("enabled", "polyhitbox.config.enabled", "polyhitbox.config.enabled.description", { enabled }, { enabled = it }, tab, sub)
        val hideInF1Prop = switch(
            "hideInF1", "polyhitbox.config.hide_in_f1",
            "polyhitbox.config.hide_in_f1.description",
            { hideInF1 }, { hideInF1 = it }, tab, sub,
        )
        val thinWithDistanceProp = switch(
            "thinWithDistance", "polyhitbox.config.thin_with_distance",
            "polyhitbox.config.thin_with_distance.description",
            { thinWithDistance }, { thinWithDistance = it }, tab, sub,
        )
        val toggleKeybindProp = keybind(
            "toggleKeybind", "polyhitbox.config.toggle_keybind",
            "polyhitbox.config.toggle_keybind.description",
            { toggleKeybind }, { toggleKeybind = it }, defaultToggleKeybind(), tab, sub,
        )
        val retainToggleProp = switch(
            "retainToggle", "polyhitbox.config.retain_toggle",
            "polyhitbox.config.retain_toggle.description",
            { retainToggle }, { retainToggle = it }, tab, sub,
        )
        // Stored so the toggle can survive a restart
        val toggledProp = switch("toggled", "polyhitbox.config.toggled", "", { toggled }, { toggled = it }, tab, sub)
            .also { it.addMetadata("hidden", true) }
        val holdingItemsProp = itemList(
            "holdingItems", "polyhitbox.config.holding_items",
            "polyhitbox.config.holding_items.description",
            { holdingItems }, { holdingItems = it }, tab, sub,
        )
        //? if >1.8.9 {
        val offhandProp = switch(
            "includeOffhand", "polyhitbox.config.include_offhand", "polyhitbox.config.include_offhand.description",
            { includeOffhand }, { includeOffhand = it }, tab, sub,
        )
        //?}
        val keepShowingProp = sliderFloat(
            "keepShowingFor", "polyhitbox.config.keep_showing_for",
            "polyhitbox.config.keep_showing_for.description",
            { keepShowingFor }, { keepShowingFor = it }, 0f, 10f, 0.5f, tab, sub,
        )

        root.put(enableProp)
        root.put(hideInF1Prop)
        root.put(thinWithDistanceProp)
        //? if = 1.8.9 {
        /*val accurateHitboxesProp = switch(
            "accurateHitboxes", "polyhitbox.config.accurate_hitboxes",
            "polyhitbox.config.accurate_hitboxes.description",
            { accurateHitboxes }, { accurateHitboxes = it }, tab, sub,
        )
        root.put(accurateHitboxesProp)
        accurateHitboxesProp.addDisplayCondition(enableProp, true)
        *///?}
        root.put(toggleKeybindProp)
        root.put(retainToggleProp)
        root.put(toggledProp)
        holdingProps += holdingItemsProp
        //? if >1.8.9
        holdingProps += offhandProp
        holdingProps += keepShowingProp
        holdingProps.forEach { root.put(it) }

        for (prop in listOf(hideInF1Prop, thinWithDistanceProp, toggleKeybindProp, retainToggleProp)) {
            prop.addDisplayCondition(enableProp, true)
        }
        for (prop in holdingProps) {
            prop.addDisplayCondition(enableProp, true)
            prop.addDisplayCondition(Supplier { shown(HitboxCategory.anyHolding()) })
        }
        return enableProp
    }

    // enableProp is only passed for the General category, whose settings it hides
    private fun addCategory(root: Tree, category: HitboxCategory, enableProp: Property<Boolean>?) {
        // Separator must not be a dot because the JSON serializer treats it as a nested path
        // so the saved value never maps back onto the property and every field resets
        val key = category.name
        val tab = "General"
        val cfg = { category.config }
        val isDefault = category == HitboxCategory.DEFAULT
        val sub = "polyhitbox.config.subcategory.hitboxes"
        val tree = Tree(key, category.displayName, null, null).also {
            it.addMetadata("category", tab)
            it.addMetadata("subcategory", sub)
        }

        val overrideProp = if (isDefault) null else overrideSwitch(category, tab, sub)

        val showCondition = radio(
            "${key}_showCondition", "polyhitbox.config.show_condition",
            "polyhitbox.config.show_condition.description",
            { cfg().showCondition }, { cfg().showCondition = it },
            arrayOf("polyhitbox.config.show_condition.option.always", "polyhitbox.config.show_condition.option.toggled", "polyhitbox.config.show_condition.option.hovered", "polyhitbox.config.show_condition.option.never", "polyhitbox.config.show_condition.option.held"), tab, sub,
        )
        val showGroundedProp: Property<Boolean>? = if (category == HitboxCategory.ARROW) {
            switch(
                "${key}_showGrounded", "polyhitbox.config.show_grounded",
                "polyhitbox.config.show_grounded.description",
                { cfg().showGrounded }, { cfg().showGrounded = it }, tab, sub,
            )
        } else {
            null
        }
        val lineStyle = dropdown(
            "${key}_lineMode", "polyhitbox.config.line_style", "polyhitbox.config.line_style.description",
            { cfg().lineMode }, { cfg().lineMode = it },
            arrayOf("polyhitbox.config.line_style.option.normal", "polyhitbox.config.line_style.option.dashed", "polyhitbox.config.line_style.option.corners_only"), tab, sub,
        )
        val dashFactor = sliderInt(
            "${key}_dashFactor", "polyhitbox.config.dash_factor", "polyhitbox.config.dash_factor.description",
            { cfg().dashFactor }, { cfg().dashFactor = it }, 1f, 20f, 1f, tab, sub,
        )
        val blendMode = dropdown(
            "${key}_blendMode", "polyhitbox.config.blend_mode",
            "polyhitbox.config.blend_mode.description",
            { cfg().blendMode }, { cfg().blendMode = it },
            arrayOf("polyhitbox.config.blend_mode.option.normal", "polyhitbox.config.blend_mode.option.additive", "polyhitbox.config.blend_mode.option.multiply", "polyhitbox.config.blend_mode.option.screen", "polyhitbox.config.blend_mode.option.invert", "polyhitbox.config.blend_mode.option.subtract", "polyhitbox.config.blend_mode.option.darken", "polyhitbox.config.blend_mode.option.lighten"), tab, sub,
        )
        val drawOverEntity = switch(
            "${key}_drawOverEntity", "polyhitbox.config.draw_over_entity",
            "polyhitbox.config.draw_over_entity.description",
            { cfg().drawOverEntity }, { cfg().drawOverEntity = it }, tab, sub,
        )
        val flat = switch(
            "${key}_flat", "polyhitbox.config.flat",
            "polyhitbox.config.flat.description",
            { cfg().flat }, { cfg().flat = it }, tab, sub,
        )
        val flatShape = dropdown(
            "${key}_flatShape", "polyhitbox.config.flat_shape",
            "polyhitbox.config.flat_shape.description",
            { cfg().flatShape }, { cfg().flatShape = it },
            arrayOf("polyhitbox.config.flat_shape.option.exact", "polyhitbox.config.flat_shape.option.surrounding_square", "polyhitbox.config.flat_shape.option.fitted_square"), tab, sub,
        )
        val flatKeepOnScreen = switch(
            "${key}_flatKeepOnScreen", "polyhitbox.config.flat_keep_on_screen",
            "polyhitbox.config.flat_keep_on_screen.description",
            { cfg().flatKeepOnScreen }, { cfg().flatKeepOnScreen = it }, tab, sub,
        )
        val hoverColor = switch(
            "${key}_hoverColor", "polyhitbox.config.hover_color",
            "polyhitbox.config.hover_color.description",
            { cfg().hoverColor }, { cfg().hoverColor = it }, tab, sub,
        )
        val iframeColor = switch(
            "${key}_iframeColor", "polyhitbox.config.iframe_color",
            "polyhitbox.config.iframe_color.description",
            { cfg().iframeColor }, { cfg().iframeColor = it }, tab, sub,
        )

        val sideColor = color("${key}_sideColor", "polyhitbox.config.side_color", { cfg().sideColor }, { cfg().sideColor = it }, tab, sub)
        val sideHoverColor = color("${key}_sideHoverColor", "polyhitbox.config.side_hover_color", { cfg().sideHoverColor }, { cfg().sideHoverColor = it }, tab, sub)
        val sideIframeColor = color("${key}_sideIframeColor", "polyhitbox.config.side_iframe_color", { cfg().sideIframeColor }, { cfg().sideIframeColor = it }, tab, sub)

        val outlineColor = color("${key}_outlineColor", "polyhitbox.config.outline_color", { cfg().outlineColor }, { cfg().outlineColor = it }, tab, sub)
        val outlineHoverColor = color("${key}_outlineHoverColor", "polyhitbox.config.outline_hover_color", { cfg().outlineHoverColor }, { cfg().outlineHoverColor = it }, tab, sub)
        val outlineIframeColor = color("${key}_outlineIframeColor", "polyhitbox.config.outline_iframe_color", { cfg().outlineIframeColor }, { cfg().outlineIframeColor = it }, tab, sub)
        val outlineThickness = sliderFloat("${key}_outlineThickness", "polyhitbox.config.outline_thickness", THICKNESS_DESC, { cfg().outlineThickness }, { cfg().outlineThickness = it }, THICKNESS_MIN, THICKNESS_MAX, THICKNESS_STEP, tab, sub)

        val eyeHeightColor = color("${key}_eyeHeightColor", "polyhitbox.config.eye_height_color", { cfg().eyeHeightColor }, { cfg().eyeHeightColor = it }, tab, sub)
        val eyeHeightHoverColor = color("${key}_eyeHeightHoverColor", "polyhitbox.config.eye_height_hover_color", { cfg().eyeHeightHoverColor }, { cfg().eyeHeightHoverColor = it }, tab, sub)
        val eyeHeightIframeColor = color("${key}_eyeHeightIframeColor", "polyhitbox.config.eye_height_iframe_color", { cfg().eyeHeightIframeColor }, { cfg().eyeHeightIframeColor = it }, tab, sub)
        val eyeHeightThickness = sliderFloat("${key}_eyeHeightThickness", "polyhitbox.config.eye_height_thickness", THICKNESS_DESC, { cfg().eyeHeightThickness }, { cfg().eyeHeightThickness = it }, THICKNESS_MIN, THICKNESS_MAX, THICKNESS_STEP, tab, sub)

        val viewRayColor = color("${key}_viewRayColor", "polyhitbox.config.view_ray_color", { cfg().viewRayColor }, { cfg().viewRayColor = it }, tab, sub)
        val viewRayHoverColor = color("${key}_viewRayHoverColor", "polyhitbox.config.view_ray_hover_color", { cfg().viewRayHoverColor }, { cfg().viewRayHoverColor = it }, tab, sub)
        val viewRayIframeColor = color("${key}_viewRayIframeColor", "polyhitbox.config.view_ray_iframe_color", { cfg().viewRayIframeColor }, { cfg().viewRayIframeColor = it }, tab, sub)
        val viewRayThickness = sliderFloat("${key}_viewRayThickness", "polyhitbox.config.view_ray_thickness", THICKNESS_DESC, { cfg().viewRayThickness }, { cfg().viewRayThickness = it }, THICKNESS_MIN, THICKNESS_MAX, THICKNESS_STEP, tab, sub)

        val showOutline = lineCard(
            "${key}_showOutline", "polyhitbox.config.show_outline", "polyhitbox.config.show_outline.description", { cfg().showOutline }, { cfg().showOutline = it },
            LineCard(outlineColor, outlineHoverColor, outlineIframeColor, outlineThickness, hoverColor, iframeColor), tab, sub,
        )
        val showEyeHeight = lineCard(
            "${key}_showEyeHeight", "polyhitbox.config.show_eye_height", "polyhitbox.config.show_eye_height.description", { cfg().showEyeHeight }, { cfg().showEyeHeight = it },
            LineCard(eyeHeightColor, eyeHeightHoverColor, eyeHeightIframeColor, eyeHeightThickness, hoverColor, iframeColor), tab, sub,
        )
        val showViewRay = lineCard(
            "${key}_showViewRay", "polyhitbox.config.show_view_ray", "polyhitbox.config.show_view_ray.description", { cfg().showViewRay }, { cfg().showViewRay = it },
            LineCard(viewRayColor, viewRayHoverColor, viewRayIframeColor, viewRayThickness, hoverColor, iframeColor), tab, sub,
        )
        val showSide = lineCard(
            "${key}_showSide", "polyhitbox.config.show_side", "polyhitbox.config.show_side.description", { cfg().showSide }, { cfg().showSide = it },
            LineCard(sideColor, sideHoverColor, sideIframeColor, null, hoverColor, iframeColor), tab, sub,
        )
        val cardParts = listOf(
            outlineColor, outlineHoverColor, outlineIframeColor, outlineThickness,
            eyeHeightColor, eyeHeightHoverColor, eyeHeightIframeColor, eyeHeightThickness,
            viewRayColor, viewRayHoverColor, viewRayIframeColor, viewRayThickness,
            sideColor, sideHoverColor, sideIframeColor,
        )
        cardParts.forEach { it.addMetadata("hidden", true) }

        root.put(tree)
        overrideProp?.let { tree.put(it) }
        tree.put(showCondition)
        val visuals = listOf(
            lineStyle, dashFactor, hoverColor, iframeColor,
            showOutline, showEyeHeight, showViewRay, showSide,
            flat, flatShape, flatKeepOnScreen,
            blendMode, drawOverEntity,
        )
        visuals.forEach { tree.put(it) }
        showGroundedProp?.let { tree.put(it) }
        cardParts.forEach { tree.put(it) }

        if (enableProp != null) {
            showCondition.addDisplayCondition(enableProp, true)
            visuals.forEach { it.addDisplayCondition(enableProp, true) }
        }
        overrideProp?.let { p ->
            showCondition.addDisplayCondition(p, false)
            visuals.forEach { it.addDisplayCondition(p, false) }
        }
        showCondition.addCallback(Predicate<Int> { revaluateHoldingProps(); false })
        overrideProp?.addCallback(Predicate<Boolean> { revaluateHoldingProps(); false })
        dashFactor.addDisplayCondition(Supplier { shown(cfg().lineMode == HitboxConfig.DASHED) })
        lineStyle.addCallback(Predicate<Int> { dashFactor.revaluateDisplay(); false })
        val flatOptions = listOf(flatShape, flatKeepOnScreen)
        flatOptions.forEach { it.addDisplayCondition(Supplier { shown(cfg().flat) }) }
        flat.addCallback(Predicate<Boolean> { flatOptions.forEach { option -> option.revaluateDisplay() }; false })
        //? if = 1.8.9
        //if (category == HitboxCategory.END_CRYSTAL || category == HitboxCategory.WIND_CHARGE) tree.onAllProps { _, p -> p.addDisplayCondition(Supplier { Display.HIDDEN }) }
    }

    private fun overrideSwitch(category: HitboxCategory, tab: String, sub: String): Property<Boolean> {
        val parent = if (HitboxCategory.inheritsProjectile(category.config)) "projectile" else "general"
        return Properties.functional(
            Supplier { category.config.override }, Consumer { category.config.override = it },
            "${category.name}_override", "polyhitbox.config.override_$parent",
            "polyhitbox.config.category.${category.name.lowercase()}.override.description",
            Boolean::class.java,
        ).also {
            it.addMetadata("category", tab)
            it.addMetadata("subcategory", sub)
        }
    }

    private fun revaluateDisplays(tree: Tree) {
        tree.onAll { _, node ->
            when (node) {
                is Tree -> revaluateDisplays(node)
                is Property<*> -> node.revaluateDisplay()
            }
        }
    }

    private fun revaluateHoldingProps() {
        for (prop in holdingProps) prop.revaluateDisplay()
    }

    private fun shown(condition: Boolean): Display = if (condition) Display.SHOWN else Display.HIDDEN

    private fun <T : Any> functional(
        id: String, title: String, desc: String,
        getter: () -> T, setter: (T) -> Unit, type: Class<T>,
        visualizer: Class<out Visualizer>, category: String, subcategory: String,
    ): Property<T> {
        val p = Properties.functional(Supplier { getter() }, Consumer { setter(it) }, id, title, desc, type)
        p.addMetadata("category", category)
        p.addMetadata("subcategory", subcategory)
        p.addMetadata("visualizer", visualizer)
        return p
    }

    private fun switch(id: String, title: String, desc: String, getter: () -> Boolean, setter: (Boolean) -> Unit, category: String, subcategory: String) =
        functional(id, title, desc, getter, setter, Boolean::class.javaObjectType, Visualizer.SwitchVisualizer::class.java, category, subcategory)

    private fun lineCard(
        id: String, title: String, desc: String,
        getter: () -> Boolean, setter: (Boolean) -> Unit, card: LineCard, category: String, subcategory: String,
    ): Property<Boolean> {
        val p = functional(id, title, desc, getter, setter, Boolean::class.javaObjectType, LineCardVisualizer::class.java, category, subcategory)
        p.addMetadata(LineCard.KEY, card)
        p.addMetadata("resetWith", listOfNotNull(card.color, card.hoverColor, card.iframeColor, card.thickness))
        p.addMetadata("controlWidth", LineCardVisualizer.MAX_WIDTH.value)
        return p
    }

    // A class literal can't carry the element type
    @Suppress("UNCHECKED_CAST")
    private fun itemList(
        id: String, title: String, desc: String,
        getter: () -> List<String>, setter: (List<String>) -> Unit, category: String, subcategory: String,
    ): Property<List<String>> =
        functional(id, title, desc, getter, setter, List::class.java as Class<List<String>>, Visualizer.ItemListVisualizer::class.java, category, subcategory)

    private fun dropdown(id: String, title: String, desc: String, getter: () -> Int, setter: (Int) -> Unit, options: Array<String>, category: String, subcategory: String) =
        choice(id, title, desc, getter, setter, options, Visualizer.DropdownVisualizer::class.java, category, subcategory)

    private fun radio(id: String, title: String, desc: String, getter: () -> Int, setter: (Int) -> Unit, options: Array<String>, category: String, subcategory: String) =
        choice(id, title, desc, getter, setter, options, Visualizer.RadioVisualizer::class.java, category, subcategory)

    private fun choice(
        id: String, title: String, desc: String,
        getter: () -> Int, setter: (Int) -> Unit, options: Array<String>,
        visualizer: Class<out Visualizer>, category: String, subcategory: String,
    ): Property<Int> {
        // the config file can hold a value that isn't an option, such as one from a newer version
        val p = functional(id, title, desc, getter, { setter(if (it in options.indices) it else 0) }, Int::class.javaObjectType, visualizer, category, subcategory)
        p.addMetadata("options", options)
        return p
    }

    private fun keybind(
        id: String, title: String, desc: String,
        getter: () -> OneConfigKeybind, setter: (OneConfigKeybind) -> Unit,
        default: OneConfigKeybind, category: String, subcategory: String,
    ): Property<OneConfigKeybind> {
        val p = functional(id, title, desc, getter, setter, OneConfigKeybind::class.java, Visualizer.KeybindVisualizer::class.java, category, subcategory)
        p.addMetadata("default", default)
        // Keeps the bind out of Minecraft's Controls menu, which cannot represent a combo like F3+B
        p.addMetadata("oc_no_mc_mirror", true)
        return p
    }

    private fun color(id: String, title: String, getter: () -> PolyColor, setter: (PolyColor) -> Unit, category: String, subcategory: String): Property<PolyColor> {
        val p = functional(id, title, "", getter, setter, PolyColor::class.java, Visualizer.ColorVisualizer::class.java, category, subcategory)
        p.addMetadata("alpha", true)
        // Every color sits in a line row, which only has room for a small square
        p.addMetadata("swatch", true)
        return p
    }

    private fun sliderInt(id: String, title: String, desc: String, getter: () -> Int, setter: (Int) -> Unit, min: Float, max: Float, step: Float, category: String, subcategory: String): Property<Int> {
        val p = functional(id, title, desc, getter, setter, Int::class.javaObjectType, Visualizer.SliderVisualizer::class.java, category, subcategory)
        p.addMetadata("min", min); p.addMetadata("max", max); p.addMetadata("step", step)
        return p
    }

    private fun sliderFloat(id: String, title: String, desc: String, getter: () -> Float, setter: (Float) -> Unit, min: Float, max: Float, step: Float, category: String, subcategory: String): Property<Float> {
        val p = functional(id, title, desc, getter, setter, Float::class.javaObjectType, Visualizer.SliderVisualizer::class.java, category, subcategory)
        p.addMetadata("min", min); p.addMetadata("max", max); p.addMetadata("step", step)
        return p
    }
}
