package org.polyfrost.polyhitbox.test

//? if >=26.2 {
import net.minecraft.client.renderer.SubmitNodeCollector
import net.minecraft.client.renderer.state.level.CameraRenderState
//?}
//? if >1.8.9 {
import net.minecraft.SharedConstants
import net.minecraft.core.BlockPos
import net.minecraft.server.Bootstrap
import net.minecraft.world.level.EmptyBlockGetter
import net.minecraft.world.level.block.Block
import net.minecraft.world.level.block.Blocks
//?}
import org.junit.jupiter.api.Assertions.assertArrayEquals
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.polyfrost.polyhitbox.render.BlockBoundsCache
//? if >1.8.9
import org.polyfrost.polyhitbox.render.HitboxRenderer
//? if >=26.2
import java.lang.reflect.Proxy
import org.polyfrost.polyhitbox.render.sweepHitsBlock

class PullSweepTest {
    private val boxMin = doubleArrayOf(-0.3, -1.6, 10.0)
    private val boxMax = doubleArrayOf(0.3, 0.2, 10.6)
    private val minScale = 8.5 / 10.6

    private fun hits(minX: Double, minY: Double, minZ: Double, maxX: Double, maxY: Double, maxZ: Double) =
        sweepHitsBlock(doubleArrayOf(minX, minY, minZ), doubleArrayOf(maxX, maxY, maxZ), boxMin, boxMax, minScale)

    @Test
    fun `wall the entity hugs is in the pulled path`() {
        assertTrue(hits(-0.5, -1.6, 9.0, 0.5, -0.6, 10.0))
    }

    @Test
    fun `thin pane just in front is in the pulled path`() {
        assertTrue(hits(-0.5, -1.0, 9.6, 0.5, 0.0, 9.7))
    }

    @Test
    fun `floor the entity stands on is not in the way`() {
        assertFalse(hits(-0.5, -2.6, 9.0, 0.5, -1.6, 11.0))
    }

    @Test
    fun `block behind the hitbox is not in the way`() {
        assertFalse(hits(-0.5, -1.6, 10.6, 0.5, -0.6, 11.6))
    }

    @Test
    fun `block in front but past the pull is not in the way`() {
        assertFalse(hits(-0.5, -1.6, 7.0, 0.5, -0.6, 8.0))
    }

    @Test
    fun `only the stair step between the camera and the entity is in the way`() {
        assertFalse(hits(-0.5, -2.1, 10.0, 0.5, -1.6, 11.0), "lower step")
        assertFalse(hits(-0.5, -1.6, 10.6, 0.5, -1.1, 11.1), "upper step behind")
        assertTrue(hits(-0.5, -1.6, 9.5, 0.5, -1.1, 10.0), "upper step in front")
    }

    @Test
    fun `a corner block only covers the part of the line behind it`() {
        val block = Pair(doubleArrayOf(-0.5, -1.6, 9.0), doubleArrayOf(0.5, -1.1, 9.9))
        fun edgeHit(y0: Double, y1: Double) =
            sweepHitsBlock(block.first, block.second, doubleArrayOf(0.3, y0, 10.0), doubleArrayOf(0.3, y1, 10.0), minScale)
        assertTrue(edgeHit(-1.6, -1.475))
        assertFalse(edgeHit(-0.5, -0.375))
        assertFalse(edgeHit(0.0, 0.125))
    }

    @Test
    fun `furnace the entity stands on is not in the way but one in front is`() {
        assertFalse(hits(-0.5, -2.6, 9.8, 0.5, -1.6, 10.8))
        assertTrue(hits(-0.5, -1.6, 8.9, 0.5, -0.6, 9.9))
    }

    @Test
    fun `wall an arrow is stuck in stays in the way`() {
        assertTrue(hits(-0.5, -1.0, 10.4, 0.5, 0.0, 11.4))
    }

    //? if >1.8.9 {
    @Test
    fun `blocks that hide an entity are swept by their real shape`() {
        SharedConstants.tryDetectVersion()
        Bootstrap.bootStrap()
        fun boxes(block: Block) = HitboxRenderer.blockBoxes(EmptyBlockGetter.INSTANCE, BlockPos.ZERO, block.defaultBlockState())
        val full = doubleArrayOf(0.0, 0.0, 0.0, 1.0, 1.0, 1.0)
        for (block in listOf(Blocks.STONE, Blocks.GLASS, Blocks.OAK_LEAVES, Blocks.FURNACE, Blocks.LAVA, Blocks.POWDER_SNOW, Blocks.COBWEB, Blocks.OAK_SIGN, Blocks.SHULKER_BOX)) {
            assertArrayEquals(full, boxes(block), "$block")
        }
        for (block in listOf(Blocks.AIR, Blocks.WATER, Blocks.SHORT_GRASS, Blocks.TALL_GRASS, Blocks.POPPY, Blocks.TORCH, Blocks.VINE)) {
            assertEquals(0, boxes(block).size, "$block")
        }
        assertEquals(2 * 6, boxes(Blocks.OAK_STAIRS).size)
        assertArrayEquals(doubleArrayOf(0.0, 0.0, 0.0, 1.0, 0.5, 1.0), boxes(Blocks.STONE_SLAB))
        assertTrue(boxes(Blocks.CHEST)[3] < 1.0)
    }
    //?}

