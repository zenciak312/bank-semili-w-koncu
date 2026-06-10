package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import android.content.Intent
import androidx.compose.material3.MaterialTheme
import com.example.data.BankingRepository
import com.example.ui.screens.AdminDashboardScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.LoginScreen
import com.example.ui.theme.MyApplicationTheme

class MainActivity : ComponentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    // Initialize repository with context
    BankingRepository.init(applicationContext)
    
    // Start background notification service
    try {
        val serviceIntent = Intent(this, NotificationBackgroundService::class.java)
        startService(serviceIntent)
    } catch (e: Exception) {
        e.printStackTrace()
    }

    enableEdgeToEdge()
    setContent {
      val isDarkTheme by BankingRepository.isDarkMode.collectAsState()
      MyApplicationTheme(darkTheme = isDarkTheme) {
        var currentScreen by remember { mutableStateOf("LOGIN") } // "LOGIN", "USER_DASHBOARD", "ADMIN_DASHBOARD"

        Surface(
          modifier = Modifier.fillMaxSize(),
          color = MaterialTheme.colorScheme.background
        ) {
          when (currentScreen) {
            "LOGIN" -> {
              LoginScreen(
                onLoginSuccess = { isAdmin ->
                  currentScreen = if (isAdmin) {
                    "ADMIN_DASHBOARD"
                  } else {
                    "USER_DASHBOARD"
                  }
                }
              )
            }
            "USER_DASHBOARD" -> {
              DashboardScreen(
                onLogout = {
                  BankingRepository.logout()
                  currentScreen = "LOGIN"
                }
              )
            }
            "ADMIN_DASHBOARD" -> {
              AdminDashboardScreen(
                onLogout = {
                  BankingRepository.logout()
                  currentScreen = "LOGIN"
                }
              )
            }
          }
        }
      }
    }
  }
}
