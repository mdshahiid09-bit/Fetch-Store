package com.fetchstore.shahid.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.fetchstore.shahid.app.ui.FetchStoreRoot
import com.fetchstore.shahid.app.ui.MainViewModel
import com.fetchstore.shahid.app.ui.theme.FetchStoreTheme
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val viewModel: MainViewModel = hiltViewModel()
            val settings by viewModel.settings.collectAsStateWithLifecycle()

            FetchStoreTheme(
                themeMode = settings.themeMode,
                dynamicColor = settings.dynamicColor
            ) {
                FetchStoreRoot(viewModel = viewModel)
            }
        }
    }
}
