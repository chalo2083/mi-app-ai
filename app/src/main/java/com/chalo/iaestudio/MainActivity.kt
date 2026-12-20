package com.chalo.iaestudio

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.MediaStore
import android.util.Base64
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme(
                colorScheme = darkColorScheme(
                    background = Color(0xFF121016),
                    surface = Color(0xFF1E1B24),
                    primary = Color(0xFFCBB6F8),
                    onPrimary = Color(0xFF21143F),
                    onBackground = Color(0xFFECE8F1),
                    onSurface = Color(0xFFECE8F1)
                )
            ) {
                Surface(modifier = Modifier.fillMaxSize()) {
                    IAEstudioScreen()
                }
            }
        }
    }
}

@Composable
fun IAEstudioScreen() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val prefs = remember { context.getSharedPreferences("ia_estudio_prefs", Context.MODE_PRIVATE) }

    var modo by remember { mutableStateOf("Imagen") } // "Imagen" o "Video"
    var motorImagen by remember { mutableStateOf(prefs.getString("motor_imagen", "AI Horde") ?: "AI Horde") }

    // Cloudflare
    var cfAccountId by remember { mutableStateOf(prefs.getString("cf_account_id", "") ?: "") }
    var cfApiToken by remember { mutableStateOf(prefs.getString("cf_api_token", "") ?: "") }

    // AI Horde
    var hordeApiKey by remember { mutableStateOf(prefs.getString("horde_api_key", "0000000000") ?: "0000000000") }
    var hordeModel by remember { mutableStateOf(prefs.getString("horde_model", "Deliberate") ?: "Deliberate") }
    var hordeAllowNsfw by remember { mutableStateOf(prefs.getBoolean("horde_allow_nsfw", true)) }

    // Hugging Face (Video)
    var hfSpaceUrl by remember { mutableStateOf(prefs.getString("hf_space_url", "") ?: "") }
    var hfApiName by remember { mutableStateOf(prefs.getString("hf_api_name", "predict") ?: "predict") }
    var hfToken by remember { mutableStateOf(prefs.getString("hf_token", "") ?: "") }

    var prompt by remember { mutableStateOf("") }
    var cargando by remember { mutableStateOf(false) }
    var estado by remember { mutableStateOf("Elige el motor arriba y toca Generar.") }

    var bitmapResultado by remember { mutableStateOf<Bitmap?>(null) }
    var videoUrlResultado by remember { mutableStateOf<String?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .verticalScroll(rememberScrollState())
            .padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = "IA Estudio",
            fontSize = 28.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onBackground
        )
        Text(
            text = "Imagen gratis (Cloudflare o AI Horde) + Video gratis (Hugging Face).",
            fontSize = 13.sp,
            color = Color(0xFFB7B0C4)
        )

        // Selector Imagen / Video
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            FilterChip(
                selected = modo == "Imagen",
                onClick = { modo = "Imagen" },
                label = { Text("Imagen") }
            )
            FilterChip(
                selected = modo == "Video",
                onClick = { modo = "Video" },
                label = { Text("Video") }
            )
        }

        if (modo == "Imagen") {
            // Selector de motor de imagen
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                FilterChip(
                    selected = motorImagen == "AI Horde",
                    onClick = {
                        motorImagen = "AI Horde"
                        prefs.edit().putString("motor_imagen", motorImagen).apply()
                    },
                    label = { Text("AI Horde (Libre)") }
                )
                FilterChip(
                    selected = motorImagen == "Cloudflare",
                    onClick = {
                        motorImagen = "Cloudflare"
                        prefs.edit().putString("motor_imagen", motorImagen).apply()
                    },
                    label = { Text("Cloudflare (Rápido)") }
                )
            }

            if (motorImagen == "Cloudflare") {
                OutlinedTextField(
                    value = cfAccountId,
                    onValueChange = {
                        cfAccountId = it
                        prefs.edit().putString("cf_account_id", it.trim()).apply()
                    },
                    label = { Text("Cloudflare Account ID") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = cfApiToken,
                    onValueChange = {
                        cfApiToken = it
                        prefs.edit().putString("cf_api_token", it.trim()).apply()
                    },
                    label = { Text("Cloudflare API Token (Workers AI)") },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    modifier = Modifier.fillMaxWidth()
                )
            } else {
                OutlinedTextField(
                    value = hordeApiKey,
                    onValueChange = {
                        hordeApiKey = it
                        prefs.edit().putString("horde_api_key", it.trim()).apply()
                    },
                    label = { Text("AI Horde API Key (0000000000 = anónima)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = hordeModel,
                    onValueChange = {
                        hordeModel = it
                        prefs.edit().putString("horde_model", it.trim()).apply()
                    },
                    label = { Text("Modelo (ej: Deliberate)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Permitir contenido sin filtro (NSFW)",
                        color = MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier.padding(top = 12.dp)
                    )
                    Switch(
                        checked = hordeAllowNsfw,
                        onCheckedChange = {
                            hordeAllowNsfw = it
                            prefs.edit().putBoolean("horde_allow_nsfw", it).apply()
                        }
                    )
                }
            }
        } else {
            OutlinedTextField(
                value = hfSpaceUrl,
                onValueChange = {
                    hfSpaceUrl = it
                    prefs.edit().putString("hf_space_url", it.trim()).apply()
                },
                label = { Text("URL del Space (ej: https://usuario-space.hf.space)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = hfApiName,
                onValueChange = {
                    hfApiName = it
                    prefs.edit().putString("hf_api_name", it.trim()).apply()
                },
                label = { Text("Nombre del endpoint API (ej: predict)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = hfToken,
                onValueChange = {
                    hfToken = it
                    prefs.edit().putString("hf_token", it.trim()).apply()
                },
                label = { Text("Hugging Face Token (hf_...)") },
                singleLine = true,
                visualTransformation = PasswordVisualTransformation(),
                modifier = Modifier.fillMaxWidth()
            )
        }

        OutlinedTextField(
            value = prompt,
            onValueChange = { prompt = it },
            label = { Text("Prompt (describe la escena)") },
            minLines = 3,
            modifier = Modifier.fillMaxWidth()
        )

        Button(
            onClick = {
                if (prompt.isBlank()) {
                    estado = "Escribe un prompt primero."
                    return@Button
                }
                cargando = true
                videoUrlResultado = null
                if (modo == "Imagen") {
                    bitmapResultado = null
                    scope.launch {
                        val res = if (motorImagen == "Cloudflare") {
                            estado = "Generando imagen en Cloudflare..."
                            generarImagenCloudflare(
                                accountId = cfAccountId.trim(),
                                apiToken = cfApiToken.trim(),
                                prompt = prompt.trim()
                            )
                        } else {
                            estado = "Enviando a la fila de AI Horde..."
                            generarImagenAiHorde(
                                apiKey = hordeApiKey.trim().ifBlank { "0000000000" },
                                modelName = hordeModel.trim().ifBlank { "Deliberate" },
                                allowNsfw = hordeAllowNsfw,
                                prompt = prompt.trim(),
                                onStatus = { msg -> estado = msg }
                            )
                        }
                        cargando = false
                        res.onSuccess { bmp ->
                            bitmapResultado = bmp
                            estado = "¡Imagen lista!"
                        }.onFailure { err ->
                            estado = "Error: ${err.message}"
                        }
                    }
                } else {
                    estado = "Enviando solicitud al Space de Hugging Face (puede tardar por fila)..."
                    scope.launch {
                        val res = generarVideoGradio(
                            spaceUrl = hfSpaceUrl.trim().trimEnd('/'),
                            apiName = hfApiName.trim().trimStart('/'),
                            hfToken = hfToken.trim(),
                            prompt = prompt.trim()
                        )
                        cargando = false
                        res.onSuccess { url ->
                            videoUrlResultado = url
                            estado = "¡Video listo! Toca el botón para abrirlo."
                        }.onFailure { err ->
                            estado = "Error: ${err.message}"
                        }
                    }
                }
            },
            enabled = !cargando,
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
        ) {
            if (cargando) {
                CircularProgressIndicator(
                    modifier = Modifier.size(20.dp),
                    strokeWidth = 2.dp,
                    color = MaterialTheme.colorScheme.onPrimary
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text("Generando...")
            } else {
                Text("Generar $modo")
            }
        }

        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = estado,
                modifier = Modifier.padding(14.dp),
                fontSize = 14.sp,
                color = MaterialTheme.colorScheme.onSurface
            )
        }

        bitmapResultado?.let { bmp ->
            Image(
                bitmap = bmp.asImageBitmap(),
                contentDescription = "Imagen generada",
                contentScale = ContentScale.FillWidth,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
            )
            OutlinedButton(
                onClick = {
                    val ok = guardarImagenEnGaleria(context, bmp)
                    estado = if (ok) "Imagen guardada en la galería (Pictures/IA Estudio)." else "No se pudo guardar la imagen."
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Guardar en galería")
            }
        }

        videoUrlResultado?.let { url ->
            Button(
                onClick = {
                    val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
                    context.startActivity(intent)
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Ver / Descargar Video")
            }
        }
    }
}

private suspend fun generarImagenAiHorde(
    apiKey: String,
    modelName: String,
    allowNsfw: Boolean,
    prompt: String,
    onStatus: (String) -> Unit
): Result<Bitmap> = withContext(Dispatchers.IO) {
    try {
        val baseUrl = "https://aihorde.net/api/v2/generate"
        val postConn = (URL("$baseUrl/async").openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            setRequestProperty("Content-Type", "application/json")
            setRequestProperty("apikey", apiKey)
            setRequestProperty("Client-Agent", "IAEstudio:1.0:android")
            connectTimeout = 30000
            readTimeout = 30000
            doOutput = true
        }

        val params = JSONObject().apply {
            put("width", 512)
            put("height", 512)
            put("steps", 20)
            put("n", 1)
        }
        val payload = JSONObject().apply {
            put("prompt", prompt)
            put("params", params)
            put("nsfw", allowNsfw)
            put("censor_nsfw", !allowNsfw)
            put("models", JSONArray().put(modelName))
        }

        OutputStreamWriter(postConn.outputStream).use { it.write(payload.toString()) }
        val postCode = postConn.responseCode
        val postText = (if (postCode in 200..299) postConn.inputStream else postConn.errorStream)
            .bufferedReader().use { it.readText() }
        postConn.disconnect()

        if (postCode !in 200..299) {
            return@withContext Result.failure(RuntimeException("AI Horde HTTP $postCode: ${postText.take(250)}"))
        }

        val jobId = JSONObject(postText).optString("id", "")
        if (jobId.isBlank()) {
            return@withContext Result.failure(RuntimeException("AI Horde no devolvió ID de trabajo."))
        }

        // Esperar en fila (hasta ~3 minutos)
        var listo = false
        for (intento in 1..45) {
            delay(4000)
            val checkConn = (URL("$baseUrl/check/$jobId").openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                setRequestProperty("Client-Agent", "IAEstudio:1.0:android")
                connectTimeout = 20000
                readTimeout = 20000
            }
            val checkText = checkConn.inputStream.bufferedReader().use { it.readText() }
            checkConn.disconnect()

            val checkJson = JSONObject(checkText)
            if (checkJson.optBoolean("faulted", false)) {
                return@withContext Result.failure(RuntimeException("El trabajo falló en el trabajador de AI Horde."))
            }
            if (checkJson.optBoolean("done", false)) {
                listo = true
                break
            }
            val waitSec = checkJson.optInt("wait_time", 0)
            val queuePos = checkJson.optInt("queue_position", 0)
            withContext(Dispatchers.Main) {
                onStatus("AI Horde trabajando... Fila: $queuePos | Espera aprox: ${waitSec}s")
            }
        }

        if (!listo) {
            return@withContext Result.failure(RuntimeException("Tiempo de espera agotado en la fila de AI Horde."))
        }

        // Descargar resultado
        val statusConn = (URL("$baseUrl/status/$jobId").openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            setRequestProperty("Client-Agent", "IAEstudio:1.0:android")
            connectTimeout = 20000
            readTimeout = 30000
        }
        val statusText = statusConn.inputStream.bufferedReader().use { it.readText() }
        statusConn.disconnect()

        val generations = JSONObject(statusText).optJSONArray("generations")
        if (generations == null || generations.length() == 0) {
            return@withContext Result.failure(RuntimeException("AI Horde no devolvió imágenes."))
        }
        val imgValue = generations.getJSONObject(0).optString("img", "")
        if (imgValue.isBlank()) {
            return@withContext Result.failure(RuntimeException("Respuesta de imagen vacía."))
        }

        val bmp = if (imgValue.startsWith("http")) {
            val imgConn = URL(imgValue).openConnection() as HttpURLConnection
            val bytes = imgConn.inputStream.readBytes()
            imgConn.disconnect()
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
        } else {
            val bytes = Base64.decode(imgValue, Base64.DEFAULT)
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
        } ?: return@withContext Result.failure(RuntimeException("No se pudo decodificar la imagen de AI Horde."))

        Result.success(bmp)
    } catch (e: Exception) {
        Result.failure(e)
    }
}

private suspend fun generarImagenCloudflare(
    accountId: String,
    apiToken: String,
    prompt: String
): Result<Bitmap> = withContext(Dispatchers.IO) {
    if (accountId.isBlank() || apiToken.isBlank()) {
        return@withContext Result.failure(IllegalArgumentException("Falta el Account ID o el API Token de Cloudflare."))
    }
    try {
        val endpoint = "https://api.cloudflare.com/client/v4/accounts/$accountId/ai/run/@cf/black-forest-labs/flux-1-schnell"
        val conn = (URL(endpoint).openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            setRequestProperty("Authorization", "Bearer $apiToken")
            setRequestProperty("Content-Type", "application/json")
            connectTimeout = 30000
            readTimeout = 90000
            doOutput = true
        }

        val body = JSONObject().apply {
            put("prompt", prompt)
            put("steps", 4)
        }
        OutputStreamWriter(conn.outputStream).use { it.write(body.toString()) }

        val code = conn.responseCode
        val stream = if (code in 200..299) conn.inputStream else conn.errorStream
        val text = stream.bufferedReader().use { it.readText() }
        conn.disconnect()

        if (code !in 200..299) {
            return@withContext Result.failure(RuntimeException("HTTP $code: ${text.take(300)}"))
        }

        val json = JSONObject(text)
        val resultObj = json.optJSONObject("result")
        val imageBase64 = resultObj?.optString("image", "").orEmpty()
        if (imageBase64.isBlank()) {
            return@withContext Result.failure(RuntimeException("Respuesta sin imagen base64."))
        }

        val bytes = Base64.decode(imageBase64, Base64.DEFAULT)
        val bmp = BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
            ?: return@withContext Result.failure(RuntimeException("No se pudo decodificar la imagen."))
        Result.success(bmp)
    } catch (e: Exception) {
        Result.failure(e)
    }
}

private suspend fun generarVideoGradio(
    spaceUrl: String,
    apiName: String,
    hfToken: String,
    prompt: String
): Result<String> = withContext(Dispatchers.IO) {
    if (spaceUrl.isBlank()) {
        return@withContext Result.failure(IllegalArgumentException("Ingresa la URL del Space (.hf.space)."))
    }
    try {
        val postUrl = "$spaceUrl/call/$apiName"
        val postConn = (URL(postUrl).openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            setRequestProperty("Content-Type", "application/json")
            if (hfToken.isNotBlank()) setRequestProperty("Authorization", "Bearer $hfToken")
            connectTimeout = 30000
            readTimeout = 60000
            doOutput = true
        }

        val payload = JSONObject().put("data", JSONArray().put(prompt))
        OutputStreamWriter(postConn.outputStream).use { it.write(payload.toString()) }

        val postCode = postConn.responseCode
        val postText = (if (postCode in 200..299) postConn.inputStream else postConn.errorStream)
            .bufferedReader().use { it.readText() }
        postConn.disconnect()

        if (postCode !in 200..299) {
            return@withContext Result.failure(RuntimeException("POST HTTP $postCode: ${postText.take(250)}"))
        }

        val eventId = JSONObject(postText).optString("event_id", "")
        if (eventId.isBlank()) {
            return@withContext Result.failure(RuntimeException("El Space no devolvió event_id."))
        }

        val getUrl = "$spaceUrl/call/$apiName/$eventId"
        val getConn = (URL(getUrl).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            if (hfToken.isNotBlank()) setRequestProperty("Authorization", "Bearer $hfToken")
            connectTimeout = 30000
            readTimeout = 240000
        }

        val reader = BufferedReader(InputStreamReader(getConn.inputStream))
        var currentEvent = ""
        var videoUrl: String? = null
        var errorMsg: String? = null

        var line = reader.readLine()
        while (line != null) {
            if (line.startsWith("event:")) {
                currentEvent = line.removePrefix("event:").trim()
            } else if (line.startsWith("data:")) {
                val dataStr = line.removePrefix("data:").trim()
                if (currentEvent == "error") {
                    errorMsg = dataStr.take(300)
                    break
                } else if (currentEvent == "complete") {
                    val arr = JSONArray(dataStr)
                    if (arr.length() > 0) {
                        val first = arr.get(0)
                        videoUrl = when (first) {
                            is JSONObject -> first.optString("url").ifBlank {
                                val p = first.optString("path")
                                if (p.startsWith("http")) p else if (p.isNotBlank()) "$spaceUrl/file=$p" else ""
                            }
                            is String -> first
                            else -> null
                        }
                    }
                    break
                }
            }
            line = reader.readLine()
        }
        reader.close()
        getConn.disconnect()

        if (!errorMsg.isNullOrBlank()) {
            return@withContext Result.failure(RuntimeException("Space error: $errorMsg"))
        }
        if (videoUrl.isNullOrBlank()) {
            return@withContext Result.failure(RuntimeException("No se encontró URL de video en la respuesta del Space."))
        }
        Result.success(videoUrl)
    } catch (e: Exception) {
        Result.failure(e)
    }
}

private fun guardarImagenEnGaleria(context: Context, bitmap: Bitmap): Boolean {
    return try {
        val filename = "IAEstudio_${System.currentTimeMillis()}.jpg"
        val values = ContentValues().apply {
            put(MediaStore.Images.Media.DISPLAY_NAME, filename)
            put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg")
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                put(MediaStore.Images.Media.RELATIVE_PATH, "Pictures/IA Estudio")
            }
        }
        val uri = context.contentResolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
            ?: return false
        context.contentResolver.openOutputStream(uri)?.use { out ->
            bitmap.compress(Bitmap.CompressFormat.JPEG, 95, out)
        }
        true
    } catch (_: Exception) {
        false
    }
}
