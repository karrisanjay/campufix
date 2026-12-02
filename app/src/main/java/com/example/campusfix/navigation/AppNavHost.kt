package com.example.campusfix.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.campusfix.AppContainer
import com.example.campusfix.data.model.Role
import com.example.campusfix.ui.auth.ChangePasswordScreen
import com.example.campusfix.ui.auth.ChangePasswordViewModel
import com.example.campusfix.ui.auth.DisabledScreen
import com.example.campusfix.ui.auth.ForgotPasswordScreen
import com.example.campusfix.ui.auth.LoginScreen
import com.example.campusfix.ui.auth.LoginViewModel
import com.example.campusfix.ui.auth.OnboardingScreen
import com.example.campusfix.ui.auth.RegisterScreen
import com.example.campusfix.ui.auth.RegisterViewModel
import com.example.campusfix.ui.auth.SessionState
import com.example.campusfix.ui.auth.SessionViewModel
import com.example.campusfix.ui.auth.SplashScreen
import com.example.campusfix.ui.common.vmFactory
//import com.example.campusfix.ui.home.StudentHomeScreen
//import com.example.campusfix.ui.home.TechnicianHomeScreen
import com.example.campusfix.ui.admin.AdminShell
import com.example.campusfix.ui.technician.TechnicianShell
import com.example.campusfix.ui.student.StudentShell
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect

@Composable
fun AppNavHost(sessionVm: SessionViewModel, container: AppContainer) {
    val nav = rememberNavController()
    val session by sessionVm.state.collectAsStateWithLifecycle()
    val onboardingDone by sessionVm.onboardingDone.collectAsStateWithLifecycle()

    // The session decides which "root" screen the user must be on.
    val desired: String = when (val s = session) {
        is SessionState.Loading, is SessionState.Error -> Routes.SPLASH
        is SessionState.LoggedOut -> when (onboardingDone) {
            null -> Routes.SPLASH
            false -> Routes.ONBOARDING
            else -> Routes.LOGIN
        }
        is SessionState.NeedsPasswordChange -> Routes.CHANGE_PASSWORD
        is SessionState.Disabled -> Routes.DISABLED
        is SessionState.Ready -> when (s.user.role) {
            Role.ADMIN, Role.MASTER -> Routes.ADMIN_HOME
            Role.TECHNICIAN -> Routes.TECHNICIAN_HOME
            else -> Routes.STUDENT_HOME
        }
    }

    LaunchedEffect(desired) {
        if (nav.currentDestination?.route != desired) {
            nav.navigate(desired) {
                popUpTo(nav.graph.id) { inclusive = true }
                launchSingleTop = true
            }
        }
    }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { sessionVm.reloadProfileQuietly() }

    NavHost(navController = nav, startDestination = Routes.SPLASH) {

        composable(Routes.SPLASH) {
            SplashScreen(
                error = (session as? SessionState.Error)?.message,
                onRetry = sessionVm::refresh,
                onLogout = sessionVm::logout
            )
        }

        composable(Routes.ONBOARDING) {
            OnboardingScreen(onFinish = sessionVm::finishOnboarding)
        }

        composable(Routes.LOGIN) {
            val vm: LoginViewModel = viewModel(factory = vmFactory { LoginViewModel(container.authRepo) })
            LoginScreen(
                vm = vm,
                onLoggedIn = sessionVm::onLoggedIn,
                onRegister = { nav.navigate(Routes.REGISTER) },
                onForgot = { nav.navigate(Routes.FORGOT_PASSWORD) }
            )
        }

        composable(Routes.REGISTER) {
            val vm: RegisterViewModel = viewModel(
                factory = vmFactory { RegisterViewModel(container.authRepo, container.masterDataRepo) }
            )
            RegisterScreen(
                vm = vm,
                onRegistered = sessionVm::onLoggedIn,
                onBack = { nav.popBackStack() }
            )
        }

        composable(Routes.FORGOT_PASSWORD) {
            ForgotPasswordScreen(onBack = { nav.popBackStack() })
        }

        composable(Routes.CHANGE_PASSWORD) {
            val user = (session as? SessionState.NeedsPasswordChange)?.user
            if (user != null) {
                val vm: ChangePasswordViewModel = viewModel(
                    factory = vmFactory { ChangePasswordViewModel(container.authRepo) }
                )
                ChangePasswordScreen(
                    vm = vm,
                    userName = user.name,
                    forced = true,
                    onDone = sessionVm::refresh,
                    onLogout = sessionVm::logout
                )
            }
        }

        composable(Routes.DISABLED) {
            val user = (session as? SessionState.Disabled)?.user
            if (user != null) DisabledScreen(name = user.name, onLogout = sessionVm::logout)
        }

        // Role guards: a screen is drawn only if the logged-in user really has that role.
        composable(Routes.STUDENT_HOME) {
            val user = (session as? SessionState.Ready)?.user
            if (user != null && user.role == Role.STUDENT) {
                StudentShell(
                    user = user,
                    container = container,
                    onLogout = sessionVm::logout
                )
            }
        }

        composable(Routes.TECHNICIAN_HOME) {
            val user = (session as? SessionState.Ready)?.user
            if (user != null && user.role == Role.TECHNICIAN) {
                TechnicianShell(user = user, container = container, onLogout = sessionVm::logout)
            }
        }

        composable(Routes.ADMIN_HOME) {
            val user = (session as? SessionState.Ready)?.user
            if (user != null && (user.role == Role.ADMIN || user.role == Role.MASTER)) {
                AdminShell(
                    user = user,
                    container = container,
                    onLogout = sessionVm::logout
                )
            }
        }
    }
}