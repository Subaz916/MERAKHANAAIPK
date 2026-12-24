package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.graphics.Matrix
import android.os.Build
import android.provider.MediaStore
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Cameraswitch
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.data.ConfidenceLevel
import com.example.data.DetectedFoodItem
import com.example.data.MealCategory
import com.example.data.QuantityUnit
import com.example.ui.ScanUiState
import com.example.ui.components.SectionCard
import com.example.ui.components.TagPill
import com.example.ui.theme.MacroCarbs
import com.example.ui.theme.MacroFat
import com.example.ui.theme.MacroFiber
import com.example.ui.theme.MacroProtein
import kotlin.math.roundToInt

@Composable
fun FoodScannerScreen(
    scanState: ScanUiState,
    ramadanMode: Boolean,
    onAnalyzeBitmap: (Bitmap) -> Unit,
    onUpdateItem: (DetectedFoodItem) -> Unit,
    onSaveItems: (List<DetectedFoodItem>, MealCategory) -> Unit,
    onReset: () -> Unit,
    onCancel: () -> Unit
) {
    val context = LocalContext.current
    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED
        )
    }
    var pendingPreviewBitmap by remember { mutableStateOf<Bitmap?>(null) }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasCameraPermission = granted
    }

    // Zero-permission Android Photo Picker (Google Play compliant)
    val photoPickerLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            try {
                val bmp = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    val source = ImageDecoder.createSource(context.contentResolver, uri)
                    ImageDecoder.decodeBitmap(source).copy(Bitmap.Config.ARGB_8888, false)
                } else {
                    @Suppress("DEPRECATION")
                    MediaStore.Images.Media.getBitmap(context.contentResolver, uri)
                }
                pendingPreviewBitmap = bmp
            } catch (_: Exception) {
                pendingPreviewBitmap = null
            }
        }
    }

    when (scanState) {
        is ScanUiState.Idle -> {
            val previewBmp = pendingPreviewBitmap
            if (previewBmp != null) {
                ImagePreviewConfirmView(
                    bitmap = previewBmp,
                    onAnalyze = {
                        onAnalyzeBitmap(previewBmp)
                        pendingPreviewBitmap = null
                    },
                    onRetake = { pendingPreviewBitmap = null },
                    onCancel = {
                        pendingPreviewBitmap = null
                        onCancel()
                    }
                )
            } else {
                CameraCaptureView(
                    hasCameraPermission = hasCameraPermission,
                    onRequestPermission = { cameraPermissionLauncher.launch(Manifest.permission.CAMERA) },
                    onOpenGallery = {
                        photoPickerLauncher.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    onCaptured = { bmp -> pendingPreviewBitmap = bmp },
                    onCancel = onCancel
                )
            }
        }

        is ScanUiState.Analyzing -> {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.background)
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(56.dp),
                        color = MaterialTheme.colorScheme.primary,
                        strokeWidth = 4.dp
                    )
                    Spacer(Modifier.height(18.dp))
                    Text(
                        text = "Analyzing Pakistani & international foods...",
                        style = MaterialTheme.typography.titleMedium,
                        textAlign = TextAlign.Center
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "Identifying dishes, ingredients, portions & macros",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                    Spacer(Modifier.height(20.dp))
                    OutlinedButton(onClick = onReset) {
                        Text("Cancel")
                    }
                }
            }
        }

        is ScanUiState.Error -> {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.background)
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                SectionCard {
                    Icon(
                        imageVector = Icons.Filled.Warning,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(36.dp)
                    )
                    Spacer(Modifier.height(12.dp))
                    Text("Scan could not be completed", style = MaterialTheme.typography.titleLarge)
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = scanState.message,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(16.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(onClick = onReset, modifier = Modifier.weight(1f)) {
                            Text("Try Again")
                        }
                        OutlinedButton(onClick = onCancel, modifier = Modifier.weight(1f)) {
                            Text("Back")
                        }
                    }
                }
            }
        }

        is ScanUiState.Review -> {
            ScanReviewView(
                state = scanState,
                ramadanMode = ramadanMode,
                onUpdateItem = onUpdateItem,
                onSaveItems = onSaveItems,
                onScanAgain = {
                    pendingPreviewBitmap = null
                    onReset()
                },
                onCancel = {
                    pendingPreviewBitmap = null
                    onReset()
                    onCancel()
                }
            )
        }
    }
}

