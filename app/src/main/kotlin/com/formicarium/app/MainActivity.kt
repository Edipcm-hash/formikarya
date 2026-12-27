package com.formicarium.app

import android.Manifest
import android.annotation.SuppressLint
import android.content.Intent
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.formicarium.app.i18n.AppLanguage
import com.formicarium.app.service.SimulationService
import com.formicarium.app.ui.FormikaryaApp
import com.formicarium.app.ui.FormikaryaViewModel
import com.formicarium.app.ui.LocalAppLanguage
import com.formicarium.app.ui.theme.FormikaryaTheme
import java.util.Locale

@SuppressLint("InlinedApi") // POST_NOTIFICATIONS sabiti yalnızca API 33+ kontrolleri altında kullanılıyor.
class MainActivity : ComponentActivity() {
    private val notificationPermission = registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        (application as FormikaryaApplication).container.notificationPermissionGranted.value = granted
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val container = (application as FormikaryaApplication).container
        val alreadyGranted = Build.VERSION.SDK_INT < 33 ||
            ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
        container.notificationPermissionGranted.value = alreadyGranted
        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED &&
            savedInstanceState == null
        ) {
            notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
        setContent {
            val viewModel: FormikaryaViewModel = viewModel()
            val prefs by viewModel.preferences.collectAsStateWithLifecycle()
            val baseContext = LocalContext.current
            val baseConfiguration = LocalConfiguration.current
            val language = AppLanguage.resolve(prefs.languageTag, baseConfiguration.locales[0])
            val locale = Locale.forLanguageTag(language.isoCode)
            val configuration = remember(prefs.languageTag, language, baseConfiguration) {
                Configuration(baseConfiguration).apply {
                    setLocale(locale)
                    setLayoutDirection(locale)
                }
            }
            val localized = remember(prefs.languageTag, language, configuration) {
                baseContext.createConfigurationContext(configuration)
            }
            CompositionLocalProvider(
                LocalContext provides localized,
                LocalConfiguration provides configuration,
                LocalAppLanguage provides language,
            ) {
                val dark = isSystemInDarkTheme()
                val view = LocalView.current
                SideEffect {
                    val controller = WindowCompat.getInsetsController(window, view)
                    controller.isAppearanceLightStatusBars = false
                    controller.isAppearanceLightNavigationBars = !dark
                }
                FormikaryaTheme(darkTheme = dark) {
                    FormikaryaApp(
                        viewModel = viewModel,
                        onRequestNotificationPermission = { notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS) },
                    )
                }
            }
        }
        // Foreground service yalnızca gözlem oturumunu ayakta tutar; ilk çağrı etkinlik ön plandayken yapılır.
        runCatching {
            ContextCompat.startForegroundService(this, Intent(this, SimulationService::class.java))
        }
    }
}
