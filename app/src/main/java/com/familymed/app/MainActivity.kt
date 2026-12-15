package com.familymed.app

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.viewmodel.compose.viewModel
import com.familymed.app.ui.FamilyMedAppRoot
import com.familymed.app.ui.MainViewModel
import com.familymed.app.ui.theme.FamilyMedTheme
import com.familymed.app.ui.theme.LanguagePreferenceStore
import com.familymed.app.ui.theme.ThemePreferenceStore

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val initialDark = ThemePreferenceStore.loadDarkMode(this)
        val initialLang = LanguagePreferenceStore.load(this)
        setContent {
            var isDarkMode by remember { mutableStateOf(initialDark) }
            var languageMode by remember { mutableStateOf(initialLang) }
            val isChinese = LanguagePreferenceStore.resolveIsChinese(languageMode)

            LaunchedEffect(isDarkMode) {
                if (isDarkMode) {
                    enableEdgeToEdge(
                        statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
                        navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT)
                    )
                } else {
                    enableEdgeToEdge(
                        statusBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT),
                        navigationBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
                    )
                }
            }

            FamilyMedTheme(darkTheme = isDarkMode, isChinese = isChinese) {
                val vm: MainViewModel = viewModel()
                FamilyMedAppRoot(
                    viewModel = vm,
                    isDarkMode = isDarkMode,
                    onToggleDarkMode = {
                        val next = !isDarkMode
                        isDarkMode = next
                        ThemePreferenceStore.saveDarkMode(this@MainActivity, next)
                    },
                    languageMode = languageMode,
                    onChangeLanguageMode = { mode ->
                        languageMode = mode
                        LanguagePreferenceStore.save(this@MainActivity, mode)
                    }
                )
            }
        }
    }
}