@Composable
private fun CameraCaptureView(
    hasCameraPermission: Boolean,
    onRequestPermission: () -> Unit,
    onOpenGallery: () -> Unit,
    onCaptured: (Bitmap) -> Unit,
    onCancel: () -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var lensFacing by remember { mutableIntStateOf(CameraSelector.LENS_FACING_BACK) }
    val imageCapture = remember { ImageCapture.Builder().setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY).build() }
    var captureError by remember { mutableStateOf<String?>(null) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF0D1712))
    ) {
        if (hasCameraPermission) {
            val previewView = remember { PreviewView(context) }

            DisposableEffect(lensFacing, lifecycleOwner) {
                val cameraProviderFuture = ProcessCameraProvider.getInstance(context)
                val executor = ContextCompat.getMainExecutor(context)
                cameraProviderFuture.addListener({
                    try {
                        val cameraProvider = cameraProviderFuture.get()
                        val preview = Preview.Builder().build().also {
                            it.surfaceProvider = previewView.surfaceProvider
                        }
                        val selector = CameraSelector.Builder().requireLensFacing(lensFacing).build()
                        cameraProvider.unbindAll()
                        cameraProvider.bindToLifecycle(lifecycleOwner, selector, preview, imageCapture)
                    } catch (e: Exception) {
                        captureError = e.localizedMessage ?: "Camera unavailable on this device."
                    }
                }, executor)
                onDispose {
                    try {
                        cameraProviderFuture.get().unbindAll()
                    } catch (_: Exception) {
                    }
                }
            }

            AndroidView(
                factory = { previewView },
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(28.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Text(
                    text = "Camera Access Needed",
                    style = MaterialTheme.typography.headlineSmall,
                    color = Color.White
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    text = "Grant camera permission to scan Pakistani and international meals live, or choose a photo from your gallery.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White.copy(alpha = 0.8f),
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(18.dp))
                Button(
                    onClick = onRequestPermission,
                    modifier = Modifier.testTag("grant_camera_button")
                ) {
                    Text("Allow Camera")
                }
                Spacer(Modifier.height(10.dp))
                OutlinedButton(onClick = onOpenGallery) {
                    Icon(Icons.Filled.PhotoLibrary, contentDescription = null, tint = Color.White)
                    Spacer(Modifier.width(6.dp))
                    Text("Choose from Gallery", color = Color.White)
                }
            }
        }

        // Top Bar Controls
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = CircleShape,
                color = Color.Black.copy(alpha = 0.45f)
            ) {
                IconButton(
                    onClick = onCancel,
                    modifier = Modifier.testTag("scanner_cancel_button")
                ) {
                    Icon(Icons.Filled.Close, contentDescription = "Cancel", tint = Color.White)
                }
            }
            Surface(
                shape = RoundedCornerShape(50),
                color = Color.Black.copy(alpha = 0.45f)
            ) {
                Text(
                    text = "Mera Khana AI Scanner",
                    style = MaterialTheme.typography.labelLarge,
                    color = Color.White,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                )
            }
            Surface(
                shape = CircleShape,
                color = Color.Black.copy(alpha = 0.45f)
            ) {
                IconButton(
                    onClick = {
                        lensFacing = if (lensFacing == CameraSelector.LENS_FACING_BACK) {
                            CameraSelector.LENS_FACING_FRONT
                        } else {
                            CameraSelector.LENS_FACING_BACK
                        }
                    },
                    modifier = Modifier.testTag("scanner_switch_camera_button")
                ) {
                    Icon(Icons.Filled.Cameraswitch, contentDescription = "Switch camera", tint = Color.White)
                }
            }
        }

        if (captureError != null) {
            Surface(
                color = MaterialTheme.colorScheme.errorContainer,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(24.dp)
            ) {
                Text(
                    text = captureError.orEmpty(),
                    color = MaterialTheme.colorScheme.onErrorContainer,
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.padding(12.dp)
                )
            }
        }

        // Bottom Controls (Gallery + Shutter)
        Row(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .background(Color.Black.copy(alpha = 0.48f))
                .padding(horizontal = 28.dp, vertical = 20.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = CircleShape,
                color = Color.White.copy(alpha = 0.2f),
                modifier = Modifier.size(52.dp)
            ) {
                IconButton(
                    onClick = onOpenGallery,
                    modifier = Modifier.testTag("scanner_gallery_button")
                ) {
                    Icon(Icons.Filled.PhotoLibrary, contentDescription = "Pick from gallery", tint = Color.White)
                }
            }

            // Capture Shutter Button
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primary,
                border = BorderStroke(4.dp, Color.White),
                modifier = Modifier
                    .size(72.dp)
                    .clip(CircleShape)
                    .clickable(enabled = hasCameraPermission) {
                        imageCapture.takePicture(
                            ContextCompat.getMainExecutor(context),
                            object : ImageCapture.OnImageCapturedCallback() {
                                override fun onCaptureSuccess(image: ImageProxy) {
                                    val bmp = imageProxyToBitmap(image)
                                    image.close()
                                    if (bmp != null) onCaptured(bmp)
                                }

                                override fun onError(exception: ImageCaptureException) {
                                    captureError = exception.localizedMessage ?: "Capture failed."
                                }
                            }
                        )
                    }
                    .testTag("scanner_capture_button")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Filled.Check,
                        contentDescription = "Capture meal photo",
                        tint = Color.Transparent
                    )
                }
            }

            Spacer(Modifier.size(52.dp))
        }
    }
}

