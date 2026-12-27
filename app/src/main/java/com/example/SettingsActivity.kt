package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.MainScreen
import com.example.ui.MainViewModel
import com.example.ui.theme.AlamnaKeypTheme

class SettingsActivity : ComponentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge(
      statusBarStyle = SystemBarStyle.dark(android.graphics.Color.parseColor("#010101")),
      navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.parseColor("#000000")),
    )
    setContent {
      AlamnaKeypTheme {
        val vm: MainViewModel = viewModel()
        MainScreen(
          viewModel = vm,
          startOnSettingsOnly = true,
          onNavigateBack = { finish() },
        )
      }
    }
  }
}
