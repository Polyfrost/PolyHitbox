plugins {
    id("org.polyfrost.mod")
    kotlin("jvm")
    kotlin("plugin.compose")
}

polyfrost {
    fabricApi = false
    oneconfig()
    api()
}

dependencies {
    modCompileOnly("com.terraformersmc:modmenu:${polyfrost.prop("deps.modmenu")}") { isTransitive = false }
    polyfrost.propOrNull("deps.iris")?.let { modCompileOnly("maven.modrinth:iris:$it") { isTransitive = false } }
    polyfrost.propOrNull("deps.cera")?.let { modCompileOnly("maven.modrinth:cera:$it") { isTransitive = false } }
}
