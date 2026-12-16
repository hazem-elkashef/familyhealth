package com.hazem.familyhealth.data.family

import androidx.annotation.StringRes
import com.hazem.familyhealth.R

enum class Relation(val key: String, @StringRes val labelRes: Int, val isFemale: Boolean, val isChild: Boolean, val isElder: Boolean) {
    SELF("self", R.string.relation_self, isFemale = false, isChild = false, isElder = false),
    FATHER("father", R.string.relation_father, isFemale = false, isChild = false, isElder = false),
    MOTHER("mother", R.string.relation_mother, isFemale = true, isChild = false, isElder = false),
    HUSBAND("husband", R.string.relation_husband, isFemale = false, isChild = false, isElder = false),
    WIFE("wife", R.string.relation_wife, isFemale = true, isChild = false, isElder = false),
    SON("son", R.string.relation_son, isFemale = false, isChild = true, isElder = false),
    DAUGHTER("daughter", R.string.relation_daughter, isFemale = true, isChild = true, isElder = false),
    BROTHER("brother", R.string.relation_brother, isFemale = false, isChild = false, isElder = false),
    SISTER("sister", R.string.relation_sister, isFemale = true, isChild = false, isElder = false),
    GRANDFATHER("grandfather", R.string.relation_grandfather, isFemale = false, isChild = false, isElder = true),
    GRANDMOTHER("grandmother", R.string.relation_grandmother, isFemale = true, isChild = false, isElder = true),
    OTHER("other", R.string.relation_other, isFemale = false, isChild = false, isElder = false);

    companion object {
        fun fromKey(key: String): Relation = entries.firstOrNull { it.key == key } ?: OTHER
    }
}

enum class BloodType(val key: String, val label: String?) {
    A_POS("A+", "A+"), A_NEG("A-", "A-"),
    B_POS("B+", "B+"), B_NEG("B-", "B-"),
    AB_POS("AB+", "AB+"), AB_NEG("AB-", "AB-"),
    O_POS("O+", "O+"), O_NEG("O-", "O-"),
    UNKNOWN("unknown", null);

    companion object {
        fun fromKey(key: String): BloodType = entries.firstOrNull { it.key == key } ?: UNKNOWN
    }
}
