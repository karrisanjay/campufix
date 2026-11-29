package com.example.campusfix.ui.admin

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.example.campusfix.data.model.Category
import com.example.campusfix.data.model.SubCategory
import com.example.campusfix.data.repo.MasterDataRepo
import com.example.campusfix.ui.common.AppTextField
import com.example.campusfix.ui.common.ConfirmDialog
import com.example.campusfix.ui.common.DropdownField
import com.example.campusfix.ui.common.LoadingBox
import com.example.campusfix.ui.common.MessageBox
import com.example.campusfix.ui.common.MessageEffect
import com.example.campusfix.ui.common.ScreenScaffold
import com.example.campusfix.ui.common.TextInputDialog
import com.example.campusfix.util.AppResult
import com.example.campusfix.util.slugify
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

// ===================================================================== list

data class CategoriesUiState(
    val categories: List<Category> = emptyList(),
    val loading: Boolean = true,
    val error: String? = null,
    val busy: Boolean = false,
    val message: String? = null
)

class CategoriesViewModel(private val repo: MasterDataRepo) : ViewModel() {

    private val _ui = MutableStateFlow(CategoriesUiState())
    val ui: StateFlow<CategoriesUiState> = _ui.asStateFlow()

    fun refresh() {
        _ui.update { it.copy(loading = it.categories.isEmpty(), error = null) }
        viewModelScope.launch {
            when (val r = repo.getAllCategories()) {
                is AppResult.Success -> _ui.update { it.copy(categories = r.data, loading = false) }
                is AppResult.Error -> _ui.update { it.copy(loading = false, error = r.message) }
            }
        }
    }

    fun consumeMessage() = _ui.update { it.copy(message = null) }

    fun create(name: String, icon: String, onOk: () -> Unit) {
        if (name.trim().length < 2) {
            _ui.update { it.copy(message = "Enter a category name.") }
            return
        }
        if (_ui.value.busy) return
        _ui.update { it.copy(busy = true) }
        viewModelScope.launch {
            when (val r = repo.createCategory(name, icon)) {
                is AppResult.Success -> {
                    _ui.update { it.copy(busy = false, message = "Category added.") }
                    onOk()
                    refresh()
                }
                is AppResult.Error -> _ui.update { it.copy(busy = false, message = r.message) }
            }
        }
    }

    fun seed() {
        if (_ui.value.busy) return
        _ui.update { it.copy(busy = true) }
        viewModelScope.launch {
            val text = when (val r = repo.seedDefaults()) {
                is AppResult.Success -> r.data
                is AppResult.Error -> "Failed: ${r.message}"
            }
            _ui.update { it.copy(busy = false, message = text) }
            refresh()
        }
    }
}

@Composable
fun CategoriesScreen(vm: CategoriesViewModel, onBack: () -> Unit, onOpen: (String) -> Unit) {
    val ui by vm.ui.collectAsStateWithLifecycle()
    val host = remember { SnackbarHostState() }
    var showAdd by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) { vm.refresh() }
    MessageEffect(ui.message, host, vm::consumeMessage)

    ScreenScaffold(
        title = "Categories",
        onBack = onBack,
        snackbarHostState = host,
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { showAdd = true },
                icon = { Icon(Icons.Filled.Add, contentDescription = null) },
                text = { Text("Add category") }
            )
        }
    ) { padding ->
        when {
            ui.loading -> LoadingBox(Modifier.padding(padding))
            ui.error != null && ui.categories.isEmpty() ->
                MessageBox(ui.error!!, "Retry", vm::refresh, Modifier.padding(padding))
            ui.categories.isEmpty() -> MessageBox(
                "No categories yet. Load the default set (Plumbing, Electrical, Wi-Fi/Network and more), " +
                        "or add your own.",
                actionLabel = if (ui.busy) "Loading..." else "Load default categories",
                onAction = vm::seed,
                modifier = Modifier.padding(padding)
            )
            else -> LazyColumn(Modifier.padding(padding).fillMaxSize()) {
                items(ui.categories, key = { it.id }) { c ->
                    ListItem(
                        leadingContent = { Icon(categoryIcon(c.icon), contentDescription = null) },
                        headlineContent = { Text(c.name) },
                        supportingContent = {
                            Text(
                                "${c.subCategories.size} sub-categories" +
                                        if (!c.isActive) " • INACTIVE" else ""
                            )
                        },
                        trailingContent = {
                            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null)
                        },
                        modifier = Modifier.clickable { onOpen(c.id) }
                    )
                    HorizontalDivider()
                }
            }
        }
    }

    if (showAdd) {
        CategoryFormDialog(
            title = "Add category",
            initial = null,
            busy = ui.busy,
            onDismiss = { showAdd = false },
            onSubmit = { n, i -> vm.create(n, i) { showAdd = false } }
        )
    }
}

