package com.universalm5.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.lifecycle.viewmodel.compose.viewModel
import com.universalm5.app.ui.navigation.UniversalMT5Root
import com.universalm5.app.ui.theme.UniversalMT5Theme
import com.universalm5.app.ui.theme.UniversalSystemBars
import com.universalm5.app.ui.viewmodel.AppViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val appViewModel: AppViewModel = viewModel()
            val state by appViewModel.state.collectAsState()
            UniversalMT5Theme(darkTheme = state.darkTheme) {
                UniversalSystemBars(darkTheme = state.darkTheme)
                UniversalMT5Root(viewModel = appViewModel)
            }
        }
    }
}
