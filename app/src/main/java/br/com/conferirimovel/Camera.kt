package br.com.conferirimovel

import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.view.CameraController
import androidx.camera.view.LifecycleCameraController
import androidx.camera.view.PreviewView
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import java.io.File

@Composable
fun Capture(title: String, newFile: () -> File, cancel: () -> Unit,
            failure: (String) -> Unit, success: (File) -> Unit) {
    val context = LocalContext.current
    val owner = LocalLifecycleOwner.current
    val controller = remember(context) {
        LifecycleCameraController(context).apply {
            setEnabledUseCases(CameraController.IMAGE_CAPTURE)
            imageCaptureMode = ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY
        }
    }
    var saving by remember { mutableStateOf(false) }
    var ready by remember { mutableStateOf(false) }
    val executor = remember(context) { ContextCompat.getMainExecutor(context) }
    val active = remember { java.util.concurrent.atomic.AtomicBoolean(true) }
    DisposableEffect(controller, owner) {
        active.set(true)
        try {
            controller.bindToLifecycle(owner)
            val initialized = controller.initializationFuture
            initialized.addListener({
                if (active.get()) {
                    try {
                        initialized.get()
                        if (!controller.hasCamera(CameraSelector.DEFAULT_BACK_CAMERA)) {
                            controller.cameraSelector = CameraSelector.DEFAULT_FRONT_CAMERA
                        }
                        ready = true
                    } catch (_: Exception) {
                        failure("A câmera não está disponível. Continue por texto.")
                    }
                }
            }, executor)
        } catch (_: Exception) {
            failure("Não foi possível iniciar a câmera. Continue por texto.")
        }
        onDispose { active.set(false); controller.unbind() }
    }
    Dialog(onDismissRequest = { if (!saving) cancel() }, properties = DialogProperties(
        usePlatformDefaultWidth = false, dismissOnClickOutside = false)) {
        Surface(Modifier.fillMaxSize()) {
            Column(Modifier.fillMaxSize().safeDrawingPadding().padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Section(title)
                AndroidView(factory = { c ->
                    PreviewView(c).apply {
                        implementationMode = PreviewView.ImplementationMode.COMPATIBLE
                        scaleType = PreviewView.ScaleType.FIT_CENTER
                        this.controller = controller
                    }
                }, modifier = Modifier.fillMaxWidth().weight(1f))
                if (!ready) LinearProgressIndicator(Modifier.fillMaxWidth())
                Button(modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp),
                    enabled = ready && !saving, onClick = {
                        saving = true
                        val file = newFile()
                        try {
                            val options = ImageCapture.OutputFileOptions.Builder(file).build()
                            controller.takePicture(options, executor, object : ImageCapture.OnImageSavedCallback {
                                override fun onImageSaved(result: ImageCapture.OutputFileResults) {
                                    success(file)
                                }
                                override fun onError(exception: ImageCaptureException) {
                                    file.delete()
                                    failure("Não foi possível salvar a foto. Confira o espaço livre.")
                                }
                            })
                        } catch (_: Exception) {
                            file.delete()
                            failure("A câmera não está pronta. Tente de novo.")
                        }
                    }) { Text(if (saving) "Salvando…" else "Tirar foto") }
                TextButton(onClick = cancel, enabled = !saving, modifier = Modifier.fillMaxWidth()) { Text("Cancelar") }
            }
        }
    }
}