@Composable
fun CategoryFormDialog(
    title: String,
    initial: Category?,
    busy: Boolean,
    onDismiss: () -> Unit,
    onSubmit: (name: String, icon: String) -> Unit
) {
    var name by remember { mutableStateOf(initial?.name.orEmpty()) }
    var icon by remember { mutableStateOf(initial?.icon?.ifBlank { "other" } ?: "other") }

    AlertDialog(
        onDismissRequest = { if (!busy) onDismiss() },
        title = { Text(title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                AppTextField(name, { name = it }, "Category name")
                DropdownField(
                    label = "Icon",
                    selectedText = icon,
                    options = categoryIconKeys,
                    onSelected = { i -> icon = categoryIconKeys[i] }
                )
            }
        },
        confirmButton = {
            TextButton(onClick = { onSubmit(name, icon) }, enabled = !busy) {
                Text(if (busy) "Saving..." else "Save")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss, enabled = !busy) { Text("Cancel") } }
    )
}

// =================================================================== detail

data class CategoryDetailUiState(
    val category: Category? = null,
    val loading: Boolean = true,
    val error: String? = null,
    val busy: Boolean = false,
    val message: String? = null
)

class CategoryDetailViewModel(
    private val categoryId: String,
    private val repo: MasterDataRepo
) : ViewModel() {

    private val _ui = MutableStateFlow(CategoryDetailUiState())
    val ui: StateFlow<CategoryDetailUiState> = _ui.asStateFlow()

    fun load() {
        _ui.update { it.copy(loading = it.category == null, error = null) }
        viewModelScope.launch {
            when (val r = repo.getCategory(categoryId)) {
                is AppResult.Success -> _ui.update { it.copy(category = r.data, loading = false) }
                is AppResult.Error -> _ui.update { it.copy(loading = false, error = r.message) }
            }
        }
    }

    fun consumeMessage() = _ui.update { it.copy(message = null) }

    private fun toast(text: String) = _ui.update { it.copy(message = text) }

    private fun <T> perform(okMessage: String, onOk: () -> Unit = {}, call: suspend () -> AppResult<T>) {
        if (_ui.value.busy) return
        _ui.update { it.copy(busy = true) }
        viewModelScope.launch {
            when (val r = call()) {
                is AppResult.Success -> {
                    _ui.update { it.copy(busy = false, message = okMessage) }
                    onOk()
                    load()
                }
                is AppResult.Error -> _ui.update { it.copy(busy = false, message = r.message) }
            }
        }
    }

    fun saveInfo(name: String, icon: String, onOk: () -> Unit) {
        perform("Category updated.", onOk) { repo.updateCategory(categoryId, name, icon) }
    }

    fun setActive(active: Boolean) {
        perform(if (active) "Category is now active." else "Category hidden from students.") {
            repo.setCategoryActive(categoryId, active)
        }
    }

    fun addSub(name: String, onOk: () -> Unit) {
        val cat = _ui.value.category ?: return
        val clean = name.trim()
        val id = slugify(clean)
        if (id.isEmpty()) { toast("Enter a sub-category name."); return }
        if (cat.subCategories.any { it.id == id || it.name.equals(clean, ignoreCase = true) }) {
            toast("That sub-category already exists.")
            return
        }
        perform("Sub-category added.", onOk) {
            repo.saveSubCategories(categoryId, cat.subCategories + SubCategory(id, clean))
        }
    }

    fun renameSub(subId: String, newName: String, onOk: () -> Unit) {
        val cat = _ui.value.category ?: return
        val clean = newName.trim()
        if (clean.length < 2) { toast("Enter a sub-category name."); return }
        if (cat.subCategories.any { it.id != subId && it.name.equals(clean, ignoreCase = true) }) {
            toast("That sub-category already exists.")
            return
        }
        perform("Sub-category renamed.", onOk) {
            repo.saveSubCategories(
                categoryId,
                cat.subCategories.map { if (it.id == subId) it.copy(name = clean) else it }
            )
        }
    }

    fun deleteSub(subId: String) {
        val cat = _ui.value.category ?: return
        if (cat.subCategories.size <= 1) {
            toast("A category needs at least one sub-category.")
            return
        }
        perform("Sub-category deleted.") {
            repo.saveSubCategories(categoryId, cat.subCategories.filter { it.id != subId })
        }
    }
}

