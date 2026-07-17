package com.ghstudios.android.features.weapons.list

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.MutableLiveData
import com.ghstudios.android.components.WeaponListEntry
import com.ghstudios.android.data.DataManager
import com.ghstudios.android.data.classes.Weapon
import com.ghstudios.android.data.classes.ElementStatus
import java.util.ArrayList

/**
 * An immutable class used to represent the WeaponListViewModel's state.
 * Kotlin classes implement equals()
 */
private data class ViewModelState(
    val weaponType: String?,
    val filterFinal: Boolean,
    val filterCriteria: WeaponFilterCriteria = WeaponFilterCriteria(),
    val showEffectiveDamage: Boolean = false
)

/**
 * A viewmodel that stores state data for the WeaponListFragment
 */
class WeaponListViewModel(app: Application) : AndroidViewModel(app) {
    private val dataManager = DataManager.get()
    private val executor = java.util.concurrent.Executors.newSingleThreadExecutor()

    /**
     * Private variable that stores the internal state of the view model.
     * If a new state is not equal to this, data needs to be reloaded.
     */
    private var currentState = ViewModelState(null, false)

    /**
     * Returns the currently selected weapon type
     */
    val weaponType get() = currentState.weaponType

    /**
     * LiveData that contains the list of weapon entries.
     * Updates when the list of weapon entries changes
     */
    val weaponListData = MutableLiveData<List<WeaponListEntry>>()

    /**
     * Collapsed UI groups. Used to restore collapsed weapons on configuration change
     */
    var collapsedGroups: List<Int>? = null

    /**
     * Sets whether the weapon list should only contain final upgrades or not.
     * The livedata is immediately updated when changing this value
     */
    var filterFinal: Boolean
        get() = currentState.filterFinal
        set(value) {
            setState(currentState.copy(filterFinal = value))
        }

    var filterCriteria: WeaponFilterCriteria
        get() = currentState.filterCriteria
        set(value) {
            setState(currentState.copy(filterCriteria = value))
        }

    var showEffectiveDamage: Boolean
        get() = currentState.showEffectiveDamage
        set(value) {
            setState(currentState.copy(showEffectiveDamage = value))
        }

    /**
     * Sets the weapon type and begins loading.
     * Once weapon type is set, update the filterFinal property to update the list.
     */
    fun loadWeaponType(weaponType: String) {
        val newState = currentState.copy(weaponType = weaponType)
        setState(newState)
    }

