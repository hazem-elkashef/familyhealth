package com.hazem.familyhealth.ui.screens.categories

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.hazem.familyhealth.R
import com.hazem.familyhealth.data.records.Category
import com.hazem.familyhealth.data.records.RecordsRepository
import com.hazem.familyhealth.data.records.isBuiltIn
import com.hazem.familyhealth.ui.appViewModel
import com.hazem.familyhealth.ui.components.AppCard
import com.hazem.familyhealth.ui.components.IconBadge
import com.hazem.familyhealth.ui.model.BaseCategory
import com.hazem.familyhealth.ui.records.displayName
import com.hazem.familyhealth.ui.records.fromKey
import com.hazem.familyhealth.ui.records.icon
import com.hazem.familyhealth.ui.records.tint
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class CategoriesViewModel(private val repo: RecordsRepository) : ViewModel() {
    val categories: StateFlow<List<Category>> = repo.categories.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    val counts: StateFlow<Map<Long, Int>> = repo.counts.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyMap())

    fun add(name: String, icon: String, color: Long) = viewModelScope.launch { repo.addCategory(name, icon, color) }
    fun update(c: Category) = viewModelScope.launch { repo.updateCategory(c) }
    fun delete(c: Category, moveTo: Long?) = viewModelScope.launch { repo.deleteCategory(c, moveTo) }

    fun move(c: Category, delta: Int) {
        val list = categories.value.toMutableList()
        val from = list.indexOfFirst { it.id == c.id }
        val to = from + delta
        if (from < 0 || to !in list.indices) return
        list.add(to, list.removeAt(from))
        viewModelScope.launch { repo.reorderCategories(list) }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CategoriesScreen(
    onOpenCategory: (Long) -> Unit,
    onEditFields: (Long) -> Unit,
) {
    val vm = appViewModel { CategoriesViewModel(it.recordsRepository) }
    val categories by vm.categories.collectAsStateWithLifecycle()
    val counts by vm.counts.collectAsStateWithLifecycle()
    var editMode by rememberSaveable { mutableStateOf(false) }
    var showAdd by rememberSaveable { mutableStateOf(false) }
    var editing by remember { mutableStateOf<Category?>(null) }
    var deleting by remember { mutableStateOf<Category?>(null) }

    Column(Modifier.fillMaxSize()) {
        TopAppBar(
            title = { Text(stringResource(R.string.categories_title)) },
            actions = {
                TextButton(onClick = { editMode = !editMode }) {
                    Icon(if (editMode) Icons.Rounded.Check else Icons.Outlined.Edit, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(if (editMode) R.string.action_done else R.string.action_edit))
                }
                IconButton(onClick = { showAdd = true }) {
                    Icon(Icons.Rounded.Add, contentDescription = stringResource(R.string.categories_add))
                }
            },
            colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
        )
        LazyColumn(
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            itemsIndexed(categories, key = { _, c -> c.id }) { index, category ->
                CategoryCard(
                    category = category,
                    recordCount = counts[category.id] ?: 0,
                    editMode = editMode,
                    canMoveUp = index > 0,
                    canMoveDown = index < categories.lastIndex,
                    onClick = { if (editMode) onEditFields(category.id) else onOpenCategory(category.id) },
                    onMove = { vm.move(category, it) },
                    onEdit = { editing = category },
                    onFields = { onEditFields(category.id) },
                    onDelete = { deleting = category },
                    modifier = Modifier.animateItem(),
                )
            }
            item {
                TextButton(onClick = { showAdd = true }, modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Rounded.Add, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(R.string.categories_add))
                }
            }
        }
    }

    if (showAdd) {
        CategoryEditorDialog(
            initial = null,
            onSave = { name, icon, color -> vm.add(name, icon, color); showAdd = false },
            onDismiss = { showAdd = false },
        )
    }
    editing?.let { c ->
        CategoryEditorDialog(
            initial = c,
            onSave = { name, icon, color -> vm.update(c.copy(name = name, iconKey = icon, color = color)); editing = null },
            onDismiss = { editing = null },
        )
    }
    deleting?.let { c ->
        DeleteCategoryDialog(
            category = c,
            recordCount = counts[c.id] ?: 0,
            others = categories.filter { it.id != c.id },
            onConfirm = { moveTo -> vm.delete(c, moveTo); deleting = null },
            onDismiss = { deleting = null },
        )
    }
}

@Composable
private fun CategoryCard(
    category: Category,
    recordCount: Int,
    editMode: Boolean,
    canMoveUp: Boolean,
    canMoveDown: Boolean,
    onClick: () -> Unit,
    onMove: (Int) -> Unit,
    onEdit: () -> Unit,
    onFields: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val tint = category.tint()
    val base = BaseCategory.fromKey(category.builtInKey)
    AppCard(modifier = modifier.fillMaxWidth(), onClick = onClick) {
        Column(Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconBadge(icon = category.icon, tint = tint, size = 52.dp, iconSize = 28.dp)
                Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(category.displayName(), style = MaterialTheme.typography.titleMedium)
                        if (editMode && category.isBuiltIn) {
                            Icon(Icons.Outlined.Lock, contentDescription = stringResource(R.string.category_protected), tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(start = 6.dp).size(16.dp))
                        }
                    }
                    if (base != null) {
                        Text(stringResource(base.descriptionRes), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Text(
                        pluralStringResource(R.plurals.records_count, recordCount, recordCount),
                        style = MaterialTheme.typography.labelMedium,
                        color = tint,
                        modifier = Modifier.padding(top = 4.dp),
                    )
                }
                if (!editMode) {
                    Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            if (editMode) {
                Row(Modifier.fillMaxWidth().padding(top = 8.dp), horizontalArrangement = Arrangement.End, verticalAlignment = Alignment.CenterVertically) {
                    TextButton(onClick = onFields) {
                        Icon(Icons.Outlined.Tune, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(stringResource(R.string.category_fields))
                    }
                    Spacer(Modifier.weight(1f))
                    IconButton(onClick = { onMove(-1) }, enabled = canMoveUp) { Icon(Icons.Rounded.KeyboardArrowUp, contentDescription = stringResource(R.string.action_move_up)) }
                    IconButton(onClick = { onMove(1) }, enabled = canMoveDown) { Icon(Icons.Rounded.KeyboardArrowDown, contentDescription = stringResource(R.string.action_move_down)) }
                    if (!category.isBuiltIn) {
                        IconButton(onClick = onEdit) { Icon(Icons.Outlined.Edit, contentDescription = stringResource(R.string.action_edit)) }
                        IconButton(onClick = onDelete) { Icon(Icons.Outlined.DeleteOutline, contentDescription = stringResource(R.string.action_delete), tint = MaterialTheme.colorScheme.error) }
                    }
                }
            }
        }
    }
}
