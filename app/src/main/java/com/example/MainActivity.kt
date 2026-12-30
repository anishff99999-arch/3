package com.example

import android.os.Bundle
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.core.configureAppCheck
import com.example.core.service.FloatingAssistantService
import com.example.ui.VavasiyaApp
import com.example.ui.theme.MyApplicationTheme
import com.example.ui.viewmodel.VavasiyaViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // STEP 1 (REQUIRED): Configure Firebase App Check with launch intent before any UI or ViewModels.
        configureAppCheck(this, intent)

        // Safe crash diagnostics logger (delegates to default handler after recording).
        val defaultHandler = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
            Log.e("VavasiyaCrashGuard", "Uncaught exception on ${thread.name}", throwable)
            defaultHandler?.uncaughtException(thread, throwable)
        }

        enableEdgeToEdge()

        val initialRoute = if (intent?.getBooleanExtra(FloatingAssistantService.EXTRA_OPEN_VOICE, false) == true) {
            "voice"
        } else {
            "home"
        }

        setContent {
            val vm: VavasiyaViewModel = viewModel()
            val settings by vm.settings.collectAsStateWithLifecycle()

            MyApplicationTheme(darkTheme = settings.darkTheme) {
                VavasiyaApp(
                    viewModel = vm,
                    initialRoute = initialRoute
                )
            }
        }
    }
}
