package com.xcreenflix.app

import android.graphics.Color
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import com.xcreenflix.app.data.OnboardingPrefs
import com.xcreenflix.app.ui.home.HomeRoute
import com.xcreenflix.app.ui.onboarding.LoginScreen
import com.xcreenflix.app.ui.onboarding.OnboardingRoute
import com.xcreenflix.app.ui.splash.SplashScreen
import com.xcreenflix.app.ui.theme.XfBackground
import com.xcreenflix.app.ui.theme.XcreenFlixTheme

private enum class AppScreen {
    Splash,
    Onboarding,
    Login,
    Home
}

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
                    val context = LocalContext.current
                    val prefs = remember { OnboardingPrefs(context.applicationContext) }
                    var screen by rememberSaveable {
                        mutableStateOf(AppScreen.Splash)
                    }

                    AnimatedContent(
                        targetState = screen,
                        transitionSpec = {
                            fadeIn(animationSpec = tween(420)) togetherWith
                                fadeOut(animationSpec = tween(260))
                        },
                        label = "root-screen"
                    ) { target ->
                        when (target) {
                            AppScreen.Splash -> SplashScreen(
                                onFinished = {
                                    screen = if (prefs.isCompleted()) {
                                        AppScreen.Home
                                    } else {
                                        AppScreen.Onboarding
                                    }
                                }
                            )

                            AppScreen.Onboarding -> OnboardingRoute(
                                onFinished = { screen = AppScreen.Login }
                            )

                            AppScreen.Login -> LoginScreen(
                                onSkip = {
                                    prefs.markCompleted()
                                    screen = AppScreen.Home
                                },
                                onGoogleSignIn = {
                                    Toast.makeText(
                                        context,
                                        "Login com Google em breve.",
                                        Toast.LENGTH_SHORT
                                    ).show()
                                }
                            )

                            AppScreen.Home -> HomeRoute()
                        }
                    }
                }
            }
        }
    }
}
