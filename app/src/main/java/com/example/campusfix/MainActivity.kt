package com.example.campusfix

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import com.example.campusfix.navigation.AppNavHost
import com.example.campusfix.ui.auth.SessionViewModel
import com.example.campusfix.ui.common.vmFactory
import com.example.campusfix.ui.theme.CampusFixTheme

class MainActivity : ComponentActivity() {

    private val container: AppContainer
        get() = (application as CampusFixApp).container

    private val sessionViewModel: SessionViewModel by viewModels {
        vmFactory { SessionViewModel(container.authRepo, container.prefsRepo) }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            CampusFixTheme {
                AppNavHost(sessionVm = sessionViewModel, container = container)
            }
        }
    }
}