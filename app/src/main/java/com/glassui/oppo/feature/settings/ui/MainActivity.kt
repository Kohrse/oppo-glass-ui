package com.glassui.oppo.feature.settings.ui

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import com.glassui.oppo.app.appContainer
import com.glassui.oppo.core.glass.GlassTheme

class MainActivity : ComponentActivity() {

    private val viewModel by viewModels<HomeViewModel> { HomeViewModel.factory(appContainer) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            GlassTheme { HomeScreen(viewModel) }
        }
    }
}
