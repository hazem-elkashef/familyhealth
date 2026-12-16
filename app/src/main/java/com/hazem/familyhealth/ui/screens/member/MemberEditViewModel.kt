package com.hazem.familyhealth.ui.screens.member

import com.hazem.familyhealth.data.family.birthDate
import com.hazem.familyhealth.data.family.relationType
import com.hazem.familyhealth.data.family.bloodTypeValue
import android.net.Uri
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.hazem.familyhealth.data.family.BloodType
import com.hazem.familyhealth.data.family.FamilyMember
import com.hazem.familyhealth.data.family.FamilyRepository
import com.hazem.familyhealth.data.family.Relation
import com.hazem.familyhealth.data.files.PhotoStorage
import kotlinx.coroutines.launch
import java.time.LocalDate

class MemberEditViewModel(
    private val repository: FamilyRepository,
    private val photos: PhotoStorage,
    private val memberId: Long,
) : ViewModel() {

    val isEditing = memberId != 0L

    var loading by mutableStateOf(isEditing)
        private set
    var saving by mutableStateOf(false)
        private set
    var importingPhoto by mutableStateOf(false)
        private set
    var photoError by mutableStateOf(false)

    var name by mutableStateOf("")
    var relation by mutableStateOf(Relation.SON)
    var customRelation by mutableStateOf("")
    var birthDate by mutableStateOf<LocalDate?>(null)
    var bloodType by mutableStateOf(BloodType.UNKNOWN)
    val allergies = mutableStateListOf<String>()
    val chronicConditions = mutableStateListOf<String>()
    /** Values of the user's own profile fields. */
    val extraValues = mutableStateMapOf<String, String>()
    val profileFields = repository.profileFields.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    /** Photo currently shown in the form (saved or newly imported). */
    var photoFileName by mutableStateOf<String?>(null)
        private set

    var showErrors by mutableStateOf(false)
        private set
    val nameError get() = showErrors && name.isBlank()
    val birthDateError get() = showErrors && birthDate == null

    private var original: FamilyMember? = null
    private var savedSuccessfully = false
    /** Photos imported in this session that are not (yet) attached to a saved member. */
    private val sessionPhotos = mutableSetOf<String>()

    init {
        if (isEditing) {
            viewModelScope.launch {
                repository.get(memberId)?.let { m ->
                    original = m
                    name = m.name
                    relation = m.relationType
                    customRelation = m.customRelation.orEmpty()
                    birthDate = m.birthDate
                    bloodType = m.bloodTypeValue
                    allergies.addAll(m.allergies)
                    chronicConditions.addAll(m.chronicConditions)
                    extraValues.putAll(m.extraValues)
                    photoFileName = m.photoFileName
                }
                loading = false
            }
        }
    }

    fun newCameraUri(): Uri = photos.newCameraUri()

    fun importPhoto(uri: Uri) {
        importingPhoto = true
        photoError = false
        viewModelScope.launch {
            runCatching { photos.importProfilePhoto(uri) }
                .onSuccess { newName ->
                    // Drop an unsaved photo picked earlier in this session
                    photoFileName?.takeIf { it in sessionPhotos }?.let { photos.delete(it); sessionPhotos.remove(it) }
                    sessionPhotos += newName
                    photoFileName = newName
                }
                .onFailure { photoError = true }
            importingPhoto = false
        }
    }

    fun removePhoto() {
        photoFileName?.takeIf { it in sessionPhotos }?.let { photos.delete(it); sessionPhotos.remove(it) }
        photoFileName = null
    }

    fun addAllergy(text: String) = addTo(allergies, text)
    fun addChronic(text: String) = addTo(chronicConditions, text)

    private fun addTo(list: MutableList<String>, text: String) {
        val value = text.trim()
        if (value.isNotEmpty() && list.none { it.equals(value, ignoreCase = true) }) list += value
    }

    fun save(onSaved: (Long) -> Unit) {
        showErrors = true
        val date = birthDate
        if (name.isBlank() || date == null || saving) return
        saving = true
        viewModelScope.launch {
            val base = original ?: FamilyMember(name = "", relation = relation.key, birthDateEpochDay = 0)
            val member = base.copy(
                name = name.trim().replace(Regex("\\s+"), " "),
                relation = relation.key,
                customRelation = customRelation.trim().takeIf { relation == Relation.OTHER && it.isNotEmpty() },
                birthDateEpochDay = date.toEpochDay(),
                bloodType = bloodType.key,
                allergies = allergies.toList(),
                chronicConditions = chronicConditions.toList(),
                photoFileName = photoFileName,
                // Values of deleted fields are kept as they were
                extraValues = (base.extraValues + extraValues).mapValues { it.value.trim() }.filterValues { it.isNotEmpty() },
            )
            val id = repository.save(member, previousPhoto = original?.photoFileName)
            savedSuccessfully = true
            sessionPhotos.clear()
            saving = false
            onSaved(id)
        }
    }

    override fun onCleared() {
        // Leaving without saving: remove photos imported in this session
        if (!savedSuccessfully) sessionPhotos.forEach(photos::delete)
    }
}
