package com.example.campusfix

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.os.SystemClock
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.core.content.ContextCompat
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.campusfix.navigation.AppNavHost
import com.example.campusfix.ui.auth.SessionState
import com.example.campusfix.ui.auth.SessionViewModel
import com.example.campusfix.ui.common.BiometricLockScreen
import com.example.campusfix.ui.common.vmFactory
import com.example.campusfix.ui.theme.CampusFixTheme
import com.example.campusfix.util.LocalNotifier

class MainActivity : AppCompatActivity() {

    private val container: AppContainer
        get() = (application as CampusFixApp).container

    private val sessionViewModel: SessionViewModel by viewModels {
        vmFactory { SessionViewModel(container.authRepo, container.prefsRepo) }
    }

    private var relockTick by mutableIntStateOf(0)
    private var stoppedAt = 0L

    private val notificationPermission =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { }

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        LocalNotifier.ensureChannels(this)

        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
            != PackageManager.PERMISSION_GRANTED
        ) {
            notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
        }

        setContent {
            val session by sessionViewModel.state.collectAsStateWithLifecycle()
            // null until DataStore has answered, so private content never flashes before the lock
            val bioEnabled by container.prefsRepo.biometricEnabled
                .collectAsStateWithLifecycle(initialValue = null as Boolean?)
            var unlocked by rememberSaveable { mutableStateOf(false) }

            LaunchedEffect(relockTick) {
                if (relockTick > 0) {
                    unlocked = false
                    sessionViewModel.requireUnlockAgain()
                }
            }

            CampusFixTheme {
                when {
                    bioEnabled == null ->
                        Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background))
                    bioEnabled == true && !unlocked && !sessionViewModel.freshLogin &&
                            session is SessionState.Ready ->
                        BiometricLockScreen(
                            onUnlocked = { unlocked = true },
                            onLogout = { unlocked = false; sessionViewModel.logout() }
                        )
                    else -> AppNavHost(sessionVm = sessionViewModel, container = container)
                }
            }
        }
    }

    override fun onStop() {
        super.onStop()
        stoppedAt = SystemClock.elapsedRealtime()
    }

    override fun onStart() {
        super.onStart()
        if (stoppedAt > 0 && SystemClock.elapsedRealtime() - stoppedAt > RELOCK_AFTER_MS) relockTick++
    }

    private companion object {
        const val RELOCK_AFTER_MS = 2 * 60 * 1000L   // lock again after 2 minutes in the background
    }
}