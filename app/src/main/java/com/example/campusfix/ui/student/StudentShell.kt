package com.example.campusfix.ui.student

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ConfirmationNumber
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.RateReview
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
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
import com.example.campusfix.ui.common.vmFactory

private object StudentRoutes {
    const val HOME = "student_home_tab"
    const val TICKETS = "student_tickets"
    const val SURVEYS = "student_surveys"
    const val PROFILE = "student_profile"
    const val NEW_TICKET = "student_new_ticket?blockId={blockId}&roomId={roomId}"
    const val TICKET_DETAIL = "student_ticket/{ticketId}"
    const val CHANGE_PASSWORD = "student_change_password"
    const val TAKE_SURVEY = "student_survey/{surveyId}"
    const val NOTIFICATIONS = "student_notifications"

    fun newTicket(blockId: String = "", roomId: String = "") =
        "student_new_ticket?blockId=$blockId&roomId=$roomId"

    fun ticketDetail(id: String) = "student_ticket/$id"
    fun takeSurvey(id: String) = "student_survey/$id"
}

private data class StudentTab(val route: String, val label: String, val icon: ImageVector)

private val studentTabs = listOf(
    StudentTab(StudentRoutes.HOME, "Home", Icons.Filled.Home),
    StudentTab(StudentRoutes.TICKETS, "My tickets", Icons.Filled.ConfirmationNumber),
    StudentTab(StudentRoutes.SURVEYS, "Feedback", Icons.Filled.RateReview),
    StudentTab(StudentRoutes.PROFILE, "Profile", Icons.Filled.Person)
)

private val studentTopLevel = studentTabs.map { it.route }.toSet()

