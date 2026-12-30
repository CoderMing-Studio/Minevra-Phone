package com.coderming.minevraphone

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.coderming.minevraphone.telecom.DefaultDialerHelper
import com.coderming.minevraphone.ui.screens.MainScreen
import com.coderming.minevraphone.ui.screens.OnboardingScreen
import com.coderming.minevraphone.ui.theme.MinevraPhoneTheme
import com.coderming.minevraphone.ui.viewmodel.MainViewModel

class MainActivity : ComponentActivity() {

    private val appContainer
        get() = (application as MinevraPhoneApp).container

    private val viewModel: MainViewModel by viewModels {
        MainViewModel.Factory(appContainer)
    }

    private var isDefaultDialer by mutableStateOf(false)
    private var hasPermissions by mutableStateOf(false)
    private var showOnboarding by mutableStateOf(false)

    private val defaultDialerLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) {
        refreshSystemState()
    }

    private val permissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) {
        refreshSystemState()
        viewModel.refreshAll()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        refreshSystemState()
        showOnboarding = !appContainer.settingsRepository.hasCompletedOnboarding() &&
            (!isDefaultDialer || !hasPermissions)

        handleDialIntent(intent)

        setContent {
            val uiState by viewModel.uiState.collectAsState()

            MinevraPhoneTheme(themeMode = uiState.settings.themeMode) {
                if (showOnboarding) {
                    OnboardingScreen(
                        isDefaultDialer = isDefaultDialer,
                        hasPermissions = hasPermissions,
                        onRequestDefaultDialer = { launchDefaultDialerRequest() },
                        onRequestPermissions = {
                            permissionLauncher.launch(DefaultDialerHelper.corePermissions)
                        },
                        onContinue = {
                            appContainer.settingsRepository.setOnboardingCompleted(true)
                            showOnboarding = false
                            viewModel.refreshAll()
                        }
                    )
                } else {
                    MainScreen(
                        uiState = uiState,
                        viewModel = viewModel,
                        isDefaultDialer = isDefaultDialer,
                        onRequestDefaultDialer = { launchDefaultDialerRequest() }
                    )
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        refreshSystemState()
        viewModel.refreshAll()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleDialIntent(intent)
    }

    private fun refreshSystemState() {
        isDefaultDialer = DefaultDialerHelper.isDefaultDialer(this)
        hasPermissions = DefaultDialerHelper.hasCorePermissions(this)
    }

    private fun launchDefaultDialerRequest() {
        val intent = DefaultDialerHelper.createSetDefaultDialerIntent(this)
        if (intent != null) {
            runCatching { defaultDialerLauncher.launch(intent) }
        }
    }

    private fun handleDialIntent(intent: Intent?) {
        if (intent == null) return
        when (intent.action) {
            Intent.ACTION_DIAL, Intent.ACTION_VIEW -> {
                val telData = intent.data?.takeIf { it.scheme.equals("tel", ignoreCase = true) }
                val number = telData?.schemeSpecificPart.orEmpty()
                if (number.isNotBlank()) {
                    showOnboarding = false
                    viewModel.setDialpadNumber(number, openDialpad = true)
                } else if (intent.action == Intent.ACTION_DIAL) {
                    viewModel.setDialpadOpen(true)
                }
            }
            Intent.ACTION_CALL_BUTTON -> {
                viewModel.setDialpadOpen(true)
            }
        }
    }
}
