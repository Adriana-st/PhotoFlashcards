package ie.atu.photoflashcards.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.view.LifecycleCameraController
import androidx.camera.view.PreviewView
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import ie.atu.photoflashcards.R
import ie.atu.photoflashcards.ui.AppViewModelProvider
import ie.atu.photoflashcards.ui.components.CardPhoto
import ie.atu.photoflashcards.ui.theme.PhotoFlashcardsTheme
import kotlinx.coroutines.launch
import java.io.File

/**
 * Camera screen: asks for camera permission, shows the live CameraX preview, takes a photo,
 * then asks "Use this photo?". The chosen photo's file path is handed back to the card form.
 */
@Composable
fun CameraScreen(
    onBack: () -> Unit,
    onPhotoTaken: (path: String) -> Unit,
    viewModel: CameraViewModel = viewModel(factory = AppViewModelProvider.Factory),
) {
    val context = LocalContext.current

    // Is the camera permission granted right now? Checked when the screen opens.
    var hasPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
        )
    }
    // true after the user said no, so the screen can explain how to turn it on
    var permissionDenied by rememberSaveable { mutableStateOf(false) }

    // Shows Android's own "Allow camera?" prompt; the lambda gets the user's answer
    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        hasPermission = granted
        permissionDenied = !granted
    }

    val capturedPhotoPath by viewModel.capturedPhotoPath.collectAsStateWithLifecycle()
    val photoPath = capturedPhotoPath

    when {
        !hasPermission -> CameraPermissionContent(
            permissionDenied = permissionDenied,
            onAllowClick = { permissionLauncher.launch(Manifest.permission.CAMERA) },
            onBack = onBack,
        )

        photoPath != null -> PhotoReviewContent(
            photoPath = photoPath,
            onRetakeClick = viewModel::retake,
            onUsePhotoClick = {
                viewModel.usePhoto()
                onPhotoTaken(photoPath)
            },
        )

        else -> CameraPreviewContent(
            newPhotoFile = viewModel::newPhotoFile,
            onPhotoCaptured = viewModel::onPhotoCaptured,
            onClose = onBack,
        )
    }
}

// Explains why the camera is needed, before Android's own prompt (Figma 10)
@Composable
fun CameraPermissionContent(
    permissionDenied: Boolean,
    onAllowClick: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Scaffold(modifier = modifier, topBar = { CameraTopBar(title = "New photo", onClose = onBack) }) { innerPadding ->
        // Scrolls, so nothing is cut off on a short screen (e.g. landscape)
        BoxWithConstraints(Modifier.padding(innerPadding).fillMaxSize(), contentAlignment = Alignment.TopCenter) {
            Column(
                modifier = Modifier
                    .widthIn(max = 600.dp) // readable width on wide screens
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    // At least as tall as the screen, so the content stays centred when it fits
                    .heightIn(min = maxHeight)
                    .padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_photo_camera),
                    contentDescription = null,
                    modifier = Modifier.size(64.dp),
                    tint = MaterialTheme.colorScheme.primary,
                )
                Text(
                    text = "Allow Photo Flashcards to take pictures?",
                    style = MaterialTheme.typography.headlineSmall,
                    textAlign = TextAlign.Center,
                )
                Text(
                    text = "The camera is used only to photograph objects for your cards. Photos stay on your phone.",
                    style = MaterialTheme.typography.bodyLarge,
                    textAlign = TextAlign.Center,
                )
                if (permissionDenied) {
                    // If Android stops asking, the user can still turn it on in the phone's settings
                    Text(
                        text = "Camera access is off. If no prompt appears, turn it on in Settings > Apps > " +
                            "Photo Flashcards > Permissions. You can still save the card without a photo.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.error,
                        textAlign = TextAlign.Center,
                    )
                }
                Button(onClick = onAllowClick, modifier = Modifier.fillMaxWidth()) { Text("Allow camera") }
                TextButton(onClick = onBack) { Text("Not now") }
            }
        }
    }
}

