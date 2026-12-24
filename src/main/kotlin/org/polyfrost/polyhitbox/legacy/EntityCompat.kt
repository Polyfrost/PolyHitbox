package org.polyfrost.polyhitbox.legacy

//? if = 1.8.9 {
/*import net.minecraft.world.entity.Entity

interface EntityCompat {
    fun hasIndirectPassenger(passenger: Entity): Boolean {
        var rider = (this as Entity).rider
        while (rider != null) {
            if (rider === passenger) return true
            rider = rider.rider
        }
        return false
    }
}
*///?}
