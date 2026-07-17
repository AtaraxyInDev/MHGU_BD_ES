package com.ghstudios.android.features.weapons.list

import com.ghstudios.android.data.classes.Weapon
import com.ghstudios.android.data.classes.ElementStatus

enum class SortOption {
    DEFAULT,
    ATTACK_DESC,
    ATTACK_ASC,
    AFFINITY_DESC,
    AFFINITY_ASC,
    ELEMENT_DESC
}

enum class BowCoatingOption {
    NONE,
    POWER_1,
    POWER_2,
    ELEMENT_1,
    ELEMENT_2,
    CRANGE,
    POISON,
    PARALYSIS,
    SLEEP,
    EXHAUST,
    BLAST
}

data class WeaponFilterCriteria(
    val sortBy: SortOption = SortOption.DEFAULT,
    val element: ElementStatus = ElementStatus.NONE,
    val minSlots: Int = 0,
    val minSharpnessColorIndex: Int? = null,
    val requiredCoating: BowCoatingOption = BowCoatingOption.NONE,
    val maxRecoil: String? = null,
    val minReloadSpeed: String? = null,
    // Bow: required charge shot types (any match = arco incluido)
    val requiredChargeShotTypes: Set<String> = emptySet(),
    // LBG: tipos de municion con disparo rapido requeridos
    val requiredRapidFireAmmo: Set<String> = emptySet(),
    // HBG: tipos de municion con disparo agachado requeridos
    val requiredSiegeAmmo: Set<String> = emptySet()
) {
    fun isEmpty(): Boolean {
        return sortBy == SortOption.DEFAULT &&
                element == ElementStatus.NONE &&
                minSlots == 0 &&
                minSharpnessColorIndex == null &&
                requiredCoating == BowCoatingOption.NONE &&
                maxRecoil == null &&
                minReloadSpeed == null &&
                requiredChargeShotTypes.isEmpty() &&
                requiredRapidFireAmmo.isEmpty() &&
                requiredSiegeAmmo.isEmpty()
    }
}

// Effective Damage Calculation Helper
object EffectiveDamageHelper {
    // Sharpness multipliers for Raw/Physical: 0=Red, 1=Orange, 2=Yellow, 3=Green, 4=Blue, 5=White, 6=Purple
    private val rawMultipliers = doubleArrayOf(0.50, 0.75, 1.00, 1.05, 1.20, 1.32, 1.39)
    // Sharpness multipliers for Element
    private val elemMultipliers = doubleArrayOf(0.25, 0.50, 0.75, 1.00, 1.0625, 1.125, 1.20)

    @JvmStatic
    fun getMaxSharpnessIndex(weapon: Weapon): Int {
        val s1 = weapon.sharpness1 ?: return -1
        return s1.indexOfLast { it > 0 }
    }

    @JvmStatic
    fun getRawMultiplier(sharpnessIndex: Int): Double {
        if (sharpnessIndex in 0..6) {
            return rawMultipliers[sharpnessIndex]
        }
        return 1.0
    }

    @JvmStatic
    fun getElementMultiplier(sharpnessIndex: Int): Double {
        if (sharpnessIndex in 0..6) {
            return elemMultipliers[sharpnessIndex]
        }
        return 1.0
    }

    // Returns the calculated Effective Raw, Element, and Total
    @JvmStatic
    fun calculate(weapon: Weapon): EffectiveDamageResult {
        val isMelee = weapon.wtype != Weapon.BOW && 
                      weapon.wtype != Weapon.LIGHT_BOWGUN && 
                      weapon.wtype != Weapon.HEAVY_BOWGUN

        val sharpnessIndex = if (isMelee) getMaxSharpnessIndex(weapon) else -1
        val rawMult = getRawMultiplier(sharpnessIndex)
        val elemMult = getElementMultiplier(sharpnessIndex)

        val affinityVal = try {
            weapon.affinity?.toIntOrNull() ?: 0
        } catch (e: Exception) {
            0
        }

        // Raw Efectivo = Attack * (1 + (Affinity/100 * 0.25)) * rawMult
        val rawEff = weapon.attack.toDouble() * (1.0 + (affinityVal.toDouble() / 100.0 * 0.25)) * rawMult

        // Element Efectivo = ElementAttack * elemMult
        val elemEff = (weapon.elementAttack.toDouble() * elemMult) + (weapon.element2Attack.toDouble() * elemMult)

        return EffectiveDamageResult(
            rawEff = rawEff,
            elemEff = elemEff,
            total = rawEff + elemEff,
            sharpnessIndex = sharpnessIndex,
            rawMult = rawMult,
            elemMult = elemMult,
            affinityBonus = weapon.attack.toDouble() * (affinityVal.toDouble() / 100.0 * 0.25) * rawMult
        )
    }
}

data class EffectiveDamageResult(
    val rawEff: Double,
    val elemEff: Double,
    val total: Double,
    val sharpnessIndex: Int,
    val rawMult: Double,
    val elemMult: Double,
    val affinityBonus: Double
)
