package com.example.evchargermanager.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import com.example.evchargermanager.app.di.ChargingViewModelFactory
import com.example.evchargermanager.ui.charging.ChargingApp
import com.example.evchargermanager.ui.charging.ChargingViewModel
import com.example.evchargermanager.ui.theme.EVChargerManagerTheme

class MainActivity : ComponentActivity() {

    private val viewModel: ChargingViewModel by viewModels {
        ChargingViewModelFactory((application as EvChargeApplication).container)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            EVChargerManagerTheme {
                ChargingApp(viewModel = viewModel)
            }
        }
    }
}
