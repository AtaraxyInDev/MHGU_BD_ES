package com.ghstudios.android.features.weapons.list

import android.app.Dialog
import android.content.Context
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.*
import androidx.appcompat.app.AlertDialog
import androidx.fragment.app.DialogFragment
import com.ghstudios.android.data.classes.ElementStatus
import com.ghstudios.android.data.classes.Weapon
import com.ghstudios.android.mhgendatabase.R
import com.ghstudios.android.ElementRegistry

class WeaponFilterDialogFragment : DialogFragment() {

    interface OnFilterAppliedListener {
        fun onFilterApplied(criteria: WeaponFilterCriteria)
    }

    private var listener: OnFilterAppliedListener? = null
    private var weaponType: String = ""
    private var currentCriteria = WeaponFilterCriteria()

    companion object {
        private const val ARG_WEAPON_TYPE = "weapon_type"
        private const val ARG_SORT_BY = "sort_by"
        private const val ARG_ELEMENT = "element"
        private const val ARG_SLOTS = "slots"
        private const val ARG_SHARPNESS = "sharpness"
        private const val ARG_COATING = "coating"
        private const val ARG_RECOIL = "recoil"
        private const val ARG_RELOAD = "reload"
        private const val ARG_CHARGE_SHOTS = "charge_shots"
        private const val ARG_RAPID_FIRE = "rapid_fire"
        private const val ARG_SIEGE_AMMO = "siege_ammo"

        @JvmStatic
        fun newInstance(weaponType: String, criteria: WeaponFilterCriteria): WeaponFilterDialogFragment {
            val fragment = WeaponFilterDialogFragment()
            val args = Bundle().apply {
                putString(ARG_WEAPON_TYPE, weaponType)
                putInt(ARG_SORT_BY, criteria.sortBy.ordinal)
                putInt(ARG_ELEMENT, criteria.element.ordinal)
                putInt(ARG_SLOTS, criteria.minSlots)
                putInt(ARG_SHARPNESS, criteria.minSharpnessColorIndex ?: -1)
                putInt(ARG_COATING, criteria.requiredCoating.ordinal)
                putString(ARG_RECOIL, criteria.maxRecoil)
                putString(ARG_RELOAD, criteria.minReloadSpeed)
                putStringArrayList(ARG_CHARGE_SHOTS, ArrayList(criteria.requiredChargeShotTypes))
                putStringArrayList(ARG_RAPID_FIRE, ArrayList(criteria.requiredRapidFireAmmo))
                putStringArrayList(ARG_SIEGE_AMMO, ArrayList(criteria.requiredSiegeAmmo))
            }
            fragment.arguments = args
            return fragment
        }

        // Bow charge shot types - names as stored in DB (first word of each charge entry)
        val BOW_CHARGE_SHOT_TYPES = listOf(
            "Rapid", "Pierce", "Spread", "Heavy"
        )

        // LBG rapid fire ammo - full names as stored in DB before ':'
        val LBG_RAPID_FIRE_TYPES = listOf(
            "Normal S Lv1", "Normal S Lv2",
            "Pierce S Lv1", "Pierce S Lv2",
            "Pellet S Lv1", "Pellet S Lv2",
            "Flaming S Lv1", "Flaming S Lv2",
            "Freeze S Lv1", "Freeze S Lv2",
            "Thunder S Lv1",
            "Water S Lv1", "Water S Lv2",
            "Dragon S Lv1", "Dragon S Lv2",
            "Poison S Lv1", "Poison S Lv2",
            "Para S Lv1",
            "Sleep S Lv1", "Sleep S Lv2",
            "Exhaust S Lv1",
            "Slicing S Lv1", "Slicing S Lv2",
            "Crag S Lv1", "Crag S Lv2",
            "Clust S Lv1",
            "P.Flaming S Lv1", "P.Flaming S Lv2",
            "P.Freeze S Lv1", "P.Freeze S Lv2",
            "P.Thunder S Lv1", "P.Thunder S Lv2",
            "P.Water S Lv1", "P.Water S Lv2",
            "Long S Lv1",
            "Heavy S Lv1",
            "Blast S Lv1",
            "Shrapnel S", "Dazzling S", "Sting S", "Stone S"
        )

        // HBG siege/crouching fire ammo - full names as stored in DB before ':'
        val HBG_SIEGE_TYPES = listOf(
            "Normal S Lv1", "Normal S Lv2", "Normal S Lv3",
            "Pierce S Lv1", "Pierce S Lv2", "Pierce S Lv3",
            "Pellet S Lv1", "Pellet S Lv2", "Pellet S Lv3",
            "Flaming S Lv1", "Flaming S Lv2",
            "Freeze S Lv1", "Freeze S Lv2",
            "Thunder S Lv1", "Thunder S Lv2",
            "Water S Lv1", "Water S Lv2",
            "Dragon S Lv1", "Dragon S Lv2",
            "Poison S Lv1", "Poison S Lv2",
            "Para S Lv1", "Para S Lv2",
            "Sleep S Lv1", "Sleep S Lv2",
            "Exhaust S Lv1", "Exhaust S Lv2",
            "Slicing S Lv1", "Slicing S Lv2",
            "Crag S Lv1", "Crag S Lv2", "Crag S Lv3",
            "Clust S Lv1", "Clust S Lv2", "Clust S Lv3",
            "Wyvern S",
            "Blast S Lv1", "Blast S Lv2",
            "P.Flaming S Lv1",
            "P.Freeze S Lv1", "P.Freeze S Lv2",
            "P.Thunder S Lv1", "P.Thunder S Lv2",
            "P.Water S Lv1", "P.Water S Lv2",
            "Long S Lv1", "Long S Lv2",
            "Heavy S Lv1",
            "Cannon S Lv1", "Cannon S Lv2",
            "Force S Lv1", "Force S Lv2",
            "Dazzling S", "Dung S", "Shrapnel S", "Stone S"
        )
    }

