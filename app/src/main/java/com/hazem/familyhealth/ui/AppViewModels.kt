package com.hazem.familyhealth.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.hazem.familyhealth.FamilyHealthApp

@Composable
fun appContainer(): FamilyHealthApp = LocalContext.current.applicationContext as FamilyHealthApp

/** Creates a ViewModel with access to the app container, scoped to the current screen. */
@Composable
inline fun <reified VM : ViewModel> appViewModel(
    key: String? = null,
    crossinline create: (FamilyHealthApp) -> VM,
): VM {
    val app = appContainer()
    return viewModel(key = key, factory = viewModelFactory { initializer { create(app) } })
}
