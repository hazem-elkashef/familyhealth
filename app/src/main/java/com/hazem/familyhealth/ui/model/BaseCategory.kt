package com.hazem.familyhealth.ui.model

import androidx.annotation.StringRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Healing
import androidx.compose.material.icons.outlined.MedicalServices
import androidx.compose.material.icons.outlined.Medication
import androidx.compose.material.icons.outlined.Science
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import com.hazem.familyhealth.R
import com.hazem.familyhealth.ui.icons.AppIcons
import com.hazem.familyhealth.ui.theme.FamilyHealthTheme

/**
 * Names, descriptions and theme colours of the five built-in categories.
 * The categories themselves live in the database (with these keys), next to custom ones.
 */
enum class BaseCategory(
    val key: String,
    @StringRes val titleRes: Int,
    @StringRes val descriptionRes: Int,
    val icon: ImageVector,
) {
    VISIT("visit", R.string.category_visit, R.string.category_visit_desc, Icons.Outlined.MedicalServices),
    PHARMACY("pharmacy", R.string.category_pharmacy, R.string.category_pharmacy_desc, Icons.Outlined.Medication),
    LABS("labs", R.string.category_labs, R.string.category_labs_desc, Icons.Outlined.Science),
    RADIOLOGY("radiology", R.string.category_radiology, R.string.category_radiology_desc, AppIcons.XRay),
    SURGERY("surgery", R.string.category_surgery, R.string.category_surgery_desc, Icons.Outlined.Healing);

    companion object
}

val BaseCategory.color: Color
    @Composable get() {
        val c = FamilyHealthTheme.extended
        return when (this) {
            BaseCategory.VISIT -> c.catVisit
            BaseCategory.PHARMACY -> c.catPharmacy
            BaseCategory.LABS -> c.catLabs
            BaseCategory.RADIOLOGY -> c.catRadiology
            BaseCategory.SURGERY -> c.catSurgery
        }
    }
