package org.frc9410.driverstation

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import org.frc9410.driverstation.ui.theme.DriverStationTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            DriverStationTheme {
                Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
                    DriverStationScreen(Modifier.padding(innerPadding))
                }
            }
        }
    }
}

// Placeholder screen until the real driver station UI exists
@Composable
fun DriverStationScreen(modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.fillMaxSize(),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text("Driver Station", style = MaterialTheme.typography.headlineMedium)
        Text("No robot connected")
    }
}

@Preview(widthDp = 800, heightDp = 400)
@Composable
fun DriverStationScreenPreview() {
    DriverStationTheme { DriverStationScreen() }
}
