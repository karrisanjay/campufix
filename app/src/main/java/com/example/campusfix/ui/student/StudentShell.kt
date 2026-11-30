package com.example.campusfix.ui.student

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ConfirmationNumber
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.RateReview
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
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
import com.example.campusfix.ui.common.MessageBox
import com.example.campusfix.ui.common.ProfileScreen
import com.example.campusfix.ui.common.ScreenScaffold
import com.example.campusfix.ui.common.vmFactory
import androidx.lifecycle.compose.collectAsStateWithLifecycle

private object StudentRoutes {
    const val HOME = "student_home_tab"
    const val TICKETS = "student_tickets"
    const val SURVEYS = "student_surveys"
    const val PROFILE = "student_profile"
    const val NEW_TICKET = "student_new_ticket"
    const val TICKET_DETAIL = "student_ticket/{ticketId}"
    const val CHANGE_PASSWORD = "student_change_password"

    fun ticketDetail(id: String) = "student_ticket/$id"
    const val TAKE_SURVEY = "student_survey/{surveyId}"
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

    // One live ticket list shared by the Home and My tickets tabs.
    val ticketsVm: MyTicketsViewModel = viewModel(
        factory = vmFactory { MyTicketsViewModel(user.uid, container.ticketRepo) }
    )
    val announcementsVm: AnnouncementsViewModel = viewModel(
        factory = vmFactory { AnnouncementsViewModel(user, container.announcementRepo) }
    )
    val announcements by announcementsVm.items.collectAsStateWithLifecycle()
    androidx.compose.runtime.LaunchedEffect(Unit) { announcementsVm.refresh() }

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
                    onNewTicket = { nav.navigate(StudentRoutes.NEW_TICKET) },
                    onOpenTicket = { id -> nav.navigate(StudentRoutes.ticketDetail(id)) },
                    onSeeAll = {
                        nav.navigate(StudentRoutes.TICKETS) {
                            popUpTo(nav.graph.findStartDestination().id) { saveState = true }
                            launchSingleTop = true
                            restoreState = true
                        }
                    },
                    announcements = announcements
                )
            }

            composable(StudentRoutes.TICKETS) {
                MyTicketsTab(
                    vm = ticketsVm,
                    onNewTicket = { nav.navigate(StudentRoutes.NEW_TICKET) },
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
                    onLogout = onLogout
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

            composable(StudentRoutes.NEW_TICKET) {
                val vm: CreateTicketViewModel = viewModel(
                    factory = vmFactory {
                        CreateTicketViewModel(
                            container.appContext, user, container.masterDataRepo,
                            container.ticketRepo, container.triageService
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
                    }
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
}