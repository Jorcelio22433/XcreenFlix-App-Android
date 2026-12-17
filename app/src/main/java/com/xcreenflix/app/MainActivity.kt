package com.xcreenflix.app

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import com.xcreenflix.app.ui.home.HomeRoute
import com.xcreenflix.app.ui.theme.XfBackground
import com.xcreenflix.app.ui.theme.XcreenFlixTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT)
        )
        setContent {
            XcreenFlixTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = XfBackground
                ) {
                    HomeRoute()
                }
            }
        }
    }
}
