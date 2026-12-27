package com.focusgate.app

import android.content.Intent
import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AppCompatDelegate
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.os.LocaleListCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import com.focusgate.app.data.preferences.UserPreferencesRepository
import com.focusgate.app.domain.model.UserPreferencesModel
import com.focusgate.app.system.notification.DeepLinkExtras
import com.focusgate.app.ui.navigation.FocusGateApp
import com.focusgate.app.ui.navigation.PendingDeepLink
import com.focusgate.app.ui.theme.FocusGateTheme
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : AppCompatActivity() {

    @Inject
    lateinit var preferencesRepository: UserPreferencesRepository

    private var pendingDeepLink by mutableStateOf<PendingDeepLink?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        // Ensure default language is Vietnamese on first run, and reconcile Android 13+ system per-app language
        lifecycleScope.launch {
            val prefs = preferencesRepository.preferencesFlow.first()
            val currentLocales = AppCompatDelegate.getApplicationLocales()
            if (currentLocales.isEmpty) {
                AppCompatDelegate.setApplicationLocales(
                    LocaleListCompat.forLanguageTags(prefs.language.tag)
                )
            } else {
                val activeTag = currentLocales[0]?.language?.lowercase()
                val matched = com.focusgate.app.domain.model.AppLanguage.entries
                    .firstOrNull { it.tag == activeTag }
                if (matched != null && matched != prefs.language) {
                    preferencesRepository.setLanguage(matched)
                }
            }
        }

        handleDeepLinkIntent(intent)

        setContent {
            val prefs by preferencesRepository.preferencesFlow.collectAsStateWithLifecycle(
                initialValue = UserPreferencesModel()
            )
            FocusGateTheme(themeMode = prefs.themeMode) {
                FocusGateApp(
                    pendingDeepLink = pendingDeepLink,
                    onDeepLinkConsumed = {
                        pendingDeepLink = null
                        intent?.removeExtra(DeepLinkExtras.EXTRA_DESTINATION)
                        intent?.removeExtra(DeepLinkExtras.EXTRA_QUICK_FINISH)
                        intent?.removeExtra(DeepLinkExtras.EXTRA_OPEN_EXTEND_DIALOG)
                    }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleDeepLinkIntent(intent)
    }

    private fun handleDeepLinkIntent(intent: Intent?) {
        val destination = intent?.getStringExtra(DeepLinkExtras.EXTRA_DESTINATION) ?: return
        pendingDeepLink = PendingDeepLink(
            destination = destination,
            sessionId = intent.getStringExtra(DeepLinkExtras.EXTRA_SESSION_ID),
            openExtend = intent.getBooleanExtra(DeepLinkExtras.EXTRA_OPEN_EXTEND_DIALOG, false),
            endedEarly = intent.getBooleanExtra(DeepLinkExtras.EXTRA_ENDED_EARLY, false),
            quickFinish = intent.getBooleanExtra(DeepLinkExtras.EXTRA_QUICK_FINISH, false)
        )
    }
}
