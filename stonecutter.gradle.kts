plugins {
    id("dev.kikugie.stonecutter")
    id("org.polyfrost.mod.root")
}

stonecutter active "26.4-fabric" /* [SC] DO NOT EDIT */

polyfrost {
    replacements {
        legacyNames()
        classTweakerNamed()
    }
    format { ratchetFrom = "origin/main" }
}

stonecutter parameters {
    replacements {
        string(eval(current.version, "= 1.8.9")) {
            replace(
                "import com.mojang.blaze3d.vertex.VertexConsumer",
                "import com.mojang.blaze3d.vertex.BufferBuilder as VertexConsumer",
            )
            replace(
                "net.minecraft.util.Mth",
                "org.polyfrost.polyhitbox.legacy.Mth",
            )
            replace(
                "net.minecraft.world.entity.projectile.Fireball",
                "org.polyfrost.polyhitbox.legacy.Fireball",
            )
        }
    }
}
