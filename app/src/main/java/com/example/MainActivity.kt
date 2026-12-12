package com.example

import android.os.Bundle
import android.provider.Settings
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.prefs.UserPreferences
import com.example.navigation.FileManagerNavHost
import com.example.ui.theme.FileManagerTheme
import kotlinx.coroutines.flow.first

class MainActivity : FragmentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val container = (application as FileManagerApp).container
        val animScale = runCatching {
            Settings.Global.getFloat(contentResolver, Settings.Global.TRANSITION_ANIMATION_SCALE, 1f)
        }.getOrDefault(1f)
        val reduceMotion = animScale == 0f

        setContent {
            val prefs by container.preferences.preferences.collectAsStateWithLifecycle(initialValue = UserPreferences())
            val initialPrefs by produceState<UserPreferences?>(initialValue = null) {
                value = container.preferences.preferences.first()
            }

            FileManagerTheme(
                themeMode = prefs.themeMode,
                accentOption = prefs.accentOption,
                reduceMotion = reduceMotion
            ) {
                initialPrefs?.let { loaded ->
                    FileManagerNavHost(
                        container = container,
                        onboardingCompleted = loaded.onboardingCompleted,
                        initialTab = loaded.lastTab
                    )
                }
            }
        }
    }
}
