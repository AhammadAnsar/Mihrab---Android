package com.example

import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.ViewModelProvider
import com.example.core.AppContainer
import com.example.feature.MihrabViewModel

class MainActivity : ComponentActivity() {
    private val appContainer by lazy { AppContainer.getInstance(applicationContext) }
    private lateinit var viewModel: MihrabViewModel

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // P1-09: Prevent sensitive mosque financial/welfare screens from appearing in screenshots or
        // recents snapshots on production release builds, while allowing debug emulator previews.
        if (!BuildConfig.DEBUG) {
            window.setFlags(
                WindowManager.LayoutParams.FLAG_SECURE,
                WindowManager.LayoutParams.FLAG_SECURE
            )
        }
        enableEdgeToEdge()
        viewModel = ViewModelProvider(
            this,
            MihrabViewModel.Factory(appContainer)
        )[MihrabViewModel::class.java]

        setContent {
            MihrabRootApp(vm = viewModel)
        }
    }

    override fun onStart() {
        super.onStart()
        if (::viewModel.isInitialized) {
            viewModel.onAppForegrounded()
        }
    }

    override fun onStop() {
        super.onStop()
        if (::viewModel.isInitialized) {
            viewModel.onAppBackgrounded()
        }
    }
}