@Composable
fun StudentShell(
    user: AppUser,
    container: AppContainer,
    onLogout: () -> Unit
) {
    val nav = rememberNavController()
    val backStack by nav.currentBackStackEntryAsState()
    val currentRoute = backStack?.destination?.route
    val context = LocalContext.current

    // One live ticket list shared by the Home and My tickets tabs.
    val ticketsVm: MyTicketsViewModel = viewModel(
        factory = vmFactory { MyTicketsViewModel(user.uid, container.ticketRepo) }
    )
    val announcementsVm: AnnouncementsViewModel = viewModel(
        factory = vmFactory { AnnouncementsViewModel(user, container.announcementRepo) }
    )
    val announcements by announcementsVm.items.collectAsStateWithLifecycle()
    LaunchedEffect(Unit) { announcementsVm.refresh() }

    val qrVm: QrScannerViewModel = viewModel(
        factory = vmFactory { QrScannerViewModel(user, container.masterDataRepo) }
    )
    val qrUi by qrVm.ui.collectAsStateWithLifecycle()

    val notifVm: NotificationsViewModel = viewModel(
        factory = vmFactory { NotificationsViewModel(container.appContext, user.uid, container.notificationRepo) }
    )
    val notifUi by notifVm.ui.collectAsStateWithLifecycle()

    val sosVm: SosViewModel = viewModel(
        factory = vmFactory { SosViewModel(user, container.masterDataRepo, container.ticketRepo) }
    )
    var showSos by remember { mutableStateOf(false) }

    Scaffold(
        contentWindowInsets = WindowInsets.navigationBars,
        bottomBar = {
            if (currentRoute in studentTopLevel) {
                NavigationBar {
                    studentTabs.forEach { tab ->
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
            startDestination = StudentRoutes.HOME,
            modifier = Modifier.padding(innerPadding)
        ) {
            composable(StudentRoutes.HOME) {
                StudentHomeTab(
                    user = user,
                    vm = ticketsVm,
                    onNewTicket = { nav.navigate(StudentRoutes.newTicket()) },
                    onScanQr = {
                        qrVm.scan(context) { b, r ->
                            nav.navigate(StudentRoutes.newTicket(b, r))
                        }
                    },
                    onSos = { showSos = true },
                    onOpenTicket = { id -> nav.navigate(StudentRoutes.ticketDetail(id)) },
                    onSeeAll = {
                        nav.navigate(StudentRoutes.TICKETS) {
                            popUpTo(nav.graph.findStartDestination().id) { saveState = true }
                            launchSingleTop = true
                            restoreState = true
                        }
                    },
                    announcements = announcements,
                    actions = {
                        NotificationBellAction(notifUi.unreadCount) {
                            nav.navigate(StudentRoutes.NOTIFICATIONS)
                        }
                    }
                )
            }

            composable(StudentRoutes.NOTIFICATIONS) {
                NotificationsScreen(
                    vm = notifVm,
                    onBack = { nav.popBackStack() },
                    onOpenTicket = { id -> nav.navigate(StudentRoutes.ticketDetail(id)) }
                )
            }

            composable(StudentRoutes.TICKETS) {
                MyTicketsTab(
                    vm = ticketsVm,
                    onNewTicket = { nav.navigate(StudentRoutes.newTicket()) },
                    onOpenTicket = { id -> nav.navigate(StudentRoutes.ticketDetail(id)) }
                )
            }

            composable(StudentRoutes.SURVEYS) {
                val vm: SurveysTabViewModel = viewModel(
                    factory = vmFactory { SurveysTabViewModel(user, container.surveyRepo) }
                )
                SurveysTab(vm = vm, onOpenSurvey = { id -> nav.navigate(StudentRoutes.takeSurvey(id)) })
            }

            composable(
                route = StudentRoutes.TAKE_SURVEY,
                arguments = listOf(navArgument("surveyId") { type = NavType.StringType })
            ) { entry ->
                val id = entry.arguments?.getString("surveyId").orEmpty()
                val vm: TakeSurveyViewModel = viewModel(
                    key = "take_survey_$id",
                    factory = vmFactory { TakeSurveyViewModel(id, user, container.surveyRepo) }
                )
                TakeSurveyScreen(vm = vm, onBack = { nav.popBackStack() })
            }

            composable(StudentRoutes.PROFILE) {
                ProfileScreen(
                    user = user,
                    onChangePassword = { nav.navigate(StudentRoutes.CHANGE_PASSWORD) },
                    onLogout = onLogout,
                    prefsRepo = container.prefsRepo
                )
            }

            composable(StudentRoutes.CHANGE_PASSWORD) {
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

            composable(
                route = StudentRoutes.NEW_TICKET,
                arguments = listOf(
                    navArgument("blockId") { type = NavType.StringType; defaultValue = "" },
                    navArgument("roomId") { type = NavType.StringType; defaultValue = "" }
                )
            ) { entry ->
                val b = entry.arguments?.getString("blockId").orEmpty()
                val r = entry.arguments?.getString("roomId").orEmpty()
                val vm: CreateTicketViewModel = viewModel(
                    key = "new_ticket_${b}_$r",
                    factory = vmFactory {
                        CreateTicketViewModel(
                            container.appContext,
                            user,
                            container.masterDataRepo,
                            container.ticketRepo,
                            container.triageService,
                            container.draftRepo,
                            initialBlockId = b.ifBlank { null },
                            initialRoomId = r.ifBlank { null }
                        )
                    }
                )
                CreateTicketScreen(
                    vm = vm,
                    onClose = { nav.popBackStack() },
                    onViewTicket = { id ->
                        nav.navigate(StudentRoutes.ticketDetail(id)) {
                            popUpTo(StudentRoutes.NEW_TICKET) { inclusive = true }
                        }
                    },
                    onScan = { qrVm.scan(context) { b, r -> vm.applyScanned(b, r) } }
                )
            }

            composable(
                route = StudentRoutes.TICKET_DETAIL,
                arguments = listOf(navArgument("ticketId") { type = NavType.StringType })
            ) { entry ->
                val ticketId = entry.arguments?.getString("ticketId").orEmpty()
                val vm: TicketDetailViewModel = viewModel(
                    key = "ticket_$ticketId",
                    factory = vmFactory { TicketDetailViewModel(ticketId, user, container.ticketRepo) }
                )
                TicketDetailScreen(vm = vm, user = user, onBack = { nav.popBackStack() })
            }
        }
    }

    if (showSos) {
        SosDialog(
            user = user,
            vm = sosVm,
            onDismiss = { showSos = false },
            onOpenTicket = { id ->
                showSos = false
                nav.navigate(StudentRoutes.ticketDetail(id))
            }
        )
    }

    if (qrUi.blockedTitle != null) {
        AlertDialog(
            onDismissRequest = qrVm::dismissDialog,
            title = { Text(qrUi.blockedTitle!!) },
            text = { Text(qrUi.blockedReason.orEmpty()) },
            confirmButton = {
                TextButton(onClick = qrVm::dismissDialog) { Text("OK") }
            }
        )
    }
}