package com.example.campusfix.ui.admin

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Apartment
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.ConfirmationNumber
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Engineering
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.campusfix.AppContainer
import com.example.campusfix.data.model.AppUser
import com.example.campusfix.ui.auth.ChangePasswordScreen
import com.example.campusfix.ui.auth.ChangePasswordViewModel
import com.example.campusfix.ui.common.NotificationBellAction
import com.example.campusfix.ui.common.NotificationsScreen
import com.example.campusfix.ui.common.NotificationsViewModel
import com.example.campusfix.ui.common.ProfileScreen
import com.example.campusfix.ui.common.ScreenScaffold
import com.example.campusfix.ui.common.vmFactory
import com.example.campusfix.ui.student.TicketDetailViewModel
import com.example.campusfix.util.AppResult
import com.example.campusfix.util.LocalNotifier

private object AdminRoutes {
    const val DASHBOARD = "admin_dashboard"
    const val TICKETS = "admin_tickets"
    const val MANAGE = "admin_manage"
    const val PROFILE = "admin_profile"

    const val BLOCKS = "admin_blocks"
    const val BLOCK_DETAIL = "admin_block/{blockId}"
    const val CATEGORIES = "admin_categories"
    const val CATEGORY_DETAIL = "admin_category/{categoryId}"
    const val SLA = "admin_sla"
    const val TECHNICIANS = "admin_technicians"
    const val CREATE_TECHNICIAN = "admin_create_technician"
    const val STUDENTS = "admin_students"
    const val CHANGE_PASSWORD = "admin_change_password"
    const val TICKET_DETAIL = "admin_ticket/{ticketId}"
    const val AUDIT = "admin_audit"
    const val SURVEYS = "admin_surveys"
    const val SURVEY_CREATE = "admin_survey_create"
    const val SURVEY_RESULTS = "admin_survey/{surveyId}"
    const val OFFICE_FEEDBACK = "admin_office_feedback"
    const val ANNOUNCEMENTS = "admin_announcements"
    const val QR_CODES = "admin_qr_codes"
    const val NOTIFICATIONS = "admin_notifications"
    fun ticketDetail(id: String) = "admin_ticket/$id"
    fun blockDetail(id: String) = "admin_block/$id"
    fun categoryDetail(id: String) = "admin_category/$id"
    fun surveyResults(id: String) = "admin_survey/$id"
}

private data class AdminTab(val route: String, val label: String, val icon: ImageVector)

private val adminTabs = listOf(
    AdminTab(AdminRoutes.DASHBOARD, "Dashboard", Icons.Filled.Dashboard),
    AdminTab(AdminRoutes.TICKETS, "Tickets", Icons.Filled.ConfirmationNumber),
    AdminTab(AdminRoutes.MANAGE, "Manage", Icons.Filled.Settings),
    AdminTab(AdminRoutes.PROFILE, "Profile", Icons.Filled.Person)
)

private val topLevelRoutes = adminTabs.map { it.route }.toSet()

