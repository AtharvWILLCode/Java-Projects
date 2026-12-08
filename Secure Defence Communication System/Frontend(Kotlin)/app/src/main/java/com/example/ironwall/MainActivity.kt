package com.example.ironwall

import GlobalStatusObserver
import android.os.Bundle
import android.util.Log
import android.view.WindowManager
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.ui.Modifier
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.systemBars
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import com.example.ironwall.ui.theme.IronWallTheme
import io.ktor.client.HttpClient
import io.ktor.client.engine.android.Android
import androidx.compose.runtime.getValue
import androidx.compose.runtime.collectAsState
import androidx.compose.ui.graphics.Color
import com.google.accompanist.systemuicontroller.rememberSystemUiController


class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        window.setFlags(
            WindowManager.LayoutParams.FLAG_SECURE,
            WindowManager.LayoutParams.FLAG_SECURE
        )

        val httpClient = HttpClient(Android) { }

        setContent {
            IronWallTheme {
                GlobalStatusObserver(activity = this) {

                    // Set system bars to black
                    val systemUiController = rememberSystemUiController()
                    val useDarkIcons = false // false = light icons for dark bars
                    SideEffect {
                        systemUiController.setStatusBarColor(
                            color = Color.Black,
                            darkIcons = useDarkIcons
                        )
                        systemUiController.setNavigationBarColor(
                            color = Color.Black,
                            darkIcons = useDarkIcons
                        )
                    }

                    // Wrap app content with system bars padding
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(WindowInsets.systemBars.asPaddingValues())
                            .background(Color.Black) // ensures any extra space is black
                    ) {
                        AppNavigation(httpClient)
                    }
                }
            }
        }

    }
}