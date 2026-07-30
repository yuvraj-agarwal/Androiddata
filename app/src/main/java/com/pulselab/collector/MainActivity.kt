package com.pulselab.collector

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
import com.pulselab.collector.ui.PulseLabViewModel
import com.pulselab.collector.ui.PulseLabViewModelFactory
import com.pulselab.collector.ui.nav.PulseNav
import com.pulselab.collector.ui.theme.PulseLabTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val app = application as PulseLabApp
        setContent {
            PulseLabTheme {
                Surface(modifier = Modifier.fillMaxSize()) {
                    val vm: PulseLabViewModel = viewModel(
                        factory = PulseLabViewModelFactory(app)
                    )
                    PulseNav(viewModel = vm)
                }
            }
        }
    }
}