@Composable
fun AdminShell(
    user: AppUser,
    container: AppContainer,
    onLogout: () -> Unit
) {
    val nav = rememberNavController()
    val backStack by nav.currentBackStackEntryAsState()
    val currentRoute = backStack?.destination?.route

    val notifVm: NotificationsViewModel = viewModel(
        factory = vmFactory { NotificationsViewModel(container.appContext, user.uid, container.notificationRepo) }
    )
    val notifUi by notifVm.ui.collectAsStateWithLifecycle()



    Scaffold(
        contentWindowInsets = WindowInsets.navigationBars,
        bottomBar = {
            if (currentRoute in topLevelRoutes) {
                NavigationBar {
                    adminTabs.forEach { tab ->
                        NavigationBarItem(
                            selected = currentRoute == tab.route,
                            onClick = {
                                nav.navigate(tab.route) {
                                    popUpTo(nav.graph.findStartDestination().id) { saveState = true }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            icon = { Icon(tab.icon, contentDescription = tab.label) },
                            label = { Text(tab.label) }
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = nav,
            startDestination = AdminRoutes.DASHBOARD,
            modifier = Modifier.padding(innerPadding)
        ) {
            composable(AdminRoutes.DASHBOARD) {
                val vm: AdminDashboardViewModel = viewModel(
                    factory = vmFactory { AdminDashboardViewModel(container.appContext, container.adminTicketRepo) }
                )
                AdminDashboardScreen(
                    vm = vm,
                    adminName = user.name,
                    onOpenTickets = {
                        nav.navigate(AdminRoutes.TICKETS) {
                            popUpTo(nav.graph.findStartDestination().id) { saveState = true }
                            launchSingleTop = true
                            restoreState = true
                        }
                    },
                    actions = {
                        NotificationBellAction(notifUi.unreadCount) {
                            nav.navigate(AdminRoutes.NOTIFICATIONS)
                        }
                    }
                )
            }

            composable(AdminRoutes.NOTIFICATIONS) {
                NotificationsScreen(
                    vm = notifVm,
                    onBack = { nav.popBackStack() },
                    onOpenTicket = { id -> nav.navigate(AdminRoutes.ticketDetail(id)) }
                )
            }

            composable(AdminRoutes.TICKETS) {
                val vm: AdminTicketsViewModel = viewModel(
                    factory = vmFactory { AdminTicketsViewModel(user, container.adminTicketRepo) }
                )
                AdminTicketsScreen(
                    vm = vm,
                    onOpenTicket = { id -> nav.navigate(AdminRoutes.ticketDetail(id)) }
                )
            }

            composable(AdminRoutes.ANNOUNCEMENTS) {
                val vm: AnnouncementsAdminViewModel = viewModel(
                    factory = vmFactory {
                        AnnouncementsAdminViewModel(user, container.announcementRepo, container.masterDataRepo)
                    }
                )
                AnnouncementsAdminScreen(vm = vm, onBack = { nav.popBackStack() })
            }

            composable(AdminRoutes.QR_CODES) {
                val vm: QrCodesViewModel = viewModel(factory = vmFactory { QrCodesViewModel(container.masterDataRepo) })
                QrCodesScreen(vm = vm, onBack = { nav.popBackStack() })
            }

            composable(
                route = AdminRoutes.TICKET_DETAIL,
                arguments = listOf(navArgument("ticketId") { type = NavType.StringType })
            ) { entry ->
                val ticketId = entry.arguments?.getString("ticketId").orEmpty()
                val detailVm: TicketDetailViewModel = viewModel(
                    key = "admin_detail_$ticketId",
                    factory = vmFactory { TicketDetailViewModel(ticketId, user, container.ticketRepo) }
                )
                val actionsVm: AdminTicketActionsViewModel = viewModel(
                    key = "admin_actions_$ticketId",
                    factory = vmFactory {
                        AdminTicketActionsViewModel(
                            user, container.adminTicketRepo, container.userAdminRepo, container.masterDataRepo
                        )
                    }
                )
                AdminTicketDetailScreen(
                    detailVm = detailVm,
                    actionsVm = actionsVm,
                    admin = user,
                    onBack = { nav.popBackStack() }
                )
            }

            composable(AdminRoutes.AUDIT) {
                val vm: AuditLogViewModel = viewModel(
                    factory = vmFactory { AuditLogViewModel(container.auditRepo) }
                )
                AuditLogScreen(vm = vm, onBack = { nav.popBackStack() })
            }

            composable(AdminRoutes.MANAGE) {
                AdminManageScreen(
                    onBlocks = { nav.navigate(AdminRoutes.BLOCKS) },
                    onCategories = { nav.navigate(AdminRoutes.CATEGORIES) },
                    onSla = { nav.navigate(AdminRoutes.SLA) },
                    onTechnicians = { nav.navigate(AdminRoutes.TECHNICIANS) },
                    onStudents = { nav.navigate(AdminRoutes.STUDENTS) },
                    onAudit = { nav.navigate(AdminRoutes.AUDIT) },
                    onSurveys = { nav.navigate(AdminRoutes.SURVEYS) },
                    onOfficeFeedback = { nav.navigate(AdminRoutes.OFFICE_FEEDBACK) },
                    onAnnouncements = { nav.navigate(AdminRoutes.ANNOUNCEMENTS) },
                    onQrCodes = { nav.navigate(AdminRoutes.QR_CODES) }
                )
            }

            composable(AdminRoutes.PROFILE) {
                ProfileScreen(
                    user = user,
                    onChangePassword = { nav.navigate(AdminRoutes.CHANGE_PASSWORD) },
                    onLogout = onLogout,
                    prefsRepo = container.prefsRepo
                )
            }

            composable(AdminRoutes.CHANGE_PASSWORD) {
                val vm: ChangePasswordViewModel = viewModel(
                    factory = vmFactory { ChangePasswordViewModel(container.authRepo) }
                )
                ChangePasswordScreen(
                    vm = vm,
                    userName = user.name,
                    forced = false,
                    onDone = { nav.popBackStack() },
                    onLogout = onLogout,
                    onBack = { nav.popBackStack() }
                )
            }

            // ------------------------------------------------ master data

            composable(AdminRoutes.BLOCKS) {
                val vm: BlocksViewModel = viewModel(
                    factory = vmFactory { BlocksViewModel(container.masterDataRepo) }
                )
                BlocksScreen(
                    vm = vm,
                    onBack = { nav.popBackStack() },
                    onOpenBlock = { id -> nav.navigate(AdminRoutes.blockDetail(id)) }
                )
            }

            composable(
                route = AdminRoutes.BLOCK_DETAIL,
                arguments = listOf(navArgument("blockId") { type = NavType.StringType })
            ) { entry ->
                val blockId = entry.arguments?.getString("blockId").orEmpty()
                val vm: BlockDetailViewModel = viewModel(
                    key = "block_$blockId",
                    factory = vmFactory { BlockDetailViewModel(blockId, container.masterDataRepo) }
                )
                BlockDetailScreen(vm = vm, onBack = { nav.popBackStack() })
            }

            composable(AdminRoutes.CATEGORIES) {
                val vm: CategoriesViewModel = viewModel(
                    factory = vmFactory { CategoriesViewModel(container.masterDataRepo) }
                )
                CategoriesScreen(
                    vm = vm,
                    onBack = { nav.popBackStack() },
                    onOpen = { id -> nav.navigate(AdminRoutes.categoryDetail(id)) }
                )
            }

            composable(
                route = AdminRoutes.CATEGORY_DETAIL,
                arguments = listOf(navArgument("categoryId") { type = NavType.StringType })
            ) { entry ->
                val catId = entry.arguments?.getString("categoryId").orEmpty()
                val vm: CategoryDetailViewModel = viewModel(
                    key = "category_$catId",
                    factory = vmFactory { CategoryDetailViewModel(catId, container.masterDataRepo) }
                )
                CategoryDetailScreen(vm = vm, onBack = { nav.popBackStack() })
            }

            composable(AdminRoutes.SLA) {
                val vm: SlaViewModel = viewModel(
                    factory = vmFactory { SlaViewModel(container.masterDataRepo) }
                )
                SlaScreen(vm = vm, onBack = { nav.popBackStack() })
            }

            // ------------------------------------------------------ users

            composable(AdminRoutes.TECHNICIANS) {
                val vm: TechniciansViewModel = viewModel(
                    factory = vmFactory {
                        TechniciansViewModel(container.userAdminRepo, container.masterDataRepo)
                    }
                )
                TechniciansScreen(
                    vm = vm,
                    onBack = { nav.popBackStack() },
                    onAdd = { nav.navigate(AdminRoutes.CREATE_TECHNICIAN) }
                )
            }

            composable(AdminRoutes.CREATE_TECHNICIAN) {
                val vm: CreateTechnicianViewModel = viewModel(
                    factory = vmFactory {
                        CreateTechnicianViewModel(container.userAdminRepo, container.masterDataRepo)
                    }
                )
                CreateTechnicianScreen(vm = vm, onBack = { nav.popBackStack() })
            }

            composable(AdminRoutes.STUDENTS) {
                val vm: StudentsViewModel = viewModel(
                    factory = vmFactory { StudentsViewModel(container.userAdminRepo, container.masterDataRepo) }
                )
                StudentsScreen(vm = vm, onBack = { nav.popBackStack() })
            }

            composable(AdminRoutes.SURVEYS) {
                val vm: SurveysViewModel = viewModel(factory = vmFactory { SurveysViewModel(container.surveyRepo) })
                SurveysScreen(
                    vm = vm, onBack = { nav.popBackStack() },
                    onCreate = { nav.navigate(AdminRoutes.SURVEY_CREATE) },
                    onOpen = { id -> nav.navigate(AdminRoutes.surveyResults(id)) }
                )
            }

            composable(AdminRoutes.SURVEY_CREATE) {
                val vm: CreateSurveyViewModel = viewModel(
                    factory = vmFactory { CreateSurveyViewModel(user, container.surveyRepo, container.masterDataRepo) }
                )
                CreateSurveyScreen(vm = vm, onBack = { nav.popBackStack() })
            }

            composable(
                route = AdminRoutes.SURVEY_RESULTS,
                arguments = listOf(navArgument("surveyId") { type = NavType.StringType })
            ) { entry ->
                val id = entry.arguments?.getString("surveyId").orEmpty()
                val vm: SurveyResultsViewModel = viewModel(
                    key = "survey_$id",
                    factory = vmFactory { SurveyResultsViewModel(id, user, container.surveyRepo) }
                )
                SurveyResultsScreen(vm = vm, onBack = { nav.popBackStack() })
            }

            composable(AdminRoutes.OFFICE_FEEDBACK) {
                val vm: OfficeFeedbackViewModel = viewModel(
                    factory = vmFactory { OfficeFeedbackViewModel(container.surveyRepo) }
                )
                OfficeFeedbackScreen(vm = vm, onBack = { nav.popBackStack() })
            }
        }
    }
}

@Composable
private fun AdminManageScreen(
    onBlocks: () -> Unit,
    onCategories: () -> Unit,
    onSla: () -> Unit,
    onTechnicians: () -> Unit,
    onStudents: () -> Unit,
    onAudit: () -> Unit,
    onSurveys: () -> Unit,
    onOfficeFeedback: () -> Unit,
    onAnnouncements: () -> Unit,
    onQrCodes: () -> Unit
) {
    ScreenScaffold(title = "Manage") { padding ->
        LazyColumn(Modifier.padding(padding).fillMaxSize()) {
            item {
                ManageRow(
                    icon = Icons.Filled.Apartment,
                    title = "Blocks & areas",
                    subtitle = "Hostels, academic blocks, floors, rooms and common areas",
                    onClick = onBlocks
                )
                HorizontalDivider()
            }
            item {
                ManageRow(
                    icon = Icons.Filled.Category,
                    title = "Categories",
                    subtitle = "Issue categories, sub-categories and default taxonomy",
                    onClick = onCategories
                )
                HorizontalDivider()
            }
            item {
                ManageRow(
                    icon = Icons.Filled.Schedule,
                    title = "SLA settings",
                    subtitle = "Resolution hour limits per priority",
                    onClick = onSla
                )
                HorizontalDivider()
            }
            item {
                ManageRow(
                    icon = Icons.Filled.Engineering,
                    title = "Technicians",
                    subtitle = "Create technician logins, edit skills and active status",
                    onClick = onTechnicians
                )
                HorizontalDivider()
            }
            item {
                ManageRow(
                    icon = Icons.Filled.People,
                    title = "Students",
                    subtitle = "Search registered students and manage account access",
                    onClick = onStudents
                )
                HorizontalDivider()
            }
            item {
                ManageRow(
                    icon = Icons.Filled.Schedule,
                    title = "Audit log",
                    subtitle = "Who changed what, and when",
                    onClick = onAudit
                )
                HorizontalDivider()
            }
            item {
                ManageRow(
                    icon = Icons.Filled.Schedule,
                    title = "Surveys",
                    subtitle = "Create surveys and see the results",
                    onClick = onSurveys
                )
                HorizontalDivider()
            }
            item {
                ManageRow(
                    icon = Icons.Filled.People,
                    title = "Student feedback",
                    subtitle = "Messages students sent to the office",
                    onClick = onOfficeFeedback
                )
                HorizontalDivider()
            }
            item {
                ManageRow(
                    icon = Icons.Filled.Schedule,
                    title = "Notices & outages",
                    subtitle = "Tell students about water, power or Wi-Fi outages",
                    onClick = onAnnouncements
                )
                HorizontalDivider()
            }
            item {
                ManageRow(
                    icon = Icons.Filled.QrCode2,
                    title = "Room QR codes",
                    subtitle = "Generate and share printable QR posters",
                    onClick = onQrCodes
                )
                HorizontalDivider()
            }
        }
    }
}

@Composable
private fun ManageRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    ListItem(
        leadingContent = { Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
        headlineContent = { Text(title) },
        supportingContent = { Text(subtitle) },
        trailingContent = {
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null)
        },
        modifier = Modifier.clickable(onClick = onClick)
    )
}