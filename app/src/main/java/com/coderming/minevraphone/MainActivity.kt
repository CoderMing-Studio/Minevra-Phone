package com.coderming.minevraphone

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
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
    private var hasPromptedDefaultThisSession = false

    private val defaultDialerLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) {
        refreshSystemState()
        if (isDefaultDialer) {
            if (!hasPermissions) {
                permissionLauncher.launch(DefaultDialerHelper.corePermissions)
            }
            viewModel.refreshAll()
        }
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
        handleDialIntent(intent)

        // Force Default Phone App prompt on every app launch when not default
        if (!isDefaultDialer) {
            hasPromptedDefaultThisSession = true
            launchDefaultDialerRequest()
        } else if (!hasPermissions) {
            permissionLauncher.launch(DefaultDialerHelper.corePermissions)
        }

        setContent {
            val uiState by viewModel.uiState.collectAsState()

            MinevraPhoneTheme(themeMode = uiState.settings.themeMode) {
                // Solid themed root container guarantees zero white flash between animated screens
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(MaterialTheme.colorScheme.background)
                ) {
                    val mustEnforceDefault = !isDefaultDialer
                    AnimatedContent(
                        targetState = mustEnforceDefault,
                        transitionSpec = {
                            (scaleIn(initialScale = 0.96f, animationSpec = spring(stiffness = 380f)) + fadeIn(tween(240))) togetherWith
                                (scaleOut(targetScale = 1.02f) + fadeOut(tween(180)))
                        },
                        label = "RootGateTransition"
                    ) { enforceDefault ->
                        if (enforceDefault) {
                            OnboardingScreen(
                                isDefaultDialer = isDefaultDialer,
                                hasPermissions = hasPermissions,
                                onRequestDefaultDialer = { launchDefaultDialerRequest() },
                                onOpenDefaultAppsSettings = {
                                    runCatching { startActivity(DefaultDialerHelper.createDefaultAppsSettingsIntent()) }
                                },
                                onOpenAppInfoSettings = {
                                    runCatching { startActivity(DefaultDialerHelper.createAppDetailsSettingsIntent(this@MainActivity)) }
                                },
                                onRequestPermissions = {
                                    permissionLauncher.launch(DefaultDialerHelper.corePermissions)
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
        }
    }

    override fun onResume() {
        super.onResume()
        val wasDefault = isDefaultDialer
        refreshSystemState()
        if (!isDefaultDialer && !hasPromptedDefaultThisSession) {
            hasPromptedDefaultThisSession = true
            launchDefaultDialerRequest()
        } else if (isDefaultDialer) {
            hasPromptedDefaultThisSession = false
            if (!wasDefault && !hasPermissions) {
                permissionLauncher.launch(DefaultDialerHelper.corePermissions)
            }
            viewModel.refreshAll()
        }
    }

    override fun onStop() {
        super.onStop()
        // Reset session prompt flag when app goes to background so re-opening enforces default again
        if (!isChangingConfigurations) {
            hasPromptedDefaultThisSession = false
        }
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
                .onFailure {
                    runCatching { startActivity(DefaultDialerHelper.createDefaultAppsSettingsIntent()) }
                }
        } else {
            runCatching { startActivity(DefaultDialerHelper.createDefaultAppsSettingsIntent()) }
        }
    }

    private fun handleDialIntent(intent: Intent?) {
        if (intent == null) return
        when (intent.action) {
            Intent.ACTION_DIAL, Intent.ACTION_VIEW -> {
                val telData = intent.data?.takeIf { it.scheme.equals("tel", ignoreCase = true) }
                val number = telData?.schemeSpecificPart.orEmpty()
                if (number.isNotBlank()) {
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
