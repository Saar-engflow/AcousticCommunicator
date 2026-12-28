
package com.example.acousticcommunicator

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.acousticcommunicator.audio.AudioTransmitter
import com.example.acousticcommunicator.ui.theme.AcousticCommunicatorTheme

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContent {
            AcousticCommunicatorTheme {
                AcousticScreen()
            }
        }
    }
}

@Composable
fun AcousticScreen() {

    val transmitter = remember { AudioTransmitter() }

    DisposableEffect(transmitter) {
        onDispose {
            transmitter.stopTone()
        }
    }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {

            Text(
                text = "Acoustic Communicator",
                style = MaterialTheme.typography.headlineMedium
            )

            Spacer(modifier = Modifier.height(24.dp))

            Text("First acoustic transmission test")

            Spacer(modifier = Modifier.height(24.dp))

            Button(
                onClick = {
                    transmitter.playTone(
                        frequency = 1000.0,
                        durationMs = 1000
                    )
                }
            ) {
                Text("Transmit 1000 Hz Tone")
            }

            Spacer(modifier = Modifier.height(16.dp))

            Text("Frequency: 1000 Hz")
            Text("Duration: 1 second")
        }
    }
}
