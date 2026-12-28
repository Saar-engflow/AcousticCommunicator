
package com.example.acousticcommunicator

import android.os.Bundle
import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.acousticcommunicator.audio.AudioTransmitter
import com.example.acousticcommunicator.audio.AudioReceiver
import com.example.acousticcommunicator.ui.theme.AcousticCommunicatorTheme

class MainActivity : ComponentActivity() {

    private val requestPermission =
        registerForActivityResult(
            ActivityResultContracts.RequestPermission()
        ) { granted ->
            if (!granted) {
                // Microphone permission was denied
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        if (ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.RECORD_AUDIO
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            requestPermission.launch(Manifest.permission.RECORD_AUDIO)
        }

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
    val receiver = remember { AudioReceiver() }

    var isListening by remember { mutableStateOf(false) }
    var toneDetected by remember { mutableStateOf(false) }

    DisposableEffect(transmitter, receiver) {
        onDispose {
            transmitter.stopTone()
            receiver.stopListening()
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

            Text("Acoustic transmission test")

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

            Button(
                onClick = {
                    if (!isListening) {
                        receiver.startListening { detected ->
                            if (toneDetected != detected) {
                                toneDetected = detected
                            }
                        }

                        isListening = true
                    }
                },
                enabled = !isListening
            ) {
                Text("Start Listening")
            }

            Spacer(modifier = Modifier.height(8.dp))

            Button(
                onClick = {
                    receiver.stopListening()
                    isListening = false
                    toneDetected = false
                },
                enabled = isListening
            ) {
                Text("Stop Listening")
            }

            Spacer(modifier = Modifier.height(24.dp))

            Text(
                text = when {
                    !isListening -> "Microphone: Stopped"
                    toneDetected -> "1 kHz TONE DETECTED!"
                    else -> "Listening... No tone detected"
                },
                style = MaterialTheme.typography.titleMedium
            )
        }
    }
}