// Live camera preview with a shutter button
@Composable
private fun CameraPreviewContent(
    newPhotoFile: () -> File,
    onPhotoCaptured: (String) -> Unit,
    onClose: () -> Unit,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    var isCapturing by remember { mutableStateOf(false) }

    // CameraX controller: sets up the preview and photo capture for the back camera
    val cameraController = remember { LifecycleCameraController(context) }

    // Bind the camera to this screen's lifecycle: it starts when the screen is visible and stops
    // when it is hidden or closed, so the camera is never left running in the background
    DisposableEffect(lifecycleOwner) {
        cameraController.bindToLifecycle(lifecycleOwner)
        onDispose { cameraController.unbind() }
    }

    Scaffold(
        topBar = { CameraTopBar(title = "Take a photo", onClose = onClose) },
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { innerPadding ->
        // BoxWithConstraints: a Box that also knows its size, so the shutter can move in landscape
        BoxWithConstraints(Modifier.padding(innerPadding).fillMaxSize().background(Color.Black)) {
            // Landscape: shutter on the right, where the thumb is (like the phone's own camera app)
            val shutterPosition = if (maxWidth > maxHeight) Alignment.CenterEnd else Alignment.BottomCenter

            // PreviewView is a classic Android View; AndroidView puts it inside Compose
            AndroidView(
                factory = { viewContext ->
                    PreviewView(viewContext).apply {
                        controller = cameraController
                        scaleType = PreviewView.ScaleType.FILL_CENTER
                    }
                },
                modifier = Modifier.fillMaxSize(),
            )
            Text(
                text = "Fit the object inside the frame",
                color = Color.White,
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.align(Alignment.TopCenter).padding(16.dp),
            )
            // Shutter button
            FilledIconButton(
                onClick = {
                    isCapturing = true
                    val file = newPhotoFile()
                    cameraController.takePicture(
                        ImageCapture.OutputFileOptions.Builder(file).build(),
                        // Run the result on the main thread, because it updates the screen
                        ContextCompat.getMainExecutor(context),
                        object : ImageCapture.OnImageSavedCallback {
                            override fun onImageSaved(output: ImageCapture.OutputFileResults) {
                                isCapturing = false
                                onPhotoCaptured(file.absolutePath)
                            }

                            override fun onError(exception: ImageCaptureException) {
                                isCapturing = false
                                file.delete()
                                scope.launch { snackbarHostState.showSnackbar("Couldn't take the photo. Please try again.") }
                            }
                        },
                    )
                },
                enabled = !isCapturing,
                shape = CircleShape,
                modifier = Modifier.align(shutterPosition).padding(24.dp).size(72.dp),
            ) {
                if (isCapturing) {
                    CircularProgressIndicator(modifier = Modifier.size(32.dp))
                } else {
                    Icon(painterResource(R.drawable.ic_photo_camera), contentDescription = "Take photo")
                }
            }
        }
    }
}

// "Use this photo?" with Retake and Use photo (Figma 12)
@Composable
private fun PhotoReviewContent(photoPath: String, onRetakeClick: () -> Unit, onUsePhotoClick: () -> Unit) {
    Scaffold(
        topBar = {
            TopAppBar(title = { Text("Use this photo?") })
        },
        bottomBar = {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    // Keep clear of the gesture bar and, in landscape, of the camera cutout at the side
                    .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom))
                    .padding(16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                OutlinedButton(onClick = onRetakeClick, modifier = Modifier.weight(1f)) { Text("Retake") }
                Button(onClick = onUsePhotoClick, modifier = Modifier.weight(1f)) { Text("Use photo") }
            }
        },
    ) { innerPadding ->
        CardPhoto(
            path = photoPath,
            contentDescription = "The photo you just took",
            contentScale = ContentScale.Fit,
            modifier = Modifier.padding(innerPadding).fillMaxSize().background(Color.Black),
        )
    }
}

@Composable
private fun CameraTopBar(title: String, onClose: () -> Unit) {
    TopAppBar(
        title = { Text(title) },
        navigationIcon = {
            IconButton(onClick = onClose) {
                Icon(painterResource(R.drawable.ic_close), contentDescription = "Close camera")
            }
        },
    )
}

@Preview(showBackground = true)
@Composable
private fun CameraPermissionPreview() {
    PhotoFlashcardsTheme {
        CameraPermissionContent(permissionDenied = true, onAllowClick = {}, onBack = {})
    }
}
