package com.hazem.familyhealth.ui

import com.hazem.familyhealth.BuildConfig
import com.hazem.familyhealth.ui.theme.TajawalFamily
import com.sadaqah.about.SadaqahAboutConfig
import com.sadaqah.about.SadaqahAboutScreen
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavType
import android.net.Uri
import com.hazem.familyhealth.ui.screens.member.ProfileFieldsScreen
import com.hazem.familyhealth.ui.backup.BackupScreen
import com.hazem.familyhealth.ui.security.PinMode
import com.hazem.familyhealth.ui.security.PinSetupScreen
import com.hazem.familyhealth.ui.report.ReportScreen
import com.hazem.familyhealth.data.directory.ContactType
import com.hazem.familyhealth.ui.screens.directory.ContactEditScreen
import com.hazem.familyhealth.ui.screens.directory.ContactPrefill
import androidx.compose.runtime.mutableLongStateOf
import com.hazem.familyhealth.ui.screens.categories.CategoryFieldsScreen
import com.hazem.familyhealth.ui.screens.records.AttachmentViewerScreen
import com.hazem.familyhealth.ui.screens.records.CategoryRecordsScreen
import com.hazem.familyhealth.ui.screens.records.RecordDetailScreen
import com.hazem.familyhealth.ui.screens.records.RecordEditScreen
import com.hazem.familyhealth.ui.screens.records.TagRecordsScreen
import androidx.navigation.navArgument
import com.hazem.familyhealth.ui.screens.member.MemberEditScreen
import com.hazem.familyhealth.ui.screens.member.MemberProfileScreen
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ContactPhone
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.outlined.ContactPhone
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.hazem.familyhealth.R
import com.hazem.familyhealth.data.settings.SettingsRepository
import com.hazem.familyhealth.ui.components.AddRecordSheet
import com.hazem.familyhealth.ui.components.BottomNavItem
import com.hazem.familyhealth.ui.components.CurvedBottomBar
import com.hazem.familyhealth.ui.screens.categories.CategoriesScreen
import com.hazem.familyhealth.ui.screens.directory.DirectoryScreen
import com.hazem.familyhealth.ui.screens.family.FamilyScreen
import com.hazem.familyhealth.ui.screens.home.HomeScreen
import com.hazem.familyhealth.ui.screens.settings.SettingsScreen
import kotlinx.coroutines.launch

object Routes {
    const val HOME = "home"
    const val FAMILY = "family"
    const val CATEGORIES = "categories"
    const val DIRECTORY = "directory"
    const val SETTINGS = "settings"
    const val ABOUT = "about"
    const val MEMBER_EDIT = "member/edit?memberId={memberId}"
    const val MEMBER_PROFILE = "member/{memberId}"

    fun memberEdit(id: Long = 0L) = "member/edit?memberId=$id"
    fun memberProfile(id: Long) = "member/$id"

    const val RECORD_EDIT = "record/edit?recordId={recordId}&memberId={memberId}&categoryId={categoryId}"
    const val RECORD = "record/{recordId}"
    const val VIEWER = "viewer?file={file}&mime={mime}&name={name}"
    const val CATEGORY = "category/{categoryId}"
    const val CATEGORY_FIELDS = "category/{categoryId}/fields"
    const val TAG = "tag?name={name}"

    fun recordNew(memberId: Long, categoryId: Long) = "record/edit?recordId=0&memberId=$memberId&categoryId=$categoryId"
    fun recordEdit(recordId: Long) = "record/edit?recordId=$recordId&memberId=0&categoryId=0"
    fun record(id: Long) = "record/$id"
    fun viewer(file: String, mime: String, name: String) =
        "viewer?file=${Uri.encode(file)}&mime=${Uri.encode(mime)}&name=${Uri.encode(name)}"
    fun category(id: Long) = "category/$id"
    fun categoryFields(id: Long) = "category/$id/fields"
    fun tag(name: String) = "tag?name=${Uri.encode(name)}"

    const val BACKUP = "backup"
    const val PROFILE_FIELDS = "profile/fields"
    const val PIN = "security/pin?mode={mode}"
    fun pin(mode: PinMode) = "security/pin?mode=${mode.name}"

