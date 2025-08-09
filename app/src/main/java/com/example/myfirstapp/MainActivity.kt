package com.example.myfirstapp

import android.Manifest
import android.content.pm.PackageManager
import android.os.Bundle
import android.util.Log
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.Preview as CameraXPreview // Aliasing to avoid conflict with Compose Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.tooling.preview.Preview // Compose Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.concurrent.futures.await // For ListenableFuture.await()
import androidx.core.content.ContextCompat
import androidx.lifecycle.LifecycleOwner
import com.example.myfirstapp.ui.theme.MyFirstAppTheme // Ensure this path is correct

class MainActivity : ComponentActivity() {

    // State to manage if camera permission is granted and if we should show the preview
    private var showCameraPreview by mutableStateOf(false)

    // ActivityResultLauncher for permission request
    private val requestPermissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { isGranted ->
            if (isGranted) {
                Log.d("MainActivity", "Camera permission granted.")
                showCameraPreview = true
            } else {
                Log.d("MainActivity", "Camera permission denied.")
                showCameraPreview = false
                // Optionally, show a toast or a more persistent message
                Toast.makeText(this, "Camera permission is required to use the camera.", Toast.LENGTH_LONG).show()
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Check and request camera permission
        checkAndRequestCameraPermission()

        setContent {
            MyFirstAppTheme {
                Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    Column(modifier = Modifier.fillMaxSize()) {
                        // Half screen for camera
                        if (showCameraPreview) {
                            CameraPreviewComposable(modifier = Modifier.weight(1f))
                        } else {
                            // Placeholder or message when camera permission is not granted or preview is not ready
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxSize()
                                    .background(Color.DarkGray),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    "Camera permission needed or preview initializing...",
                                    color = Color.White
                                )
                            }
                        }

                        // Half screen for chat
                        ChatInputComposable(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth() // Ensure chat input takes full width of its allocated space
                                .background(MaterialTheme.colorScheme.surfaceVariant) // Use theme colors
                        )
                    }
                }
            }
        }
    }

    private fun checkAndRequestCameraPermission() {
        when (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA)) {
            PackageManager.PERMISSION_GRANTED -> {
                Log.d("MainActivity", "Camera permission already granted.")
                showCameraPreview = true
            }
            else -> {
                Log.d("MainActivity", "Requesting camera permission.")
                requestPermissionLauncher.launch(Manifest.permission.CAMERA)
            }
        }
    }
}

@Composable
fun CameraPreviewComposable(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val lifecycleOwner: LifecycleOwner = LocalLifecycleOwner.current
    // Create and remember PreviewView
    val previewView = remember { PreviewView(context) }

    // Use LaunchedEffect to bind the camera lifecycle
    LaunchedEffect(lifecycleOwner) { // Re-run if lifecycleOwner changes
        val cameraProviderFuture = ProcessCameraProvider.getInstance(context)
        try {
            val cameraProvider = cameraProviderFuture.await() // Suspend until the provider is available

            // Build the Preview use case
            val cameraXPreview = CameraXPreview.Builder().build().also {
                it.setSurfaceProvider(previewView.surfaceProvider)
            }

            // Select back camera as a default
            val cameraSelector = CameraSelector.DEFAULT_BACK_CAMERA

            // Unbind use cases before rebinding
            cameraProvider.unbindAll()

            // Bind use cases to camera
            cameraProvider.bindToLifecycle(
                lifecycleOwner,
                cameraSelector,
                cameraXPreview
            )
            Log.d("CameraPreview", "Camera bound to lifecycle.")
        } catch (exc: Exception) {
            Log.e("CameraPreview", "Use case binding failed", exc)
            // Optionally, show an error message to the user via a Toast or a state update
            Toast.makeText(context, "Could not start camera: ${exc.message}", Toast.LENGTH_LONG).show()
        }
    }

    // Embed Android View (PreviewView) in Compose
    AndroidView(
        factory = { previewView },
        modifier = modifier.fillMaxSize()
    )
}

@Composable
fun ChatInputComposable(modifier: Modifier = Modifier) {
    var message by remember { mutableStateOf("") }
    val context = LocalContext.current // Get context for Toast

    Column(
        modifier = modifier
            .padding(16.dp)
            .fillMaxSize(), // Allow Column to fill its weighted space
        verticalArrangement = Arrangement.Center, // Center content vertically
        horizontalAlignment = Alignment.CenterHorizontally // Center content horizontally
    ) {
        OutlinedTextField(
            value = message,
            onValueChange = { message = it },
            label = { Text("Type your message") },
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(modifier = Modifier.height(16.dp))
        Button(
            onClick = {
                if (message.isNotBlank()) {
                    // Here you can call API to send the message
                    Log.d("ChatInput", "Sending message: $message")
                    Toast.makeText(context, "Message sent: $message", Toast.LENGTH_SHORT).show()
                    message = "" // Clear the input field after sending
                } else {
                    Toast.makeText(context, "Message cannot be empty", Toast.LENGTH_SHORT).show()
                }
            },
            modifier = Modifier.fillMaxWidth(0.5f) // Make button take half the width
        ) {
            Text("Send")
        }
    }
}

// Standard Composable Preview
@Preview(showBackground = true, name = "Full App Preview")
@Composable
fun DefaultPreview() {
    MyFirstAppTheme {
        Column(modifier = Modifier.fillMaxSize()) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxSize()
                    .background(Color.Gray),
                contentAlignment = Alignment.Center
            ) {
                Text("Camera Preview Area (Placeholder for Preview)")
            }
            ChatInputComposable(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surfaceVariant)
            )
        }
    }
}

@Preview(showBackground = true, name = "Chat Input Preview")
@Composable
fun ChatInputPreview() {
    MyFirstAppTheme {
        ChatInputComposable(modifier = Modifier.background(MaterialTheme.colorScheme.surfaceVariant))
    }
}
