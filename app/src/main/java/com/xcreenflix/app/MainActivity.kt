package com.xcreenflix.app

import android.Manifest
import android.content.ContentValues
import android.content.pm.PackageManager
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import android.os.Environment
import android.provider.MediaStore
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
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private enum class AppScreen {
    Splash,
    Onboarding,
    Login,
    Home,
    OfflineDownloads
}

class MainActivity : ComponentActivity() {
    companion object {
        private var crashLoggerInstalled = false
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        installCrashLogger()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), 7100)
        }
        if (Build.VERSION.SDK_INT <= Build.VERSION_CODES.P &&
            checkSelfPermission(Manifest.permission.WRITE_EXTERNAL_STORAGE) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            requestPermissions(arrayOf(Manifest.permission.WRITE_EXTERNAL_STORAGE), 7101)
        }
        runCatching { DownloadService.resumePending(applicationContext) }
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
                                },
                                onOfflineDownloads = {
                                    screen = AppScreen.OfflineDownloads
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

                            AppScreen.OfflineDownloads -> HomeRoute(
                                offlineDownloadsOnly = true,
                                onOfflineExit = { finish() }
                            )
                        }
                    }
                }
            }
        }
    }

    private fun installCrashLogger() {
        if (crashLoggerInstalled) return
        crashLoggerInstalled = true
        val previous = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
            runCatching {
                val text = buildString {
                    appendLine("XcreenFlix crash")
                    appendLine(SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).format(Date()))
                    appendLine("version: ${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})")
                    appendLine(throwable.stackTraceToString())
                }
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    runCatching {
                        contentResolver.delete(
                            MediaStore.Downloads.EXTERNAL_CONTENT_URI,
                            "${MediaStore.MediaColumns.DISPLAY_NAME}=?",
                            arrayOf("xcreenflix-crash.txt")
                        )
                    }
                    val values = ContentValues().apply {
                        put(MediaStore.MediaColumns.DISPLAY_NAME, "xcreenflix-crash.txt")
                        put(MediaStore.MediaColumns.MIME_TYPE, "text/plain")
                        put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS)
                    }
                    val uri = contentResolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
                    if (uri != null) {
                        contentResolver.openOutputStream(uri)?.use { it.write(text.toByteArray()) }
                    }
                } else {
                    val dir = getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS) ?: filesDir
                    File(dir, "xcreenflix-crash.txt").writeText(text)
                }
            }
            if (previous != null) {
                previous.uncaughtException(thread, throwable)
            } else {
                android.os.Process.killProcess(android.os.Process.myPid())
                kotlin.system.exitProcess(10)
            }
        }
    }
}