@Composable
fun CategoryDetailScreen(vm: CategoryDetailViewModel, onBack: () -> Unit) {
    val ui by vm.ui.collectAsStateWithLifecycle()
    val host = remember { SnackbarHostState() }
    var showEdit by remember { mutableStateOf(false) }
    var showAddSub by remember { mutableStateOf(false) }
    var subToRename by remember { mutableStateOf<SubCategory?>(null) }
    var subToDelete by remember { mutableStateOf<SubCategory?>(null) }

    LaunchedEffect(Unit) { vm.load() }
    MessageEffect(ui.message, host, vm::consumeMessage)

    ScreenScaffold(title = ui.category?.name ?: "Category", onBack = onBack, snackbarHostState = host) { padding ->
        val cat = ui.category
        when {
            ui.loading -> LoadingBox(Modifier.padding(padding))
            cat == null ->
                MessageBox(ui.error ?: "Category not found.", "Retry", vm::load, Modifier.padding(padding))
            else -> LazyColumn(
                modifier = Modifier.padding(padding).fillMaxSize(),
                contentPadding = PaddingValues(bottom = 24.dp)
            ) {
                item {
                    Card(Modifier.fillMaxWidth().padding(16.dp)) {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(categoryIcon(cat.icon), contentDescription = null)
                                Text(
                                    "  " + cat.name,
                                    style = MaterialTheme.typography.headlineSmall
                                )
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text("Active (visible in the ticket form)", Modifier.weight(1f))
                                Switch(
                                    checked = cat.isActive,
                                    onCheckedChange = { vm.setActive(it) },
                                    enabled = !ui.busy
                                )
                            }
                            OutlinedButton(onClick = { showEdit = true }) { Text("Edit name / icon") }
                        }
                    }
                }
                item {
                    Row(
                        Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "Sub-categories (${cat.subCategories.size})",
                            style = MaterialTheme.typography.titleMedium,
                            modifier = Modifier.weight(1f)
                        )
                        Button(onClick = { showAddSub = true }) { Text("Add") }
                    }
                }
                items(cat.subCategories, key = { it.id }) { sub ->
                    ListItem(
                        headlineContent = { Text(sub.name) },
                        trailingContent = {
                            Row {
                                IconButton(onClick = { subToRename = sub }) {
                                    Icon(Icons.Filled.Edit, contentDescription = "Rename")
                                }
                                IconButton(onClick = { subToDelete = sub }) {
                                    Icon(Icons.Filled.Delete, contentDescription = "Delete")
                                }
                            }
                        }
                    )
                    HorizontalDivider()
                }
            }
        }
    }

    if (showEdit && ui.category != null) {
        CategoryFormDialog(
            title = "Edit category",
            initial = ui.category,
            busy = ui.busy,
            onDismiss = { showEdit = false },
            onSubmit = { n, i -> vm.saveInfo(n, i) { showEdit = false } }
        )
    }
    if (showAddSub) {
        TextInputDialog(
            title = "Add sub-category",
            label = "Name (e.g. Water leakage)",
            confirmLabel = "Add",
            busy = ui.busy,
            onDismiss = { showAddSub = false },
            onConfirm = { vm.addSub(it) { showAddSub = false } }
        )
    }
    subToRename?.let { sub ->
        TextInputDialog(
            title = "Rename sub-category",
            label = "Name",
            initial = sub.name,
            busy = ui.busy,
            onDismiss = { subToRename = null },
            onConfirm = { vm.renameSub(sub.id, it) { subToRename = null } }
        )
    }
    subToDelete?.let { sub ->
        ConfirmDialog(
            title = "Delete \"${sub.name}\"?",
            text = "Existing tickets keep their text. New tickets can no longer pick it.",
            confirmLabel = "Delete",
            onConfirm = { vm.deleteSub(sub.id); subToDelete = null },
            onDismiss = { subToDelete = null }
        )
    }
}