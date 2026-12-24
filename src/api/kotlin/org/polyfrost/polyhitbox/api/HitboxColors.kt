package org.polyfrost.polyhitbox.api

import net.minecraft.world.entity.Entity
import org.slf4j.LoggerFactory

/**
 * The parts of a hitbox that have their own color.
 */
public enum class HitboxElement {
    /**
     * The filled faces of the box, or the filled shape of a 2D hitbox.
     */
    SIDE,

    /**
     * The edges of the box, or the border of a 2D hitbox.
     */
    OUTLINE,

    /**
     * The line at the height the entity sees from.
     */
    EYE_HEIGHT,

    /**
     * The line in the direction the entity is looking.
     */
    VIEW_RAY,
}

/**
 * The states that make PolyHitbox switch to another one of the user's colors.
 *
 * Both only apply while the user has the matching setting on for this kind of entity, and both are off by default.
 */
public enum class HitboxCondition {
    /**
     * The entity is under the crosshair, and "Different Color on Hover" is on.
     */
    HOVERED,

    /**
     * The entity was hit a moment ago, and "Different Color After a Hit" is on. Its color wins over the [HOVERED] one.
     */
    IFRAME,
}

/**
 * What a [HitboxColorProvider] is asked to color.
 *
 * Only PolyHitbox implements this. Don't keep a context after the call, because it holds on to its entity.
 */
public interface HitboxColorContext {
    /**
     * The entity the hitbox belongs to.
     */
    public val entity: Entity

    /**
     * The part of the hitbox the color is for.
     */
    public val element: HitboxElement

    /**
     * Whether [condition] applies. Both can apply at once, and the color then comes from [HitboxCondition.IFRAME].
     */
    public fun has(condition: HitboxCondition): Boolean
}

/**
 * Changes the colors of hitboxes in the world. The preview in PolyHitbox's settings doesn't ask providers.
 */
public fun interface HitboxColorProvider {
    /**
     * Returns the color to draw with, or [argb] to leave it as it is.
     *
     * This runs on the render thread in every frame, for every part the user turned on of every hitbox in view, so keep
     * it fast. A part can still end up hidden or cut off afterwards. A provider that throws is logged and unregistered.
     *
     * @param argb the user's color as `0xAARRGGBB` without premultiplied alpha, already changed by the providers
     *   registered before this one. The returned color has the same format.
     */
    public fun color(context: HitboxColorContext, argb: Int): Int
}

/**
 * The registry of [HitboxColorProvider]s.
 *
 * Both methods can be called from any thread and at any time, also before PolyHitbox itself has started. A change shows
 * up by the next frame.
 */
public object HitboxColors {

    private val logger = LoggerFactory.getLogger("PolyHitbox")

    @Volatile
    private var providers: Array<HitboxColorProvider> = emptyArray()

    /**
     * Adds [provider] after the ones that are already registered. Does nothing if the same instance is registered.
     */
    @JvmStatic
    public fun register(provider: HitboxColorProvider) {
        synchronized(this) {
            if (providers.none { it === provider }) providers += provider
        }
    }

    /**
     * Removes [provider], which has to be the same instance that was registered. Does nothing if it isn't registered.
     */
    @JvmStatic
    public fun unregister(provider: HitboxColorProvider) {
        synchronized(this) {
            providers = providers.filterNot { it === provider }.toTypedArray()
        }
    }

    internal fun snapshot(): Array<HitboxColorProvider> = providers

    internal fun disable(provider: HitboxColorProvider, error: Throwable) {
        unregister(provider)
        logger.error("Unregistered hitbox color provider {} because it threw.", provider.javaClass.name, error)
    }
}
