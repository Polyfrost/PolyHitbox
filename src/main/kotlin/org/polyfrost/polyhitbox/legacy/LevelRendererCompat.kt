package org.polyfrost.polyhitbox.legacy

//? if = 1.8.9 {
/*import net.minecraft.client.Minecraft
import net.minecraft.core.BlockPos

interface LevelRendererCompat {
    // 1.8.9 only skips entities in unloaded chunks, and Argentum replaces the chunk storage
    fun isSectionCompiled(pos: BlockPos): Boolean {
        val level = Minecraft.getInstance().level
        return level != null && level.isChunkLoaded(pos)
    }
}
*///?}
