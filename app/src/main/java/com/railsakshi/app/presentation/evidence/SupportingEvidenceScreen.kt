package com.railsakshi.app.presentation.evidence

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import android.view.ViewGroup
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.FilterChip
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import coil.compose.AsyncImage
import com.railsakshi.app.R
import com.railsakshi.app.domain.model.EvidenceType
import com.railsakshi.app.domain.model.IncidentBundle
import com.railsakshi.app.presentation.common.BadgeTone
import com.railsakshi.app.presentation.common.InfoSectionCard
import com.railsakshi.app.presentation.common.PrimaryActionButton
import com.railsakshi.app.presentation.common.ProvenanceBadge
import com.railsakshi.app.presentation.common.RailSakshiTopBar
import com.railsakshi.app.presentation.common.SecondaryActionButton
import com.railsakshi.app.presentation.theme.RailSakshiTokens
import com.railsakshi.app.presentation.viewmodel.EvidenceUiFeedback
import java.io.File

@Composable
fun SupportingEvidenceScreen(
    incidentId: String,
    bundle: IncidentBundle?,
    feedback: EvidenceUiFeedback,
    isOnline: Boolean,
    onCreatePhotoFile: (EvidenceType) -> Result<File>,
    onPhotoCaptured: (File, EvidenceType) -> Unit,
    onGalleryImageSelected: (Uri, EvidenceType) -> Unit,
    onSaveCorrectedProductFields: (product: String, brand: String, size: String, mrp: String) -> Unit,
    onContinueToTranscription: () -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val spacing = RailSakshiTokens.spacing
    val sem = RailSakshiTokens.colors

    var selectedType by remember { mutableStateOf(EvidenceType.PRODUCT_IMAGE) }
    var showCameraPreview by remember { mutableStateOf(false) }
    var cameraError by remember { mutableStateOf<String?>(null) }
    var imageCapture by remember { mutableStateOf<ImageCapture?>(null) }

    var productName by remember(bundle?.incident?.productName) { mutableStateOf(bundle?.incident?.productName.orEmpty()) }
    var brand by remember(bundle?.incident?.brand) { mutableStateOf(bundle?.incident?.brand.orEmpty()) }
    var packageSize by remember(bundle?.incident?.packageSize) { mutableStateOf(bundle?.incident?.packageSize.orEmpty()) }
    var printedMrp by remember(bundle?.incident?.printedMrp) { mutableStateOf(bundle?.incident?.printedMrp?.toString().orEmpty()) }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            cameraError = null
            showCameraPreview = true
        } else {
            cameraError = "Camera permission denied. You may upload an existing photograph or skip."
        }
    }

    val galleryLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) {
            onGalleryImageSelected(uri, selectedType)
        }
    }

    val photoEvidences = bundle?.evidences?.filter {
        it.evidenceType == EvidenceType.PRODUCT_IMAGE || it.evidenceType == EvidenceType.RECEIPT_IMAGE
    }.orEmpty()

    Scaffold(
        topBar = {
            RailSakshiTopBar(
                title = stringResource(R.string.evidence_title),
                isOnline = isOnline,
                onBack = onBack
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(spacing.md),
            verticalArrangement = Arrangement.spacedBy(spacing.md)
        ) {
            if (feedback.isBusy) {
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
            }

            InfoSectionCard {
                Text(text = "Select Evidence Category", style = MaterialTheme.typography.titleMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = selectedType == EvidenceType.PRODUCT_IMAGE,
                        onClick = { selectedType = EvidenceType.PRODUCT_IMAGE },
                        label = { Text("Product / MRP Label") }
                    )
                    FilterChip(
                        selected = selectedType == EvidenceType.RECEIPT_IMAGE,
                        onClick = { selectedType = EvidenceType.RECEIPT_IMAGE },
                        label = { Text("Bill / Receipt") }
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    PrimaryActionButton(
                        text = stringResource(R.string.capture_product_photo),
                        onClick = {
                            val granted = ContextCompat.checkSelfPermission(
                                context,
                                Manifest.permission.CAMERA
                            ) == PackageManager.PERMISSION_GRANTED
                            if (granted) {
                                showCameraPreview = !showCameraPreview
                            } else {
                                cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                            }
                        },
                        modifier = Modifier.weight(1f)
                    )
                    SecondaryActionButton(
                        text = stringResource(R.string.upload_existing_photo),
                        onClick = { galleryLauncher.launch("image/*") },
                        modifier = Modifier.weight(1f)
                    )
                }

                if (cameraError != null) {
                    Text(text = cameraError!!, style = MaterialTheme.typography.bodySmall, color = sem.recording)
                }
                if (feedback.errorMessage != null) {
                    Text(text = feedback.errorMessage, style = MaterialTheme.typography.bodySmall, color = sem.recording)
                }
                if (feedback.statusMessage != null) {
                    Text(text = feedback.statusMessage, style = MaterialTheme.typography.bodySmall, color = sem.verified)
                }
            }

            if (showCameraPreview) {
                InfoSectionCard {
                    Text(text = "Camera Capture", style = MaterialTheme.typography.titleMedium)
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(260.dp)
                    ) {
                        val cameraProviderFuture = remember { ProcessCameraProvider.getInstance(context) }
                        DisposableEffect(Unit) {
                            onDispose {
                                runCatching { cameraProviderFuture.get().unbindAll() }
                            }
                        }
                        AndroidView(
                            modifier = Modifier.fillMaxSize(),
                            factory = { ctx ->
                                val previewView = PreviewView(ctx).apply {
                                    layoutParams = ViewGroup.LayoutParams(
                                        ViewGroup.LayoutParams.MATCH_PARENT,
                                        ViewGroup.LayoutParams.MATCH_PARENT
                                    )
                                }
                                cameraProviderFuture.addListener({
                                    runCatching {
                                        val provider = cameraProviderFuture.get()
                                        val preview = Preview.Builder().build().also {
                                            it.surfaceProvider = previewView.surfaceProvider
                                        }
                                        val capture = ImageCapture.Builder().build()
                                        imageCapture = capture
                                        provider.unbindAll()
                                        provider.bindToLifecycle(
                                            lifecycleOwner,
                                            CameraSelector.DEFAULT_BACK_CAMERA,
                                            preview,
                                            capture
                                        )
                                    }.onFailure {
                                        cameraError = "Camera initialization unavailable on this device."
                                    }
                                }, ContextCompat.getMainExecutor(ctx))
                                previewView
                            }
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        SecondaryActionButton(
                            text = stringResource(R.string.action_cancel),
                            onClick = { showCameraPreview = false },
                            modifier = Modifier.weight(1f)
                        )
                        PrimaryActionButton(
                            text = "Take Photo & Run OCR",
                            onClick = {
                                val cap = imageCapture ?: return@PrimaryActionButton
                                val fileResult = onCreatePhotoFile(selectedType)
                                fileResult.onSuccess { file ->
                                    val output = ImageCapture.OutputFileOptions.Builder(file).build()
                                    cap.takePicture(
                                        output,
                                        ContextCompat.getMainExecutor(context),
                                        object : ImageCapture.OnImageSavedCallback {
                                            override fun onImageSaved(outputFileResults: ImageCapture.OutputFileResults) {
                                                showCameraPreview = false
                                                onPhotoCaptured(file, selectedType)
                                            }

                                            override fun onError(exception: ImageCaptureException) {
                                                cameraError = "Capture failed: ${exception.message}"
                                            }
                                        }
                                    )
                                }.onFailure {
                                    cameraError = it.message
                                }
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            // Attached evidence previews + raw OCR
            if (photoEvidences.isNotEmpty()) {
                InfoSectionCard {
                    Text(text = "Attached Photos (${photoEvidences.size})", style = MaterialTheme.typography.titleMedium)
                    photoEvidences.forEach { ev ->
                        Text(
                            text = ev.evidenceType.name,
                            style = MaterialTheme.typography.labelMedium
                        )
                        AsyncImage(
                            model = File(ev.localFilePath),
                            contentDescription = ev.evidenceType.name,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(160.dp)
                        )
                        if (!ev.ocrRawText.isNullOrBlank()) {
                            Text(
                                text = "OCR Text: ${ev.ocrRawText.replace('\n', ' ').take(220)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = sem.inkMuted
                            )
                        }
                    }
                }
            }

            // Mandatory Passenger Review of OCR fields
            InfoSectionCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(text = "Verify Product & MRP", style = MaterialTheme.typography.titleMedium)
                    ProvenanceBadge("OCR EXTRACTED - REVIEW", BadgeTone.WARNING)
                }
                Text(
                    text = stringResource(R.string.ocr_review_notice),
                    style = MaterialTheme.typography.bodySmall,
                    color = sem.inkMuted
                )

                OutlinedTextField(
                    value = productName,
                    onValueChange = { productName = it },
                    label = { Text("Product Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = brand,
                        onValueChange = { brand = it },
                        label = { Text("Brand") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = packageSize,
                        onValueChange = { packageSize = it },
                        label = { Text("Package Size") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                OutlinedTextField(
                    value = printedMrp,
                    onValueChange = { printedMrp = it },
                    label = { Text("Printed MRP (₹)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            PrimaryActionButton(
                text = "Save and Review Transcripts",
                onClick = {
                    onSaveCorrectedProductFields(productName, brand, packageSize, printedMrp)
                    onContinueToTranscription()
                }
            )
            SecondaryActionButton(
                text = stringResource(R.string.action_skip),
                onClick = onContinueToTranscription
            )
        }
    }
}