    private fun setState(newState: ViewModelState) {
        if (this.currentState == newState) {
            return // nothing changed
        }

        this.currentState = newState

        val weaponType = newState.weaponType
        if (weaponType == null || weaponType == "") {
            return // nothing to load
        }

        executor.submit {
            var list = when (newState.filterFinal) {
                true -> dataManager.queryWeaponTreeArrayFinal(weaponType)
                false -> dataManager.queryWeaponTreeArray(weaponType)
            }

            // Apply filter criteria if not empty
            val criteria = newState.filterCriteria
            if (!criteria.isEmpty()) {
                val filteredList = ArrayList<WeaponListEntry>()
                for (entry in list) {
                    val weapon = entry.weapon ?: continue

                    // Filter by Element
                    if (criteria.element != ElementStatus.NONE) {
                        if (weapon.elementEnum != criteria.element && weapon.element2Enum != criteria.element) {
                            continue
                        }
                    }

                    // Filter by Slots
                    if (weapon.numSlots < criteria.minSlots) {
                        continue
                    }

                    // Filter by Sharpness (Melee only)
                    if (criteria.minSharpnessColorIndex != null) {
                        val maxSharpnessIdx = EffectiveDamageHelper.getMaxSharpnessIndex(weapon)
                        if (maxSharpnessIdx < criteria.minSharpnessColorIndex) {
                            continue
                        }
                    }

                    // Filter by Bow Coating (Bow only)
                    if (criteria.requiredCoating != BowCoatingOption.NONE) {
                        val coatings = weapon.coatings
                        if (coatings == null) {
                            continue
                        }
                        val hasCoating = when (criteria.requiredCoating) {
                            BowCoatingOption.POWER_1 -> coatings.power1
                            BowCoatingOption.POWER_2 -> coatings.power2
                            BowCoatingOption.ELEMENT_1 -> coatings.elem1
                            BowCoatingOption.ELEMENT_2 -> coatings.elem2
                            BowCoatingOption.CRANGE -> coatings.crange
                            BowCoatingOption.POISON -> coatings.poison
                            BowCoatingOption.PARALYSIS -> coatings.para
                            BowCoatingOption.SLEEP -> coatings.sleep
                            BowCoatingOption.EXHAUST -> coatings.exhaust
                            BowCoatingOption.BLAST -> coatings.blast
                            else -> false
                        }
                        if (!hasCoating) {
                            continue
                        }
                    }

                    // Filter by Recoil (Bowgun only)
                    if (criteria.maxRecoil != null) {
                        val recoil = weapon.recoil ?: ""
                        if (!recoil.contains(criteria.maxRecoil, ignoreCase = true)) {
                            continue
                        }
                    }

                    // Filter by Reload Speed (Bowgun only)
                    if (criteria.minReloadSpeed != null) {
                        val reload = weapon.reloadSpeed ?: ""
                        if (!reload.contains(criteria.minReloadSpeed, ignoreCase = true)) {
                            continue
                        }
                    }

                    // Filter by Bow Charge Shot Types (Bow only)
                    // DB format: "Rapid 1|Pierce 2|Spread 3|Para 4*"
                    // name = first word of each |-separated entry (after stripping *)
                    if (criteria.requiredChargeShotTypes.isNotEmpty() && weapon.wtype == Weapon.BOW) {
                        val weaponShotTypes = weapon.charges.map { it.name }.toSet()
                        val hasAllRequired = criteria.requiredChargeShotTypes.all { required ->
                            weaponShotTypes.contains(required)
                        }
                        if (!hasAllRequired) {
                            continue
                        }
                    }

                    // Filter by LBG Rapid Fire ammo types
                    // DB format: "Normal S Lv2:3:80:0*Pierce S Lv2:3:70:1"
                    // Extract name = everything before first ':'
                    if (criteria.requiredRapidFireAmmo.isNotEmpty() && weapon.wtype == Weapon.LIGHT_BOWGUN) {
                        val rapidFireStr = weapon.rapidFire ?: ""
                        val ammoNames = rapidFireStr.split("*")
                            .map { it.substringBefore(":").trim() }
                            .toSet()
                        val hasAll = criteria.requiredRapidFireAmmo.all { required ->
                            ammoNames.contains(required)
                        }
                        if (!hasAll) {
                            continue
                        }
                    }

                    // Filter by HBG Siege (crouching fire) ammo types
                    // DB format: "Pierce S Lv1:12*Slicing S Lv1:5"
                    // Extract name = everything before first ':'
                    if (criteria.requiredSiegeAmmo.isNotEmpty() && weapon.wtype == Weapon.HEAVY_BOWGUN) {
                        val siegeStr = weapon.rapidFire ?: ""
                        val ammoNames = siegeStr.split("*")
                            .map { it.substringBefore(":").trim() }
                            .toSet()
                        val hasAll = criteria.requiredSiegeAmmo.all { required ->
                            ammoNames.contains(required)
                        }
                        if (!hasAll) {
                            continue
                        }
                    }

                    // Matches. We flatten the entry.
                    val flatEntry = WeaponListEntry(weapon)
                    flatEntry.indentation = 0
                    flatEntry.setIsGroup(false)
                    filteredList.add(flatEntry)
                }
                list = filteredList
            }

            // Apply sorting if needed
            if (criteria.sortBy != SortOption.DEFAULT) {
                // If sorting is applied, we flatten the list if it isn't already flattened
                val flatList = list.map {
                    val flat = WeaponListEntry(it.weapon)
                    flat.indentation = 0
                    flat.setIsGroup(false)
                    flat
                }

                val comparator = when (criteria.sortBy) {
                    SortOption.ATTACK_DESC -> compareByDescending<WeaponListEntry> {
                        if (newState.showEffectiveDamage) {
                            EffectiveDamageHelper.calculate(it.weapon).total
                        } else {
                            it.weapon.attack.toDouble()
                        }
                    }
                    SortOption.ATTACK_ASC -> compareBy<WeaponListEntry> {
                        if (newState.showEffectiveDamage) {
                            EffectiveDamageHelper.calculate(it.weapon).total
                        } else {
                            it.weapon.attack.toDouble()
                        }
                    }
                    SortOption.AFFINITY_DESC -> compareByDescending<WeaponListEntry> {
                        try {
                            it.weapon.affinity?.toIntOrNull() ?: 0
                        } catch (e: Exception) {
                            0
                        }
                    }
                    SortOption.AFFINITY_ASC -> compareBy<WeaponListEntry> {
                        try {
                            it.weapon.affinity?.toIntOrNull() ?: 0
                        } catch (e: Exception) {
                            0
                        }
                    }
                    SortOption.ELEMENT_DESC -> compareByDescending<WeaponListEntry> {
                        if (newState.showEffectiveDamage) {
                            EffectiveDamageHelper.calculate(it.weapon).elemEff
                        } else {
                            it.weapon.elementAttack.toDouble()
                        }
                    }
                    else -> null
                }

                if (comparator != null) {
                    list = ArrayList(flatList.sortedWith(comparator))
                }
            }

            if (this.currentState == newState) {
                weaponListData.postValue(list)
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        executor.shutdownNow()
    }
}