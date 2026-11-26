package org.polyfrost.polyhitbox.render

//? if >1.8.9 {
import net.minecraft.core.registries.BuiltInRegistries
import net.minecraft.world.item.Item
//?} else {
/*import net.minecraft.item.Item
*///?}
import net.minecraft.world.entity.player.Player
import org.polyfrost.polyhitbox.config.ModConfig

// Runs every frame, so matches are cached per held Item and the registry is only hit when the item changes
object HeldItems {
    private var source: List<String>? = null
    private var ids: Set<String> = emptySet()
    private val main = Slot()
    //? if >1.8.9 {
    private val off = Slot()
    //?}
    private var lastHeldAt = 0L

    private class Slot {
        var item: Item? = null
        var match = false

        fun matches(item: Item?, ids: Set<String>): Boolean {
            if (item === this.item) return match
            this.item = item
            match = item != null && key(item) in ids
            return match
        }
    }

    fun normalize(id: String): String {
        val s = id.trim().lowercase()
        return if (s.isEmpty() || ':' in s) s else "minecraft:$s"
    }

    fun active(player: Player): Boolean {
        val list = ModConfig.holdingItems
        if (list !== source) {
            source = list
            ids = list.map(::normalize).filter { it.isNotEmpty() }.toSet()
            main.item = null
            main.match = false
            //? if >1.8.9 {
            off.item = null
            off.match = false
            //?}
        }
        if (ids.isEmpty()) return false
        val keep = ModConfig.keepShowingFor
        if (held(player)) {
            if (keep > 0f) lastHeldAt = System.currentTimeMillis()
            return true
        }
        return keep > 0f && lastHeldAt > 0 && System.currentTimeMillis() - lastHeldAt <= (keep * 1000f).toLong()
    }

    private fun held(player: Player): Boolean {
        //? if >1.8.9 {
        if (main.matches(player.mainHandItem.item, ids)) return true
        return ModConfig.includeOffhand && off.matches(player.offhandItem.item, ids)
        //?} else {
        /*return main.matches(player.itemInHand?.item, ids)
        *///?}
    }

    //? if >1.8.9 {
    private fun key(item: Item): String = BuiltInRegistries.ITEM.getKey(item).toString()
    //?} else {
    /*private fun key(item: Item): String = Item.REGISTRY.getKey(item)?.toString() ?: ""
    *///?}
}
