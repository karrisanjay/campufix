package com.example.campusfix.ui.technician

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Insights
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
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
import com.example.campusfix.ui.student.TicketDetailViewModel

private object TechRoutes {
    const val TASKS = "tech_tasks"
    const val HISTORY = "tech_history"
    const val STATS = "tech_stats"
    const val PROFILE = "tech_profile"
    const val CHANGE_PASSWORD = "tech_change_password"
    const val DETAIL = "tech_task/{ticketId}"
    const val NOTIFICATIONS = "tech_notifications"
    fun detail(id: String) = "tech_task/$id"
}

private data class TechTab(val route: String, val label: String, val icon: ImageVector)

private val techTabs = listOf(
    TechTab(TechRoutes.TASKS, "Tasks", Icons.Filled.Build),
    TechTab(TechRoutes.HISTORY, "History", Icons.Filled.History),
    TechTab(TechRoutes.STATS, "Stats", Icons.Filled.Insights),
    TechTab(TechRoutes.PROFILE, "Profile", Icons.Filled.Person)
)
private val techTopLevel = techTabs.map { it.route }.toSet()

@Composable
fun TechnicianShell(user: AppUser, container: AppContainer, onLogout: () -> Unit) {
    val nav = rememberNavController()
    val backStack by nav.currentBackStackEntryAsState()
    val currentRoute = backStack?.destination?.route

    val tasksVm: TechnicianTasksViewModel = viewModel(
        factory = vmFactory { TechnicianTasksViewModel(user, container.technicianRepo) }
    )
    val notifVm: NotificationsViewModel = viewModel(
        factory = vmFactory { NotificationsViewModel(container.appContext, user.uid, container.notificationRepo) }
    )
    val notifUi by notifVm.ui.collectAsStateWithLifecycle()

    Scaffold(
        contentWindowInsets = WindowInsets.navigationBars,
        bottomBar = {
            if (currentRoute in techTopLevel) {
                NavigationBar {
                    techTabs.forEach { tab ->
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
    ) { inner ->
        NavHost(
            navController = nav,
            startDestination = TechRoutes.TASKS,
            modifier = Modifier.padding(inner)
        ) {
            composable(TechRoutes.TASKS) {
                TechnicianTasksTab(
                    user = user,
                    vm = tasksVm,
                    onOpen = { id -> nav.navigate(TechRoutes.detail(id)) },
                    actions = {
                        NotificationBellAction(notifUi.unreadCount) {
                            nav.navigate(TechRoutes.NOTIFICATIONS)
                        }
                    }
                )
            }
            composable(TechRoutes.NOTIFICATIONS) {
                NotificationsScreen(
                    vm = notifVm,
                    onBack = { nav.popBackStack() },
                    onOpenTicket = { id -> nav.navigate(TechRoutes.detail(id)) }
                )
            }
            composable(TechRoutes.HISTORY) {
                TechnicianHistoryTab(tasksVm) { id -> nav.navigate(TechRoutes.detail(id)) }
            }
            composable(TechRoutes.STATS) { TechnicianStatsTab(tasksVm) }
            composable(TechRoutes.PROFILE) {
                ProfileScreen(
                    user = user,
                    onChangePassword = { nav.navigate(TechRoutes.CHANGE_PASSWORD) },
                    onLogout = onLogout,
                    prefsRepo = container.prefsRepo
                )
            }
            composable(TechRoutes.CHANGE_PASSWORD) {
                val vm: ChangePasswordViewModel = viewModel(
                    factory = vmFactory { ChangePasswordViewModel(container.authRepo) }
                )
                ChangePasswordScreen(
                    vm = vm, userName = user.name, forced = false,
                    onDone = { nav.popBackStack() }, onLogout = onLogout, onBack = { nav.popBackStack() }
                )
            }

            composable(
                route = TechRoutes.DETAIL,
                arguments = listOf(navArgument("ticketId") { type = NavType.StringType })
            ) { entry ->
                val ticketId = entry.arguments?.getString("ticketId").orEmpty()
                val detailVm: TicketDetailViewModel = viewModel(
                    key = "tech_detail_$ticketId",
                    factory = vmFactory { TicketDetailViewModel(ticketId, user, container.ticketRepo) }
                )
                val actionsVm: TechnicianActionsViewModel = viewModel(
                    key = "tech_actions_$ticketId",
                    factory = vmFactory { TechnicianActionsViewModel(container.appContext, user, container.technicianRepo) }
                )
                TechnicianTicketDetailScreen(
                    detailVm = detailVm, actionsVm = actionsVm, tech = user, onBack = { nav.popBackStack() }
                )
            }
        }
    }
}