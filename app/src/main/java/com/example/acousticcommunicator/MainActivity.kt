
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
        ) {}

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
    var detectedFrequency by remember { mutableStateOf<Int?>(null) }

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
                "Acoustic Communicator",
                style = MaterialTheme.typography.headlineMedium
            )

            Spacer(modifier = Modifier.height(24.dp))

            Text("TRANSMITTER")

            Button(onClick = {
                transmitter.playTone(1000.0, 1000)
            }) {
                Text("Transmit 1000 Hz (0)")
            }

            Button(onClick = {
                transmitter.playTone(2000.0, 1000)
            }) {
                Text("Transmit 2000 Hz (1)")
            }

            Spacer(modifier = Modifier.height(24.dp))

            Text("RECEIVER")

            Button(
                onClick = {
                    if (!isListening) {
                        detectedFrequency = null

                        receiver.startListening { frequency ->
                            detectedFrequency = frequency
                        }

                        isListening = true
                    }
                },
                enabled = !isListening
            ) {
                Text("Start Listening")
            }

            Button(
                onClick = {
                    receiver.stopListening()
                    isListening = false
                    detectedFrequency = null
                },
                enabled = isListening
            ) {
                Text("Stop Listening")
            }

            Spacer(modifier = Modifier.height(20.dp))

            Text(
                when {
                    !isListening -> "Microphone stopped"
                    detectedFrequency == 1000 -> "1000 Hz detected: BIT 0"
                    detectedFrequency == 2000 -> "2000 Hz detected: BIT 1"
                    else -> "Listening... No valid tone"
                },
                style = MaterialTheme.typography.titleMedium
            )
        }
    }
}
