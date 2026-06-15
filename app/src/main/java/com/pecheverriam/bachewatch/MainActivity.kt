package com.pecheverriam.bachewatch
//BacheWatchPlus
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.hilt.navigation.compose.hiltViewModel
import com.google.android.gms.maps.model.LatLng
import com.pecheverriam.bachewatch.presentation.map.MapScreen
import com.pecheverriam.bachewatch.presentation.map.MapViewModel
import com.pecheverriam.bachewatch.presentation.report.CreateReportScreen
import com.pecheverriam.bachewatch.presentation.report.CreateReportViewModel
import com.pecheverriam.bachewatch.presentation.welcome.WelcomeScreen
import com.pecheverriam.bachewatch.ui.theme.BacheWatchTheme
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            BacheWatchTheme {
                var currentScreen by remember { mutableStateOf("welcome") }
                var selectedLocation by remember { mutableStateOf<LatLng?>(null) }

                when (currentScreen) {
                    "welcome" -> {
                        WelcomeScreen(
                            onStartClick = { currentScreen = "map" },
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                    "map" -> {
                        val mapViewModel: MapViewModel = hiltViewModel()
                        MapScreen(
                            viewModel = mapViewModel,
                            onCreateReportClick = { latLng ->
                                selectedLocation = latLng
                                currentScreen = "create_report"
                            },
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                    "create_report" -> {
                        val createReportViewModel: CreateReportViewModel = hiltViewModel()
                        CreateReportScreen(
                            viewModel = createReportViewModel,
                            initialLocation = selectedLocation,
                            onBackClick = { currentScreen = "map" },
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }
            }
        }
    }
}