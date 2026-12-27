package org.polyfrost.polyhitbox.test

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.ValueSource
import org.polyfrost.oneconfig.api.config.v1.Property
import org.polyfrost.polyhitbox.config.ModConfig

class UnknownOptionTest {
    @ParameterizedTest
    @ValueSource(strings = ["showCondition", "lineMode", "blendMode", "flatShape"])
    fun `a saved value that is not an option becomes the default`(option: String) {
        // the tree doesn't know the type of its options
        @Suppress("UNCHECKED_CAST")
        val property = checkNotNull(ModConfig.tree?.getChild("DEFAULT")).getProp("DEFAULT_$option") as Property<Int>
        for (unknown in listOf(-1, 99)) {
            property.set(1)
            property.set(unknown)
            assertEquals(0, property.get())
        }
    }
}
