package com.aistudio.outreachpro.ui.screens

import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddAPhoto
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Image
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.aistudio.outreachpro.utils.ImagePickerUtil
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Komponen reusable untuk memilih & menampilkan gambar.
 *
 * Secara otomatis menggunakan:
 *  - PickVisualMedia()              → ketika MAX_IMAGES <= 1 (single mode, AMAN dari crash)
 *  - PickMultipleVisualMedia(n)     → ketika MAX_IMAGES >= 2 (multi mode, n minimal 2)
 */
@Composable
fun ImagePickerSection(
    selectedImages: List<Uri>,
    onImagesChanged: (List<Uri>) -> Unit,
    modifier: Modifier = Modifier,
    label: String = "Lampiran Gambar (opsional)",
    maxImages: Int = ImagePickerUtil.MAX_IMAGES
) {
    val isSingle = maxImages <= 1
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    // ── Single picker (MAX_IMAGES = 1) ───────────────────────────────────────
    // Launcher ini SELALU di-compose (aturan Composable: tidak boleh kondisional)
    // tapi hanya dipakai saat isSingle = true
    val singleLauncher = ImagePickerUtil.rememberSingleImagePicker { uri ->
        if (uri != null) {
            scope.launch {
                // Copy ke internal storage agar URI tidak expired saat
                // dikirim otomatis via Fonnte di kemudian hari
                val persisted = withContext(Dispatchers.IO) {
                    ImagePickerUtil.copyToAppStorage(context, uri)
                }
                onImagesChanged(listOf(persisted ?: uri))
            }
        }
    }

    // ── Multi picker (MAX_IMAGES >= 2) ───────────────────────────────────────
    // Untuk menghindari IllegalArgumentException, kita selalu register dengan
    // limit = 2 sebagai fallback minimum.  Jika isSingle=true launcher ini
    // tidak pernah dipanggil sehingga tidak akan crash.
    val multiLauncher = ImagePickerUtil.rememberMultipleImagePicker(
        maxImages = maxImages.coerceAtLeast(2)
    ) { newUris ->
        if (newUris.isNotEmpty()) {
            scope.launch {
                val persisted = withContext(Dispatchers.IO) {
                    newUris.map { ImagePickerUtil.copyToAppStorage(context, it) ?: it }
                }
                val combined = (selectedImages + persisted).take(maxImages)
                onImagesChanged(combined)
            }
        }
    }

    // Fungsi buka picker — pilih launcher yang tepat
    fun openPicker() {
        val request = ImagePickerUtil.imageOnlyRequest()
        if (isSingle) {
            singleLauncher.launch(request)
        } else {
            multiLauncher.launch(request)
        }
    }

    Column(modifier = modifier.fillMaxWidth()) {

        // ── Label ─────────────────────────────────────────────────────────
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(bottom = 8.dp)
        )

        // ── Preview row + tombol tambah ───────────────────────────────────
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            items(selectedImages) { uri ->
                ImageThumbnail(
                    uri = uri,
                    onRemove = { onImagesChanged(selectedImages - uri) }
                )
            }

            // Tombol tambah: hanya muncul jika slot masih ada
            if (selectedImages.size < maxImages) {
                item {
                    AddImageButton(
                        isSingle = isSingle,
                        onClick = { openPicker() }
                    )
                }
            }
        }

        // ── Info jumlah (hanya multi mode) ───────────────────────────────
        if (!isSingle && selectedImages.isNotEmpty()) {
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "${selectedImages.size}/$maxImages gambar dipilih",
                style = MaterialTheme.typography.labelSmall,
                color = if (selectedImages.size >= maxImages)
                    MaterialTheme.colorScheme.primary
                else
                    MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

// ─── Thumbnail gambar ─────────────────────────────────────────────────────────

@Composable
private fun ImageThumbnail(uri: Uri, onRemove: () -> Unit) {
    Box(
        modifier = Modifier
            .size(80.dp)
            .clip(RoundedCornerShape(8.dp))
            .border(BorderStroke(1.dp, MaterialTheme.colorScheme.outline), RoundedCornerShape(8.dp))
    ) {
        AsyncImage(
            model = ImageRequest.Builder(LocalContext.current)
                .data(uri)
                .crossfade(true)
                .build(),
            contentDescription = "Gambar terpilih",
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
        IconButton(
            onClick = onRemove,
            modifier = Modifier
                .size(22.dp)
                .align(Alignment.TopEnd)
                .padding(2.dp)
                .background(Color.Black.copy(alpha = 0.55f), CircleShape)
        ) {
            Icon(
                Icons.Default.Close,
                contentDescription = "Hapus gambar",
                tint = Color.White,
                modifier = Modifier.size(14.dp)
            )
        }
    }
}

// ─── Tombol tambah gambar ─────────────────────────────────────────────────────

@Composable
private fun AddImageButton(isSingle: Boolean, onClick: () -> Unit) {
    OutlinedCard(
        onClick = onClick,
        modifier = Modifier.size(80.dp),
        shape = RoundedCornerShape(8.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.6f))
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                Icons.Default.AddAPhoto,
                contentDescription = "Pilih gambar",
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(24.dp)
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = if (isSingle) "Pilih" else "+",
                fontSize = 11.sp,
                color = MaterialTheme.colorScheme.primary,
                textAlign = TextAlign.Center
            )
        }
    }
}

// ─── Badge gambar (di QueueItemCard) ─────────────────────────────────────────

@Composable
fun ImageAttachmentBadge(
    imageCount: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (imageCount == 0) return
    AssistChip(
        onClick = onClick,
        label = { Text(if (imageCount == 1) "1 Gambar" else "$imageCount Gambar", fontSize = 12.sp) },
        leadingIcon = {
            Icon(Icons.Default.Image, contentDescription = null, modifier = Modifier.size(16.dp))
        },
        modifier = modifier
    )
}

