package org.polyfrost.polyhitbox.render

import org.polyfrost.polyhitbox.config.HitboxConfig
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min

internal class FlatShape {
    var n = 0
        private set
    var x = DoubleArray(CAPACITY)
        private set
    var y = DoubleArray(CAPACITY)
        private set

    private var nextX = DoubleArray(CAPACITY)
    private var nextY = DoubleArray(CAPACITY)

    private var points = 0
    private val px = DoubleArray(CAPACITY)
    private val py = DoubleArray(CAPACITY)

    var chordStart = 0.0
        private set
    var chordEnd = 0.0
        private set

    fun clear() {
        points = 0
        n = 0
    }

    fun add(pointX: Double, pointY: Double) {
        var i = points++
        while (i > 0 && (px[i - 1] > pointX || px[i - 1] == pointX && py[i - 1] > pointY)) {
            px[i] = px[i - 1]
            py[i] = py[i - 1]
            i--
        }
        px[i] = pointX
        py[i] = pointY
    }

    fun addBox(right: DoubleArray, down: DoubleArray, depth: DoubleArray, near: Double): Double {
        var closest = Double.NaN
        for (i in depth.indices) {
            if (depth[i] < near) continue
            add(right[i] / depth[i], down[i] / depth[i])
            closest = if (closest.isNaN()) depth[i] else min(closest, depth[i])
            for (j in depth.indices) {
                if (depth[j] >= near) continue
                val t = (near - depth[i]) / (depth[j] - depth[i])
                add((right[i] + (right[j] - right[i]) * t) / near, (down[i] + (down[j] - down[i]) * t) / near)
                closest = near
            }
        }
        return closest
    }

    fun build(shape: Int, tolerance: Double, edgeX: Double = Double.POSITIVE_INFINITY, edgeY: Double = Double.POSITIVE_INFINITY): Boolean {
        hull()
        dedupe(tolerance)
        if (n < 3) return false
        if (shape == HitboxConfig.FLAT_EXACT) return true
        var minX = x[0]
        var minY = y[0]
        var maxX = x[0]
        var maxY = y[0]
        for (i in 1 until n) {
            minX = min(minX, x[i])
            minY = min(minY, y[i])
            maxX = max(maxX, x[i])
            maxY = max(maxY, y[i])
        }
        if (shape == HitboxConfig.FLAT_SURROUNDING) {
            minX = max(minX, -edgeX)
            maxX = min(maxX, edgeX)
            minY = max(minY, -edgeY)
            maxY = min(maxY, edgeY)
            if (minX >= maxX || minY >= maxY) return false
            val longer = max(maxX - minX, maxY - minY)
            val halfX = min((maxX - minX + longer) / 4, edgeX)
            val halfY = min((maxY - minY + longer) / 4, edgeY)
            val middleX = ((minX + maxX) / 2).coerceIn(halfX - edgeX, edgeX - halfX)
            val middleY = ((minY + maxY) / 2).coerceIn(halfY - edgeY, edgeY - halfY)
            minX = middleX - halfX
            maxX = middleX + halfX
            minY = middleY - halfY
            maxY = middleY + halfY
        }
        n = 4
        x[0] = minX
        y[0] = minY
        x[1] = maxX
        y[1] = minY
        x[2] = maxX
        y[2] = maxY
        x[3] = minX
        y[3] = maxY
        return true
    }

    private fun hull() {
        n = 0
        for (pass in 0..1) {
            val start = n
            for (k in 0 until points) {
                val i = if (pass == 0) k else points - 1 - k
                while (n >= start + 2 && (x[n - 1] - x[n - 2]) * (py[i] - y[n - 2]) - (y[n - 1] - y[n - 2]) * (px[i] - x[n - 2]) <= 0.0) n--
                x[n] = px[i]
                y[n++] = py[i]
            }
            n = max(n - 1, 0)
        }
    }

    private fun dedupe(tolerance: Double) {
        var kept = 0
        for (i in 0 until n) {
            if (kept > 0 && hypot(x[i] - x[kept - 1], y[i] - y[kept - 1]) <= tolerance) continue
            x[kept] = x[i]
            y[kept++] = y[i]
        }
        while (kept > 1 && hypot(x[kept - 1] - x[0], y[kept - 1] - y[0]) <= tolerance) kept--
        n = kept
    }

    fun clip(a: Double, b: Double, c: Double) {
        var kept = 0
        for (i in 0 until n) {
            val j = (i + 1) % n
            val from = a * x[i] + b * y[i] + c
            val to = a * x[j] + b * y[j] + c
            if (from >= 0.0) {
                nextX[kept] = x[i]
                nextY[kept++] = y[i]
            }
            if (from >= 0.0 != to >= 0.0) {
                val t = from / (from - to)
                nextX[kept] = x[i] + (x[j] - x[i]) * t
                nextY[kept++] = y[i] + (y[j] - y[i]) * t
            }
        }
        n = kept
        x = nextX.also { nextX = x }
        y = nextY.also { nextY = y }
        dedupe(0.0)
    }

    fun chord(atY: Double): Boolean {
        chordStart = Double.MAX_VALUE
        chordEnd = -Double.MAX_VALUE
        for (i in 0 until n) {
            val j = (i + 1) % n
            if (y[i] <= atY == y[j] <= atY) continue
            val at = x[i] + (x[j] - x[i]) * (atY - y[i]) / (y[j] - y[i])
            chordStart = min(chordStart, at)
            chordEnd = max(chordEnd, at)
        }
        return chordEnd > chordStart
    }

    companion object {
        private const val CAPACITY = 64
    }
}

internal inline fun linePieces(mode: Int, length: Double, dash: Double, draw: (Double, Double) -> Unit) {
    val piece = when (mode) {
        HitboxConfig.DASHED -> dash
        HitboxConfig.CORNERS -> length * 0.25
        else -> length
    }
    val step = when (mode) {
        HitboxConfig.DASHED -> dash * 2.0
        HitboxConfig.CORNERS -> length * 0.75
        else -> length
    }
    var start = 0.0
    while (start < length) {
        draw(start, min(start + piece, length))
        start += step
    }
}