    fun setOnFilterAppliedListener(listener: OnFilterAppliedListener) {
        this.listener = listener
    }

    override fun onCreateDialog(savedInstanceState: Bundle?): Dialog {
        val context = requireContext()
        val inflater = LayoutInflater.from(context)
        val view = inflater.inflate(R.layout.dialog_weapon_filter, null)

        arguments?.let {
            weaponType = it.getString(ARG_WEAPON_TYPE, "")
            val sortBy = SortOption.values()[it.getInt(ARG_SORT_BY, 0)]
            val element = ElementStatus.values()[it.getInt(ARG_ELEMENT, 0)]
            val minSlots = it.getInt(ARG_SLOTS, 0)
            val sharpness = it.getInt(ARG_SHARPNESS, -1)
            val minSharpness = if (sharpness == -1) null else sharpness
            val coating = BowCoatingOption.values()[it.getInt(ARG_COATING, 0)]
            val recoil = it.getString(ARG_RECOIL)
            val reload = it.getString(ARG_RELOAD)
            val chargeShots = it.getStringArrayList(ARG_CHARGE_SHOTS)?.toSet() ?: emptySet()
            val rapidFire = it.getStringArrayList(ARG_RAPID_FIRE)?.toSet() ?: emptySet()
            val siegeAmmo = it.getStringArrayList(ARG_SIEGE_AMMO)?.toSet() ?: emptySet()

            currentCriteria = WeaponFilterCriteria(
                sortBy = sortBy,
                element = element,
                minSlots = minSlots,
                minSharpnessColorIndex = minSharpness,
                requiredCoating = coating,
                maxRecoil = recoil,
                minReloadSpeed = reload,
                requiredChargeShotTypes = chargeShots,
                requiredRapidFireAmmo = rapidFire,
                requiredSiegeAmmo = siegeAmmo
            )
        }

        // Setup Melee/Bow/Bowgun dynamic sections
        val layoutMelee = view.findViewById<View>(R.id.layout_melee)
        val layoutBow = view.findViewById<View>(R.id.layout_bow)
        val layoutBowgun = view.findViewById<View>(R.id.layout_bowgun)

        val isMelee = weaponType != Weapon.BOW &&
                      weaponType != Weapon.LIGHT_BOWGUN &&
                      weaponType != Weapon.HEAVY_BOWGUN
        val isLBG = weaponType == Weapon.LIGHT_BOWGUN
        val isHBG = weaponType == Weapon.HEAVY_BOWGUN

        if (isMelee) {
            layoutMelee.visibility = View.VISIBLE
            layoutBow.visibility = View.GONE
            layoutBowgun.visibility = View.GONE
        } else if (weaponType == Weapon.BOW) {
            layoutMelee.visibility = View.GONE
            layoutBow.visibility = View.VISIBLE
            layoutBowgun.visibility = View.GONE
        } else {
            layoutMelee.visibility = View.GONE
            layoutBow.visibility = View.GONE
            layoutBowgun.visibility = View.VISIBLE
        }

        // 1. Sort Spinner
        val spinnerSort = view.findViewById<Spinner>(R.id.spinner_sort)
        val sortOptions = listOf(
            SortItem(SortOption.DEFAULT, "Por Defecto (Árbol)"),
            SortItem(SortOption.ATTACK_DESC, "Ataque (Mayor a Menor)"),
            SortItem(SortOption.ATTACK_ASC, "Ataque (Menor a Mayor)"),
            SortItem(SortOption.AFFINITY_DESC, "Afinidad (Mayor a Menor)"),
            SortItem(SortOption.AFFINITY_ASC, "Afinidad (Menor a Mayor)"),
            SortItem(SortOption.ELEMENT_DESC, "Elemento (Mayor a Menor)")
        )
        val sortAdapter = ArrayAdapter(context, android.R.layout.simple_spinner_item, sortOptions.map { it.displayName })
        sortAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        spinnerSort.adapter = sortAdapter
        spinnerSort.setSelection(sortOptions.indexOfFirst { it.option == currentCriteria.sortBy }.coerceAtLeast(0))

        // 2. Element Spinner with Icons
        val spinnerElement = view.findViewById<Spinner>(R.id.spinner_element)
        val elementItems = listOf(
            ElementItem(ElementStatus.NONE, "Ninguno", 0),
            ElementItem(ElementStatus.FIRE, "Fuego", R.drawable.element_fire),
            ElementItem(ElementStatus.WATER, "Agua", R.drawable.element_water),
            ElementItem(ElementStatus.THUNDER, "Trueno", R.drawable.element_thunder),
            ElementItem(ElementStatus.ICE, "Hielo", R.drawable.element_ice),
            ElementItem(ElementStatus.DRAGON, "Dragón", R.drawable.element_dragon),
            ElementItem(ElementStatus.POISON, "Veneno", R.drawable.status_poison),
            ElementItem(ElementStatus.PARALYSIS, "Parálisis", R.drawable.status_paralysis),
            ElementItem(ElementStatus.SLEEP, "Sueño", R.drawable.status_sleep),
            ElementItem(ElementStatus.BLAST, "Nitro", R.drawable.status_blastblight)
        )
        val elementAdapter = ElementSpinnerAdapter(context, elementItems)
        spinnerElement.adapter = elementAdapter
        spinnerElement.setSelection(elementItems.indexOfFirst { it.status == currentCriteria.element }.coerceAtLeast(0))

        // 3. Slots Spinner
        val spinnerSlots = view.findViewById<Spinner>(R.id.spinner_slots)
        val slotOptions = listOf("Cualquiera", "1+ Ranura (◯╌╌)", "2+ Ranuras (◯◯╌)", "3 Ranuras (◯◯◯)")
        val slotAdapter = ArrayAdapter(context, android.R.layout.simple_spinner_item, slotOptions)
        slotAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        spinnerSlots.adapter = slotAdapter
        spinnerSlots.setSelection(currentCriteria.minSlots.coerceIn(0, 3))

        // 4. Sharpness Spinner (Melee only)
        val spinnerSharpness = view.findViewById<Spinner>(R.id.spinner_sharpness)
        val sharpnessOptions = listOf(
            SharpnessItem(null, "Cualquiera"),
            SharpnessItem(0, "Rojo+"),
            SharpnessItem(1, "Naranja+"),
            SharpnessItem(2, "Amarillo+"),
            SharpnessItem(3, "Verde+"),
            SharpnessItem(4, "Azul+"),
            SharpnessItem(5, "Blanco+"),
            SharpnessItem(6, "Morado")
        )
        val sharpnessAdapter = ArrayAdapter(context, android.R.layout.simple_spinner_item, sharpnessOptions.map { it.displayName })
        sharpnessAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        spinnerSharpness.adapter = sharpnessAdapter
        spinnerSharpness.setSelection(sharpnessOptions.indexOfFirst { it.value == currentCriteria.minSharpnessColorIndex }.coerceAtLeast(0))

        // 5. Coatings Spinner (Bow only)
        val spinnerCoatings = view.findViewById<Spinner>(R.id.spinner_coatings)
        val coatingOptions = listOf(
            CoatingItem(BowCoatingOption.NONE, "Cualquiera"),
            CoatingItem(BowCoatingOption.POWER_1, "Energía Nvl 1"),
            CoatingItem(BowCoatingOption.POWER_2, "Energía Nvl 2"),
            CoatingItem(BowCoatingOption.ELEMENT_1, "Elemento Nvl 1"),
            CoatingItem(BowCoatingOption.ELEMENT_2, "Elemento Nvl 2"),
            CoatingItem(BowCoatingOption.CRANGE, "Corta Distancia"),
            CoatingItem(BowCoatingOption.POISON, "Veneno"),
            CoatingItem(BowCoatingOption.PARALYSIS, "Parálisis"),
            CoatingItem(BowCoatingOption.SLEEP, "Sueño"),
            CoatingItem(BowCoatingOption.EXHAUST, "Fatiga"),
            CoatingItem(BowCoatingOption.BLAST, "Nitro")
        )
        val coatingAdapter = ArrayAdapter(context, android.R.layout.simple_spinner_item, coatingOptions.map { it.displayName })
        coatingAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        spinnerCoatings.adapter = coatingAdapter
        spinnerCoatings.setSelection(coatingOptions.indexOfFirst { it.option == currentCriteria.requiredCoating }.coerceAtLeast(0))

        // 5b. Bow Charge Shot Type Checkboxes
        val chargeShotCheckboxes = mutableMapOf<String, CheckBox>()
        if (weaponType == Weapon.BOW) {
            val layoutChargeShots = view.findViewById<LinearLayout>(R.id.layout_charge_shots)
            for (shotType in BOW_CHARGE_SHOT_TYPES) {
                val cb = CheckBox(context).apply {
                    text = shotType
                    isChecked = currentCriteria.requiredChargeShotTypes.contains(shotType)
                    setTextColor(context.resources.getColor(R.color.text_color, context.theme))
                }
                chargeShotCheckboxes[shotType] = cb
                layoutChargeShots.addView(cb)
            }
        }

        // 6. Recoil Spinner (Bowgun only)
        val spinnerRecoil = view.findViewById<Spinner>(R.id.spinner_recoil)
        val recoilOptions = listOf(
            RecoilItem(null, "Cualquiera"),
            RecoilItem("bajo", "Bajo (Bajo/Muy Bajo)"),
            RecoilItem("medio", "Medio"),
            RecoilItem("alto", "Alto")
        )
        val recoilAdapter = ArrayAdapter(context, android.R.layout.simple_spinner_item, recoilOptions.map { it.displayName })
        recoilAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        spinnerRecoil.adapter = recoilAdapter
        spinnerRecoil.setSelection(recoilOptions.indexOfFirst { it.value == currentCriteria.maxRecoil }.coerceAtLeast(0))

        // 7. Reload Spinner (Bowgun only)
        val spinnerReload = view.findViewById<Spinner>(R.id.spinner_reload)
        val reloadOptions = listOf(
            ReloadItem(null, "Cualquiera"),
            ReloadItem("rápida", "Rápida"),
            ReloadItem("media", "Media"),
            ReloadItem("lenta", "Lenta")
        )
        val reloadAdapter = ArrayAdapter(context, android.R.layout.simple_spinner_item, reloadOptions.map { it.displayName })
        reloadAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        spinnerReload.adapter = reloadAdapter
        spinnerReload.setSelection(reloadOptions.indexOfFirst { it.value == currentCriteria.minReloadSpeed }.coerceAtLeast(0))

        // 8. LBG Rapid Fire Checkboxes
        val rapidFireCheckboxes = mutableMapOf<String, CheckBox>()
        val labelRapidFire = view.findViewById<TextView>(R.id.label_rapid_fire)
        val layoutRapidFire = view.findViewById<LinearLayout>(R.id.layout_rapid_fire)
        if (isLBG) {
            labelRapidFire.visibility = View.VISIBLE
            layoutRapidFire.visibility = View.VISIBLE
            for (ammoType in LBG_RAPID_FIRE_TYPES) {
                val cb = CheckBox(context).apply {
                    text = ammoType
                    isChecked = currentCriteria.requiredRapidFireAmmo.contains(ammoType)
                    setTextColor(context.resources.getColor(R.color.text_color, context.theme))
                }
                rapidFireCheckboxes[ammoType] = cb
                layoutRapidFire.addView(cb)
            }
        }

        // 9. HBG Siege Ammo Checkboxes
        val siegeAmmoCheckboxes = mutableMapOf<String, CheckBox>()
        val labelSiegeAmmo = view.findViewById<TextView>(R.id.label_siege_ammo)
        val layoutSiegeAmmo = view.findViewById<LinearLayout>(R.id.layout_siege_ammo)
        if (isHBG) {
            labelSiegeAmmo.visibility = View.VISIBLE
            layoutSiegeAmmo.visibility = View.VISIBLE
            for (ammoType in HBG_SIEGE_TYPES) {
                val cb = CheckBox(context).apply {
                    text = ammoType
                    isChecked = currentCriteria.requiredSiegeAmmo.contains(ammoType)
                    setTextColor(context.resources.getColor(R.color.text_color, context.theme))
                }
                siegeAmmoCheckboxes[ammoType] = cb
                layoutSiegeAmmo.addView(cb)
            }
        }

        return AlertDialog.Builder(context)
            .setTitle("Filtro Avanzado")
            .setView(view)
            .setPositiveButton("Aplicar") { _, _ ->
                val selectedSort = sortOptions[spinnerSort.selectedItemPosition].option
                val selectedElement = elementItems[spinnerElement.selectedItemPosition].status
                val selectedSlots = spinnerSlots.selectedItemPosition

                val selectedSharpness = if (isMelee) sharpnessOptions[spinnerSharpness.selectedItemPosition].value else null
                val selectedCoating = if (weaponType == Weapon.BOW) coatingOptions[spinnerCoatings.selectedItemPosition].option else BowCoatingOption.NONE
                val selectedRecoil = if (!isMelee && weaponType != Weapon.BOW) recoilOptions[spinnerRecoil.selectedItemPosition].value else null
                val selectedReload = if (!isMelee && weaponType != Weapon.BOW) reloadOptions[spinnerReload.selectedItemPosition].value else null

                val selectedChargeShots = chargeShotCheckboxes.filter { it.value.isChecked }.keys.toSet()
                val selectedRapidFire = rapidFireCheckboxes.filter { it.value.isChecked }.keys.toSet()
                val selectedSiegeAmmo = siegeAmmoCheckboxes.filter { it.value.isChecked }.keys.toSet()

                val newCriteria = WeaponFilterCriteria(
                    sortBy = selectedSort,
                    element = selectedElement,
                    minSlots = selectedSlots,
                    minSharpnessColorIndex = selectedSharpness,
                    requiredCoating = selectedCoating,
                    maxRecoil = selectedRecoil,
                    minReloadSpeed = selectedReload,
                    requiredChargeShotTypes = selectedChargeShots,
                    requiredRapidFireAmmo = selectedRapidFire,
                    requiredSiegeAmmo = selectedSiegeAmmo
                )
                listener?.onFilterApplied(newCriteria)
            }
            .setNegativeButton("Cancelar", null)
            .setNeutralButton("Restablecer") { _, _ ->
                listener?.onFilterApplied(WeaponFilterCriteria())
            }
            .create()
    }

