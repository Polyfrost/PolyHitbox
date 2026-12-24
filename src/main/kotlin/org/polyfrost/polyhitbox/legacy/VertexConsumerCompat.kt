package org.polyfrost.polyhitbox.legacy

//? if = 1.8.9 {
/*import com.mojang.blaze3d.vertex.BufferBuilder

interface VertexConsumerCompat {
    fun addVertex(x: Float, y: Float, z: Float): BufferBuilder =
        (this as BufferBuilder).vertex(x.toDouble(), y.toDouble(), z.toDouble())

    // Ends the vertex, since modern has no explicit end call
    fun setColor(argb: Int): BufferBuilder {
        val buffer = this as BufferBuilder
        buffer.color(argb shr 16 and 0xFF, argb shr 8 and 0xFF, argb and 0xFF, argb ushr 24)
        buffer.nextVertex()
        return buffer
    }
}
*///?}
