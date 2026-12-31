package org.polyfrost.polyhitbox

import net.fabricmc.api.ClientModInitializer
//? if >1.8.9 {
import org.polyfrost.oneconfig.api.event.v1.EventManager
import org.polyfrost.oneconfig.api.event.v1.events.TickEvent
//?}
import org.polyfrost.oneconfig.api.ui.v1.keybind.KeybindManager
import org.polyfrost.polyhitbox.config.ModConfig

object PolyHitboxClient : ClientModInitializer {

    override fun onInitializeClient() {
        ModConfig.preload()
        KeybindManager.register(ModConfig.toggleKeybind)
        //? if >1.8.9
        EventManager.register(TickEvent.End::class.java, Runnable(ModConfig::updateReducedDebugInfo))
    }
}
