package com.example.tnapp

import android.Manifest
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.lifecycleScope
import coil.compose.rememberAsyncImagePainter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.asRequestBody
import retrofit2.awaitResponse
import java.io.File

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Pide permiso de almacenamiento / galería si hace falta
        registerForActivityResult(ActivityResultContracts.RequestPermission()) {}.launch(
            Manifest.permission.READ_EXTERNAL_STORAGE
        )

        setContent {
            MaterialTheme {
                Surface(modifier = Modifier.fillMaxSize()) {
                    InferenceScreen()
                }
            }
        }
    }

    @Composable
    fun InferenceScreen() {
        val context = LocalContext.current
        var imageUri by remember { mutableStateOf<Uri?>(null) }
        var resultText by remember { mutableStateOf("Sube una imagen para predecir") }
        val pickImageLauncher = rememberLauncherForActivityResult(
            contract = ActivityResultContracts.GetContent()
        ) { uri: Uri? ->
            imageUri = uri
            resultText = "Procesando..."
            if (uri != null) {
                val file = FileUtil.from(context, uri)
                sendImage(file) { result ->
                    resultText = result
                }
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            Text("Keras API Inference", style = MaterialTheme.typography.headlineSmall)

            if (imageUri != null) {
                Image(
                    painter = rememberAsyncImagePainter(imageUri),
                    contentDescription = null,
                    modifier = Modifier
                        .size(240.dp)
                        .padding(8.dp)
                )
            }

            Button(
                onClick = { pickImageLauncher.launch("image/*") },
                shape = RoundedCornerShape(8.dp)
            ) {
                Text("Seleccionar imagen")
            }

            Text(
                text = resultText,
                modifier = Modifier.padding(8.dp)
            )
        }
    }

    private fun sendImage(file: File, onResult: (String) -> Unit) {
        lifecycleScope.launch(Dispatchers.IO) {
            try {
                val reqBody = file.asRequestBody("image/jpeg".toMediaType())
                val part = MultipartBody.Part.createFormData("file", file.name, reqBody)
                val response = ApiClient.api.predict(part, topk = 5).awaitResponse()
                val result = if (response.isSuccessful) {
                    val preds = response.body()?.results
                    preds?.joinToString("\n") { "${it.label}: ${(it.score * 100).toInt()}%" }
                        ?: "Sin resultados"
                } else {
                    "Error HTTP ${response.code()}"
                }
                onResult(result)
            } catch (e: Exception) {
                onResult("Error de red: ${e.message}")
            }
        }
    }
}