private fun imageProxyToBitmap(image: ImageProxy): Bitmap? {
    val buffer = image.planes.firstOrNull()?.buffer ?: return null
    val bytes = ByteArray(buffer.remaining())
    buffer.get(bytes)
    val raw = BitmapFactory.decodeByteArray(bytes, 0, bytes.size) ?: return null
    val rotation = image.imageInfo.rotationDegrees
    if (rotation == 0) return raw
    val matrix = Matrix().apply { postRotate(rotation.toFloat()) }
    return Bitmap.createBitmap(raw, 0, 0, raw.width, raw.height, matrix, true)
}

@Composable
private fun ImagePreviewConfirmView(
    bitmap: Bitmap,
    onAnalyze: () -> Unit,
    onRetake: () -> Unit,
    onCancel: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(16.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Column {
            Text("Confirm Photo", style = MaterialTheme.typography.headlineSmall)
            Text(
                "Make sure the full plate is clearly visible for accurate multi-item detection.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(14.dp))
            Image(
                bitmap = bitmap.asImageBitmap(),
                contentDescription = "Captured meal preview",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(360.dp)
                    .clip(RoundedCornerShape(22.dp))
            )
        }

        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Button(
                onClick = onAnalyze,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("analyze_photo_button")
            ) {
                Text("Identify Food with AI")
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(
                    onClick = onRetake,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                ) {
                    Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Retake")
                }
                OutlinedButton(
                    onClick = onCancel,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                ) {
                    Text("Cancel")
                }
            }
        }
    }
}

