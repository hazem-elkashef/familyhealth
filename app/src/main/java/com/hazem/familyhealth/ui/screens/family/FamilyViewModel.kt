package com.hazem.familyhealth.ui.screens.family

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.hazem.familyhealth.data.family.FamilyMember
import com.hazem.familyhealth.data.family.FamilyRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class FamilyViewModel(private val repository: FamilyRepository) : ViewModel() {

    /** null while the first load is in progress. */
    val members: StateFlow<List<FamilyMember>?> =
        repository.members.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    fun delete(member: FamilyMember) {
        viewModelScope.launch { repository.delete(member) }
    }

    /** Moves a member one place up (-1) or down (+1) in the list. */
    fun move(member: FamilyMember, delta: Int) {
        val list = members.value?.toMutableList() ?: return
        val from = list.indexOfFirst { it.id == member.id }
        val to = from + delta
        if (from < 0 || to !in list.indices) return
        list.add(to, list.removeAt(from))
        viewModelScope.launch { repository.reorder(list) }
    }
}