    @Test
    fun `block off to the side is not in the way`() {
        assertFalse(hits(2.0, -1.6, 9.0, 3.0, -0.6, 10.0))
    }

    @Test
    fun `block cache keeps every entry through growth and forgets them on clear`() {
        val cache = BlockBoundsCache()
        val positions = (-20..20).flatMap { x -> (-3..3).flatMap { y -> (-20..20).map { z -> Triple(x, y * 600, z) } } }
        for ((x, y, z) in positions) cache.put(BlockBoundsCache.pack(x, y, z), doubleArrayOf(x.toDouble(), y.toDouble(), z.toDouble(), 0.0, 0.0, 0.0))
        for ((x, y, z) in positions) {
            assertArrayEquals(doubleArrayOf(x.toDouble(), y.toDouble(), z.toDouble(), 0.0, 0.0, 0.0), cache.get(BlockBoundsCache.pack(x, y, z)))
        }
        assertNull(cache.get(BlockBoundsCache.pack(21, 0, 0)))
        cache.clear()
        for ((x, y, z) in positions) assertNull(cache.get(BlockBoundsCache.pack(x, y, z)))
        for ((x, y, z) in positions) cache.put(BlockBoundsCache.pack(x, y, z), doubleArrayOf(0.0, 0.0, 0.0, x.toDouble(), y.toDouble(), z.toDouble()))
        for ((x, y, z) in positions) {
            assertArrayEquals(doubleArrayOf(0.0, 0.0, 0.0, x.toDouble(), y.toDouble(), z.toDouble()), cache.get(BlockBoundsCache.pack(x, y, z)))
        }
    }

    //? if >=26.2 {
    @Test
    fun `cached blocks survive frames until blocks change`() {
        val cache = HitboxRenderer::class.java.getDeclaredField("blockCache").apply { isAccessible = true }.get(null) as BlockBoundsCache
        val key = BlockBoundsCache.pack(1, 2, 3)
        HitboxRenderer.refreshBlockCache()
        cache.put(key, DoubleArray(6))
        val collector = Proxy.newProxyInstance(SubmitNodeCollector::class.java.classLoader, arrayOf(SubmitNodeCollector::class.java)) { _, method, _ ->
            error("Unexpected ${method.name}")
        } as SubmitNodeCollector
        HitboxRenderer.submitHitboxes(CameraRenderState(), collector)
        assertNotNull(cache.get(key))
        HitboxRenderer.onBlocksChanged()
        HitboxRenderer.submitHitboxes(CameraRenderState(), collector)
        assertNull(cache.get(key))
    }
    //?}

    @Test
    fun `packed block keys stay distinct across the whole packable range`() {
        val horizontal = listOf(-(1 shl 25), -(1 shl 25) + 1, -(1 shl 24), -1025, -1024, -1, 0, 1, 1023, 1024, 1 shl 24, (1 shl 25) - 1)
        val vertical = listOf(-2048, -2047, -1, 0, 1, 2047)
        val positions = horizontal.flatMap { x -> vertical.flatMap { y -> horizontal.map { z -> Triple(x, y, z) } } }
        for ((x, y, z) in positions) assertTrue(BlockBoundsCache.packable(x, y, z))
        assertEquals(positions.size, positions.map { (x, y, z) -> BlockBoundsCache.pack(x, y, z) }.toSet().size)

        val cache = BlockBoundsCache()
        for ((x, y, z) in positions) cache.put(BlockBoundsCache.pack(x, y, z), doubleArrayOf(x.toDouble(), y.toDouble(), z.toDouble(), 1.0, 1.0, 1.0))
        for ((x, y, z) in positions) {
            assertArrayEquals(doubleArrayOf(x.toDouble(), y.toDouble(), z.toDouble(), 1.0, 1.0, 1.0), cache.get(BlockBoundsCache.pack(x, y, z)))
        }

        assertFalse(BlockBoundsCache.packable(1 shl 25, 0, 0))
        assertFalse(BlockBoundsCache.packable(-(1 shl 25) - 1, 0, 0))
        assertFalse(BlockBoundsCache.packable(0, 0, 1 shl 25))
        assertFalse(BlockBoundsCache.packable(0, 0, -(1 shl 25) - 1))
        assertFalse(BlockBoundsCache.packable(0, 2048, 0))
        assertFalse(BlockBoundsCache.packable(0, -2049, 0))
    }
}