    private data class SortItem(val option: SortOption, val displayName: String)
    private data class ElementItem(val status: ElementStatus, val nameSp: String, val iconRes: Int)
    private data class SharpnessItem(val value: Int?, val displayName: String)
    private data class CoatingItem(val option: BowCoatingOption, val displayName: String)
    private data class RecoilItem(val value: String?, val displayName: String)
    private data class ReloadItem(val value: String?, val displayName: String)

    private class ElementSpinnerAdapter(context: Context, val items: List<ElementItem>) : ArrayAdapter<ElementItem>(context, 0, items) {
        override fun getView(position: Int, convertView: View?, parent: ViewGroup): View {
            return createViewFromResource(position, convertView, parent)
        }

        override fun getDropDownView(position: Int, convertView: View?, parent: ViewGroup): View {
            return createViewFromResource(position, convertView, parent)
        }

        private fun createViewFromResource(position: Int, convertView: View?, parent: ViewGroup): View {
            val view = convertView ?: LayoutInflater.from(context).inflate(R.layout.dialog_element_spinner_item, parent, false)
            val item = items[position]

            val iconView = view.findViewById<ImageView>(R.id.element_icon)
            val textView = view.findViewById<TextView>(R.id.element_name)

            textView.text = item.nameSp
            if (item.iconRes != 0) {
                iconView.setImageResource(item.iconRes)
                iconView.visibility = View.VISIBLE
            } else {
                iconView.visibility = View.GONE
            }

            return view
        }
    }
}
