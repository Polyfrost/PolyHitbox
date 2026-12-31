package org.polyfrost.polyhitbox.config

import net.minecraft.client.player.LocalPlayer
import net.minecraft.world.entity.Entity
import net.minecraft.world.entity.ExperienceOrb
import net.minecraft.world.entity.Mob
//? if >1.8.9
import net.minecraft.world.entity.boss.enderdragon.EndCrystal
import net.minecraft.world.entity.decoration.ArmorStand
import net.minecraft.world.entity.decoration.HangingEntity
import net.minecraft.world.entity.item.ItemEntity
import net.minecraft.world.entity.monster.Enemy
import net.minecraft.world.entity.player.Player
import net.minecraft.world.entity.projectile.Projectile
//? if >=1.21.11 {
import net.minecraft.world.entity.projectile.arrow.AbstractArrow
import net.minecraft.world.entity.projectile.hurtingprojectile.Fireball
import net.minecraft.world.entity.projectile.hurtingprojectile.WitherSkull
import net.minecraft.world.entity.projectile.hurtingprojectile.windcharge.AbstractWindCharge
import net.minecraft.world.entity.projectile.throwableitemprojectile.Snowball
import net.minecraft.world.entity.projectile.throwableitemprojectile.ThrownEgg
import net.minecraft.world.entity.projectile.throwableitemprojectile.ThrownEnderpearl
//?} else {
/*import net.minecraft.world.entity.projectile.AbstractArrow
import net.minecraft.world.entity.projectile.Fireball
import net.minecraft.world.entity.projectile.WitherSkull
import net.minecraft.world.entity.projectile.Snowball
import net.minecraft.world.entity.projectile.ThrownEgg
import net.minecraft.world.entity.projectile.ThrownEnderpearl
*///?}
//? if >1.8.9 && <1.21.11
//import net.minecraft.world.entity.projectile.windcharge.AbstractWindCharge
import java.util.concurrent.ConcurrentHashMap

private const val HIGH = 0
private const val MID = 1
private const val LOW = 2

private const val ALWAYS = 0
private const val TOGGLED = 1
private const val NEVER = 3

enum class HitboxCategory(
    val displayName: String,
    val condition: (Entity) -> Boolean,
    val priority: Int = MID,
    var config: HitboxConfig = HitboxConfig(),
) {
    DEFAULT("polyhitbox.config.category.default"), { true }, LOW),
    PLAYER("polyhitbox.config.category.player"), { it is Player }),
    SELF("polyhitbox.config.category.self"), { it is LocalPlayer }, HIGH),
    MOB("polyhitbox.config.category.mob"), { it is Mob }),
    MONSTER("polyhitbox.config.category.monster"), { it is Enemy }, HIGH),
    PROJECTILE("polyhitbox.config.category.projectile"), { it is Projectile }),
    ARROW("polyhitbox.config.category.arrow"), { it is AbstractArrow }, HIGH),
    FIREBALL("polyhitbox.config.category.fireball"), { it is Fireball }, HIGH),
    WITHER_SKULL("polyhitbox.config.category.wither_skull"), { it is WitherSkull }, HIGH),
    ENDER_PEARL("polyhitbox.config.category.ender_pearl"), { it is ThrownEnderpearl }, HIGH),
    SNOWBALL_EGG("polyhitbox.config.category.snowball_egg"), { it is Snowball || it is ThrownEgg }, HIGH),

    //? if >1.8.9 {
    WIND_CHARGE("polyhitbox.config.category.wind_charge"), { it is AbstractWindCharge }, HIGH),

    //?} else
    //WIND_CHARGE("polyhitbox.config.category.wind_charge"), { false }),
    FRAMES("polyhitbox.config.category.frames"), { it is HangingEntity }),
    ARMOR_STAND("polyhitbox.config.category.armor_stand"), { it is ArmorStand }),
    ITEM("polyhitbox.config.category.item"), { it is ItemEntity }),

    //? if >1.8.9 {
    END_CRYSTAL("polyhitbox.config.category.end_crystal"), { it is EndCrystal }),

    //?} else
    //END_CRYSTAL("polyhitbox.config.category.end_crystal"), { false }),
    XP("polyhitbox.config.category.xp"), { it is ExperienceOrb });

    companion object {
        private val all: Array<HitboxCategory> = entries.toTypedArray()

        private val sortedByPriority: Array<HitboxCategory> =
            (entries - DEFAULT).sortedBy { it.priority }.toTypedArray()

        private val byClass = ConcurrentHashMap<Class<*>, HitboxCategory>()

        fun match(entity: Entity): HitboxConfig {
            val type = entity.javaClass
            var category = byClass[type]
            if (category == null) {
                category = resolve(entity)
                byClass[type] = category
            }
            return category.config
        }

        private fun resolve(entity: Entity): HitboxCategory {
            for (category in sortedByPriority) {
                if (category.condition(entity)) return category
            }
            return DEFAULT
        }

        // Pearls, snowballs, eggs and wind charges inherit Projectile settings so a Projectile override still covers them
        fun inheritsProjectile(cfg: HitboxConfig): Boolean =
            cfg === ENDER_PEARL.config || cfg === SNOWBALL_EGG.config || cfg === WIND_CHARGE.config

        fun effective(matched: HitboxConfig): HitboxConfig = when {
            matched.override -> matched
            PROJECTILE.config.override && inheritsProjectile(matched) -> PROJECTILE.config
            else -> DEFAULT.config
        }

        fun anyHolding(): Boolean {
            for (category in all) if (effective(category.config).showCondition == HitboxConfig.HOLDING) return true
            return false
        }

        fun anythingVisible(holding: Boolean): Boolean {
            for (category in all) {
                val cfg = effective(category.config)
                when (cfg.showCondition) {
                    ALWAYS -> if (ModConfig.hideAll) continue
                    TOGGLED -> if (!ModConfig.toggled) continue
                    NEVER -> continue
                    HitboxConfig.HOLDING -> if (!holding) continue
                }
                if (!cfg.showSide && !cfg.showOutline && !cfg.showEyeHeight && !cfg.showViewRay) continue
                return true
            }
            return false
        }

        fun resolveColors() {
            for (category in all) category.config.resolveColors()
        }
    }
}
