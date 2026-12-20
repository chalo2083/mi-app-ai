package com.chalo.iaestudio

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme(colorScheme = darkColorScheme()) {
                Surface(modifier = Modifier.fillMaxSize()) {
                    StudioScreen()
                }
            }
        }
    }
}

@Composable
fun StudioScreen() {
    var serverUrl by remember { mutableStateOf("http://192.168.1.100:8188") }
    var prompt by remember { mutableStateOf("") }
    var negativePrompt by remember { mutableStateOf("") }
    var characterId by remember { mutableStateOf("personaje_01") }
    var seed by remember { mutableStateOf("42") }
    var mode by remember { mutableStateOf("Imagen") }
    var status by remember { mutableStateOf("Listo. Configura la URL de tu motor gratuito o ComfyUI.") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = "IA Estudio",
            style = MaterialTheme.typography.headlineMedium
        )
        Text(
            text = "Solo usa el servidor que tú configures (sin cargos automáticos).",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        OutlinedTextField(
            value = serverUrl,
            onValueChange = { serverUrl = it },
            label = { Text("URL del backend (ComfyUI / API gratis)") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(
                selected = mode == "Imagen",
                onClick = { mode = "Imagen" },
                label = { Text("Imagen") }
            )
            FilterChip(
                selected = mode == "Video",
                onClick = { mode = "Video" },
                label = { Text("Video") }
            )
        }

        OutlinedTextField(
            value = prompt,
            onValueChange = { prompt = it },
            label = { Text("Prompt (escena hiperrealista)") },
            minLines = 3,
            modifier = Modifier.fillMaxWidth()
        )

        OutlinedTextField(
            value = negativePrompt,
            onValueChange = { negativePrompt = it },
            label = { Text("Prompt negativo (opcional)") },
            minLines = 2,
            modifier = Modifier.fillMaxWidth()
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = characterId,
                onValueChange = { characterId = it },
                label = { Text("ID de personaje") },
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
            OutlinedTextField(
                value = seed,
                onValueChange = { seed = it.filter { c -> c.isDigit() } },
                label = { Text("Seed") },
                singleLine = true,
                modifier = Modifier.weight(0.6f)
            )
        }

        Button(
            onClick = {
                status = if (prompt.isBlank()) {
                    "Escribe un prompt antes de enviar."
                } else {
                    "Solicitud de $mode preparada para $serverUrl (personaje: $characterId, seed: $seed)."
                }
            },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Generar $mode")
        }

        Card(modifier = Modifier.fillMaxWidth()) {
            Text(
                text = status,
                modifier = Modifier.padding(14.dp),
                style = MaterialTheme.typography.bodyMedium
            )
        }
    }
}