    const val REPORT = "report?memberId={memberId}&tag={tag}"
    fun reportForMember(id: Long) = "report?memberId=$id"
    fun reportForTag(tag: String) = "report?tag=${Uri.encode(tag)}"

    const val CONTACT_EDIT = "contact/edit?id={id}&name={name}&type={type}&spec={spec}&phones={phones}&wa={wa}"
    fun contactEdit(id: Long) = "contact/edit?id=$id"
    fun contactFrom(p: ContactPrefill) =
        "contact/edit?id=0&name=${Uri.encode(p.name)}&type=${p.type.key}&spec=${Uri.encode(p.specialty)}" +
            "&phones=${Uri.encode(p.phones.joinToString("|"))}&wa=${Uri.encode(p.whatsapps.joinToString("|"))}"

    val bottomBarRoutes = setOf(HOME, FAMILY, CATEGORIES, DIRECTORY)
}

@Composable
fun FamilyHealthRoot(settings: SettingsRepository) {
    val navController = rememberNavController()
    val backStack by navController.currentBackStackEntryAsState()
    val currentRoute = backStack?.destination?.route
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    // Add-record sheet: 0 = still to choose
    var showAddSheet by rememberSaveable { mutableStateOf(false) }
    var sheetMemberId by rememberSaveable { mutableLongStateOf(0L) }
    var sheetCategoryId by rememberSaveable { mutableLongStateOf(0L) }
    val app = appContainer()
    val members by app.familyRepository.members.collectAsStateWithLifecycle(initialValue = emptyList())
    val categories by app.recordsRepository.categories.collectAsStateWithLifecycle(initialValue = emptyList())

    /** Opens the record form directly when member and category are known, else the chooser sheet. */
    fun startAddRecord(memberId: Long = 0L, categoryId: Long = 0L) {
        val member = if (memberId != 0L) memberId else members.singleOrNull()?.id ?: 0L
        if (member != 0L && categoryId != 0L) {
            navController.navigate(Routes.recordNew(member, categoryId))
        } else {
            sheetMemberId = memberId
            sheetCategoryId = categoryId
            showAddSheet = true
        }
    }
    val openFile: (String, String, String) -> Unit = { f, m, n -> navController.navigate(Routes.viewer(f, m, n)) }

    val comingSoonText = stringResource(R.string.coming_soon)
    val onComingSoon: () -> Unit = {
        scope.launch {
            snackbarHostState.currentSnackbarData?.dismiss()
            snackbarHostState.showSnackbar(comingSoonText)
        }
    }

    val navItems = listOf(
        BottomNavItem(Routes.HOME, stringResource(R.string.nav_home), Icons.Outlined.Home, Icons.Filled.Home),
        BottomNavItem(Routes.FAMILY, stringResource(R.string.nav_family), Icons.Outlined.Groups, Icons.Filled.Groups),
        BottomNavItem(Routes.CATEGORIES, stringResource(R.string.nav_categories), Icons.Outlined.Dashboard, Icons.Filled.Dashboard),
        BottomNavItem(Routes.DIRECTORY, stringResource(R.string.nav_directory), Icons.Outlined.ContactPhone, Icons.Filled.ContactPhone),
    )

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets(0),
        snackbarHost = { SnackbarHost(snackbarHostState) },
        bottomBar = {
            if (currentRoute in Routes.bottomBarRoutes) {
                CurvedBottomBar(
                    items = navItems,
                    selectedRoute = currentRoute,
                    onItemSelected = { navController.navigateToTab(it.route) },
                    onFabClick = { startAddRecord() },
                )
            }
        },
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = Routes.HOME,
            modifier = Modifier.padding(innerPadding),
            enterTransition = { fadeIn() },
            exitTransition = { fadeOut() },
        ) {
            composable(Routes.HOME) {
                HomeScreen(
                    onOpenSettings = { navController.navigate(Routes.SETTINGS) },
                    onOpenBackup = { navController.navigate(Routes.BACKUP) },
                    onAddMember = { navController.navigate(Routes.memberEdit()) },
                    onOpenMember = { navController.navigate(Routes.memberProfile(it)) },
                    onOpenRecord = { navController.navigate(Routes.record(it)) },
                )
            }
            composable(Routes.FAMILY) {
                FamilyScreen(
                    onAddMember = { navController.navigate(Routes.memberEdit()) },
                    onOpenMember = { navController.navigate(Routes.memberProfile(it)) },
                    onEditMember = { navController.navigate(Routes.memberEdit(it)) },
                )
            }
            composable(
                Routes.MEMBER_EDIT,
                arguments = listOf(navArgument("memberId") { type = NavType.LongType; defaultValue = 0L }),
                enterTransition = { slideInVertically { it / 6 } + fadeIn() },
                popExitTransition = { slideOutVertically { it / 6 } + fadeOut() },
            ) { entry ->
                val id = entry.arguments?.getLong("memberId") ?: 0L
                MemberEditScreen(
                    memberId = id,
                    onEditFields = { navController.navigate(Routes.PROFILE_FIELDS) },
                    onBack = { navController.popBackStack() },
                    onSaved = { savedId ->
                        if (id == 0L) {
                            // New member: open their profile instead of returning to the form's caller
                            navController.navigate(Routes.memberProfile(savedId)) {
                                popUpTo(Routes.MEMBER_EDIT) { inclusive = true }
                            }
                        } else {
                            navController.popBackStack()
                        }
                    },
                )
            }
            composable(
                Routes.MEMBER_PROFILE,
                arguments = listOf(navArgument("memberId") { type = NavType.LongType }),
                enterTransition = { slideInHorizontally { it / 4 } + fadeIn() },
                popExitTransition = { slideOutHorizontally { it / 4 } + fadeOut() },
            ) { entry ->
                val id = entry.arguments?.getLong("memberId") ?: 0L
                MemberProfileScreen(
                    memberId = id,
                    onBack = { navController.popBackStack() },
                    onEdit = { navController.navigate(Routes.memberEdit(id)) },
                    onAddRecord = { startAddRecord(memberId = id) },
                    onOpenRecord = { navController.navigate(Routes.record(it)) },
                    onExport = { navController.navigate(Routes.reportForMember(id)) },
                )
            }
            composable(Routes.CATEGORIES) {
                CategoriesScreen(
                    onOpenCategory = { navController.navigate(Routes.category(it)) },
                    onEditFields = { navController.navigate(Routes.categoryFields(it)) },
                )
            }
            composable(
                Routes.CATEGORY,
                arguments = listOf(navArgument("categoryId") { type = NavType.LongType }),
                enterTransition = { slideInHorizontally { it / 4 } + fadeIn() },
                popExitTransition = { slideOutHorizontally { it / 4 } + fadeOut() },
            ) { entry ->
                val id = entry.arguments?.getLong("categoryId") ?: 0L
                CategoryRecordsScreen(
                    categoryId = id,
                    onBack = { navController.popBackStack() },
                    onOpenRecord = { navController.navigate(Routes.record(it)) },
                    onEditFields = { navController.navigate(Routes.categoryFields(id)) },
                    onAddRecord = { member -> startAddRecord(memberId = member ?: 0L, categoryId = id) },
                )
            }
            composable(
                Routes.CATEGORY_FIELDS,
                arguments = listOf(navArgument("categoryId") { type = NavType.LongType }),
                enterTransition = { slideInHorizontally { it / 4 } + fadeIn() },
                popExitTransition = { slideOutHorizontally { it / 4 } + fadeOut() },
            ) { entry ->
                CategoryFieldsScreen(categoryId = entry.arguments?.getLong("categoryId") ?: 0L, onBack = { navController.popBackStack() })
            }
            composable(
                Routes.RECORD_EDIT,
                arguments = listOf(
                    navArgument("recordId") { type = NavType.LongType; defaultValue = 0L },
                    navArgument("memberId") { type = NavType.LongType; defaultValue = 0L },
                    navArgument("categoryId") { type = NavType.LongType; defaultValue = 0L },
                ),
                enterTransition = { slideInVertically { it / 6 } + fadeIn() },
                popExitTransition = { slideOutVertically { it / 6 } + fadeOut() },
            ) { entry ->
                val args = entry.arguments
                val recordId = args?.getLong("recordId") ?: 0L
                RecordEditScreen(
                    recordId = recordId,
                    memberId = args?.getLong("memberId") ?: 0L,
                    categoryId = args?.getLong("categoryId") ?: 0L,
                    onBack = { navController.popBackStack() },
                    onSaved = { savedId ->
                        if (recordId == 0L) {
                            // New record: show it, without keeping the form in the back stack
                            navController.navigate(Routes.record(savedId)) { popUpTo(Routes.RECORD_EDIT) { inclusive = true } }
                        } else {
                            navController.popBackStack()
                        }
                    },
                    onOpenFile = openFile,
                )
            }
            composable(
                Routes.RECORD,
                arguments = listOf(navArgument("recordId") { type = NavType.LongType }),
                enterTransition = { slideInHorizontally { it / 4 } + fadeIn() },
                popExitTransition = { slideOutHorizontally { it / 4 } + fadeOut() },
            ) { entry ->
                val id = entry.arguments?.getLong("recordId") ?: 0L
                RecordDetailScreen(
                    recordId = id,
                    onBack = { navController.popBackStack() },
                    onEdit = { navController.navigate(Routes.recordEdit(id)) },
                    onOpenRecord = { navController.navigate(Routes.record(it)) },
                    onOpenTag = { navController.navigate(Routes.tag(it)) },
                    onOpenFile = openFile,
                )
            }
            composable(
                Routes.VIEWER,
                arguments = listOf(
                    navArgument("file") { type = NavType.StringType },
                    navArgument("mime") { type = NavType.StringType },
                    navArgument("name") { type = NavType.StringType },
                ),
            ) { entry ->
                val args = entry.arguments
                AttachmentViewerScreen(
                    fileName = args?.getString("file").orEmpty(),
                    mimeType = args?.getString("mime").orEmpty(),
                    displayName = args?.getString("name").orEmpty(),
                    onBack = { navController.popBackStack() },
                )
            }
            composable(
                Routes.TAG,
                arguments = listOf(navArgument("name") { type = NavType.StringType }),
            ) { entry ->
                val tagName = entry.arguments?.getString("name").orEmpty()
                TagRecordsScreen(
                    tag = tagName,
                    onBack = { navController.popBackStack() },
                    onOpenRecord = { navController.navigate(Routes.record(it)) },
                    onExport = { navController.navigate(Routes.reportForTag(tagName)) },
                )
            }
            composable(
                Routes.REPORT,
                arguments = listOf(
                    navArgument("memberId") { type = NavType.LongType; defaultValue = -1L },
                    navArgument("tag") { type = NavType.StringType; nullable = true; defaultValue = null },
                ),
                enterTransition = { slideInVertically { it / 6 } + fadeIn() },
                popExitTransition = { slideOutVertically { it / 6 } + fadeOut() },
            ) { entry ->
                ReportScreen(
                    memberId = entry.arguments?.getLong("memberId")?.takeIf { it > 0 },
                    tag = entry.arguments?.getString("tag"),
                    onBack = { navController.popBackStack() },
                    onPreview = { path, name -> navController.navigate(Routes.viewer(path, "application/pdf", name)) },
                )
            }
            composable(Routes.DIRECTORY) {
                DirectoryScreen(
                    onAddContact = { navController.navigate(Routes.contactEdit(0L)) },
                    onEditContact = { navController.navigate(Routes.contactEdit(it)) },
                    onSaveEntry = { e ->
                        navController.navigate(
                            Routes.contactFrom(ContactPrefill(e.name, e.type, e.specialty.orEmpty(), e.phones, e.whatsapps)),
                        )
                    },
                )
            }
            composable(
                Routes.CONTACT_EDIT,
                arguments = listOf(
                    navArgument("id") { type = NavType.LongType; defaultValue = 0L },
                    navArgument("name") { type = NavType.StringType; defaultValue = "" },
                    navArgument("type") { type = NavType.StringType; defaultValue = "doctor" },
                    navArgument("spec") { type = NavType.StringType; defaultValue = "" },
                    navArgument("phones") { type = NavType.StringType; defaultValue = "" },
                    navArgument("wa") { type = NavType.StringType; defaultValue = "" },
                ),
                enterTransition = { slideInVertically { it / 6 } + fadeIn() },
                popExitTransition = { slideOutVertically { it / 6 } + fadeOut() },
            ) { entry ->
                val a = entry.arguments
                fun list(key: String) = a?.getString(key).orEmpty().split('|').map { it.trim() }.filter { it.isNotEmpty() }
                ContactEditScreen(
                    contactId = a?.getLong("id") ?: 0L,
                    prefill = ContactPrefill(
                        name = a?.getString("name").orEmpty(),
                        type = ContactType.fromKey(a?.getString("type")),
                        specialty = a?.getString("spec").orEmpty(),
                        phones = list("phones"),
                        whatsapps = list("wa"),
                    ),
                    onBack = { navController.popBackStack() },
                )
            }
            composable(
                Routes.SETTINGS,
                enterTransition = { slideInHorizontally { it } + fadeIn() },
                popExitTransition = { slideOutHorizontally { it } + fadeOut() },
            ) {
                SettingsScreen(
                    settings = settings,
                    onBack = { navController.popBackStack() },
                    onPinFlow = { navController.navigate(Routes.pin(it)) },
                    onOpenBackup = { navController.navigate(Routes.BACKUP) },
                    onOpenAbout = { navController.navigate(Routes.ABOUT) },
                )
            }
            // شاشة «عن المبادرة» (مبادرة صدقة التقنية الخيرية)
            composable(Routes.ABOUT) {
                SadaqahAboutScreen(
                    config = SadaqahAboutConfig(
                        appName = "FamilyHealth",
                        appVersion = BuildConfig.VERSION_NAME,
                        charterUrl = "https://sadaqah-tech.github.io/#charter",
                        privacyPolicyUrl = "https://hazem-elkashef.github.io/familyhealth/privacy.html",
                        sourceCodeUrl = "https://github.com/hazem-elkashef/familyhealth",
                        contactEmail = "hazem.elkashef@gmail.com",
                    ),
                    onBack = { navController.popBackStack() },
                    fontFamily = TajawalFamily,
                )
            }
            composable(
                Routes.PROFILE_FIELDS,
                enterTransition = { slideInHorizontally { it / 4 } + fadeIn() },
                popExitTransition = { slideOutHorizontally { it / 4 } + fadeOut() },
            ) {
                ProfileFieldsScreen(onBack = { navController.popBackStack() })
            }
            composable(
                Routes.BACKUP,
                enterTransition = { slideInHorizontally { it / 4 } + fadeIn() },
                popExitTransition = { slideOutHorizontally { it / 4 } + fadeOut() },
            ) {
                BackupScreen(onBack = { navController.popBackStack() })
            }
            composable(
                Routes.PIN,
                arguments = listOf(navArgument("mode") { type = NavType.StringType; defaultValue = PinMode.SET.name }),
                enterTransition = { slideInVertically { it / 6 } + fadeIn() },
                popExitTransition = { slideOutVertically { it / 6 } + fadeOut() },
            ) { entry ->
                val mode = runCatching { PinMode.valueOf(entry.arguments?.getString("mode").orEmpty()) }.getOrDefault(PinMode.SET)
                PinSetupScreen(mode = mode, onDone = { navController.popBackStack() }, onBack = { navController.popBackStack() })
            }
        }
    }

    if (showAddSheet) {
        AddRecordSheet(
            members = members,
            categories = categories,
            preselectedMemberId = sheetMemberId,
            preselectedCategoryId = sheetCategoryId,
            onDismiss = { showAddSheet = false },
            onAddMember = {
                showAddSheet = false
                navController.navigate(Routes.memberEdit())
            },
            onChosen = { memberId, categoryId ->
                showAddSheet = false
                navController.navigate(Routes.recordNew(memberId, categoryId))
            },
        )
    }
}

/** Standard bottom-tab navigation: one copy of each tab, state saved and restored. */
private fun NavHostController.navigateToTab(route: String) {
    navigate(route) {
        popUpTo(graph.findStartDestination().id) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}