@Composable
private fun ScanReviewView(
    state: ScanUiState.Review,
    ramadanMode: Boolean,
    onUpdateItem: (DetectedFoodItem) -> Unit,
    onSaveItems: (List<DetectedFoodItem>, MealCategory) -> Unit,
    onScanAgain: () -> Unit,
    onCancel: () -> Unit
) {
    val mealOptions = if (ramadanMode) {
        listOf(MealCategory.SEHRI, MealCategory.IFTAR, MealCategory.DINNER, MealCategory.SNACKS)
    } else {
        listOf(MealCategory.BREAKFAST, MealCategory.LUNCH, MealCategory.DINNER, MealCategory.SNACKS)
    }
    var selectedMeal by remember { mutableStateOf(mealOptions.first()) }
    var editingItem by remember { mutableStateOf<DetectedFoodItem?>(null) }

    val selectedItems = state.result.items.filter { it.selected }
    val totalCalories = selectedItems.sumOf { it.calories }
    val totalProtein = selectedItems.sumOf { it.proteinG }
    val totalCarbs = selectedItems.sumOf { it.carbsG }
    val totalFat = selectedItems.sumOf { it.fatG }
    val totalFiber = selectedItems.sumOf { it.fiberG }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Image(
                bitmap = state.bitmap.asImageBitmap(),
                contentDescription = "Scanned food photo",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(190.dp)
                    .clip(RoundedCornerShape(20.dp))
            )
        }

        item {
            SectionCard {
                Text(
                    text = if (state.result.items.size == 1) {
                        "Food Detected: ${state.result.items.first().foodName}"
                    } else {
                        "${state.result.items.size} Food Items Detected"
                    },
                    style = MaterialTheme.typography.headlineSmall
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = state.result.overallSummary,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(10.dp))
                Surface(
                    color = Color(0xFFFEF3C7),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(10.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Icon(
                            Icons.Filled.Warning,
                            contentDescription = null,
                            tint = Color(0xFFB45309),
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = state.result.uncertaintyWarning.ifBlank {
                                "Image-based nutrition values are estimates only. Review dishes, oil/ghee, and portions before saving."
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFF92400E)
                        )
                    }
                }
            }
        }

        // Combined Totals Summary
        if (selectedItems.isNotEmpty()) {
            item {
                SectionCard {
                    Text("Combined Selected Totals", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        MiniMacro("${totalCalories.roundToInt()}", "kcal", MaterialTheme.colorScheme.primary)
                        MiniMacro("${totalProtein.roundToInt()}g", "Protein", MacroProtein)
                        MiniMacro("${totalCarbs.roundToInt()}g", "Carbs", MacroCarbs)
                        MiniMacro("${totalFat.roundToInt()}g", "Fat", MacroFat)
                        MiniMacro("${totalFiber.roundToInt()}g", "Fiber", MacroFiber)
                    }
                }
            }
        }

        // Detected Items List with Live Portion & Unit Conversion
        items(state.result.items, key = { it.localId }) { item ->
            SectionCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Checkbox(
                        checked = item.selected,
                        onCheckedChange = { onUpdateItem(item.copy(selected = it)) }
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(item.foodName, style = MaterialTheme.typography.titleMedium)
                        Text(
                            text = "${item.category} • ~${item.effectiveGrams.roundToInt()}g",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(onClick = { editingItem = item }) {
                        Icon(Icons.Filled.Edit, contentDescription = "Edit ${item.foodName}")
                    }
                }

                if (item.confidence != ConfidenceLevel.HIGH) {
                    Spacer(Modifier.height(4.dp))
                    TagPill(
                        text = item.confidence.displayName,
                        containerColor = Color(0xFFFEF3C7),
                        contentColor = Color(0xFF92400E)
                    )
                }

                if (item.ingredients.isNotBlank()) {
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "Ingredients: ${item.ingredients}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Spacer(Modifier.height(10.dp))
                // Unit Selector Row
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    QuantityUnit.entries.forEach { unit ->
                        FilterChip(
                            selected = item.quantityUnit == unit,
                            onClick = {
                                val nextAmount = when (unit) {
                                    QuantityUnit.GRAMS -> item.effectiveGrams.roundToInt().toDouble()
                                    QuantityUnit.KG -> (item.effectiveGrams / 1000.0).coerceAtLeast(0.1)
                                    QuantityUnit.SERVING -> 1.0
                                    else -> (item.effectiveGrams / unit.approxGramsPerUnit).coerceAtLeast(0.5)
                                        .let { (it * 2).roundToInt() / 2.0 }
                                }
                                onUpdateItem(item.copy(quantityUnit = unit, quantityAmount = nextAmount))
                            },
                            label = { Text(unit.displayName.substringBefore(" "), style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }

                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val step = when (item.quantityUnit) {
                        QuantityUnit.GRAMS -> 25.0
                        QuantityUnit.KG -> 0.1
                        else -> 0.5
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        OutlinedButton(
                            onClick = {
                                onUpdateItem(item.copy(quantityAmount = (item.quantityAmount - step).coerceAtLeast(step)))
                            },
                            contentPadding = PaddingValues(horizontal = 12.dp),
                            modifier = Modifier.height(48.dp)
                        ) { Text("-") }
                        Text(
                            text = "${formatQty(item.quantityAmount)} ${item.quantityUnit.displayName.substringBefore(" ")}",
                            style = MaterialTheme.typography.labelLarge,
                            modifier = Modifier.padding(horizontal = 10.dp)
                        )
                        OutlinedButton(
                            onClick = {
                                onUpdateItem(item.copy(quantityAmount = item.quantityAmount + step))
                            },
                            contentPadding = PaddingValues(horizontal = 12.dp),
                            modifier = Modifier.height(48.dp)
                        ) { Text("+") }
                    }
                }

                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    MiniMacro("${item.calories.roundToInt()}", "kcal", MaterialTheme.colorScheme.primary)
                    MiniMacro("${item.proteinG.roundToInt()}g", "P", MacroProtein)
                    MiniMacro("${item.carbsG.roundToInt()}g", "C", MacroCarbs)
                    MiniMacro("${item.fatG.roundToInt()}g", "F", MacroFat)
                    MiniMacro("${item.fiberG.roundToInt()}g", "Fib", MacroFiber)
                }
            }
        }

        // Meal Category Picker + Confirm Actions
        item {
            SectionCard {
                Text("Add to Meal Category", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    mealOptions.forEach { cat ->
                        FilterChip(
                            selected = selectedMeal == cat,
                            onClick = { selectedMeal = cat },
                            label = { Text(cat.displayName) }
                        )
                    }
                }
                Spacer(Modifier.height(14.dp))
                Button(
                    onClick = { onSaveItems(state.result.items, selectedMeal) },
                    enabled = selectedItems.isNotEmpty(),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("save_scanned_food_button")
                ) {
                    Text("Add to ${selectedMeal.displayName} Diary")
                }
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedButton(
                        onClick = onScanAgain,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                    ) { Text("Scan Again") }
                    TextButton(
                        onClick = onCancel,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                    ) { Text("Cancel") }
                }
            }
        }
    }

    editingItem?.let { current ->
        var name by remember(current.localId) { mutableStateOf(current.foodName) }
        var calText by remember(current.localId) { mutableStateOf(current.baseCalories.roundToInt().toString()) }
        AlertDialog(
            onDismissRequest = { editingItem = null },
            title = { Text("Edit Detected Food") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text("Food name") },
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = calText,
                        onValueChange = { calText = it.filter { c -> c.isDigit() } },
                        label = { Text("Base calories (${current.baseGrams.roundToInt()}g)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    onUpdateItem(
                        current.copy(
                            foodName = name.ifBlank { current.foodName },
                            baseCalories = calText.toDoubleOrNull() ?: current.baseCalories
                        )
                    )
                    editingItem = null
                }) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { editingItem = null }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun MiniMacro(value: String, label: String, color: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, style = MaterialTheme.typography.titleSmall, color = color, fontWeight = FontWeight.Bold)
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

private fun formatQty(value: Double): String =
    if (value % 1.0 == 0.0) value.roundToInt().toString() else String.format("%.1f", value)
