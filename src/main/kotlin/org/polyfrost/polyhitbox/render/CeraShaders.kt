package org.polyfrost.polyhitbox.render

//? if = 1.8.9 {
/*import dev.rdh.cera.api.render.shaders.ShaderPack
import net.fabricmc.loader.api.FabricLoader

internal object CeraShaders {
    private val available = FabricLoader.getInstance().isModLoaded("cera") &&
        runCatching {
            Class.forName("dev.rdh.cera.api.render.shaders.ShaderPack", false, CeraShaders::class.java.classLoader)
        }.isSuccess

    fun shadowPass() = available && ShaderPack.isShadowPass()

    fun beginOutline() {
        if (available) ShaderPack.beginOutline()
    }

    fun endOutline() {
        if (available) ShaderPack.endOutline()
    }

    fun prepareFill() {
        if (available) ShaderPack.prepareEntityFill()
    }
}
*///?}
