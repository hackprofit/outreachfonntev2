package com.aistudio.outreachpro.utils

import android.content.Context
import android.net.Uri
import androidx.activity.compose.ManagedActivityResultLauncher
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import java.io.File

object ImagePickerUtil {

    /**
     * Batas maksimal gambar yang bisa dipilih.
     * Ubah nilai ini untuk mengatur limit (1 = single, 2–4 = multi).
     *
     * PENTING: Jangan gunakan PickMultipleVisualMedia jika limit < 2
     * karena Android akan throw IllegalArgumentException → force close!
     */
    const val MAX_IMAGES = 1

    /**
     * Launcher SINGLE gambar — dipakai otomatis ketika MAX_IMAGES = 1.
     * Menggunakan PickVisualMedia() (bukan Multiple) sehingga AMAN.
     */
    @Composable
    fun rememberSingleImagePicker(
        onImageSelected: (Uri?) -> Unit
    ): ManagedActivityResultLauncher<PickVisualMediaRequest, Uri?> {
        return rememberLauncherForActivityResult(
            contract = ActivityResultContracts.PickVisualMedia()
        ) { uri ->
            onImageSelected(uri)
        }
    }

    /**
     * Launcher MULTIPLE gambar — hanya boleh dipanggil ketika limit >= 2.
     * PickMultipleVisualMedia(n) di mana n < 2 akan crash.
     */
    @Composable
    fun rememberMultipleImagePicker(
        maxImages: Int,
        onImagesSelected: (List<Uri>) -> Unit
    ): ManagedActivityResultLauncher<PickVisualMediaRequest, List<Uri>> {
        // Pastikan minimal 2 agar tidak crash
        val safeLimit = maxOf(2, minOf(maxImages, MAX_IMAGES.coerceAtLeast(2)))
        return rememberLauncherForActivityResult(
            contract = ActivityResultContracts.PickMultipleVisualMedia(safeLimit)
        ) { uris ->
            onImagesSelected(uris)
        }
    }

    /**
     * Request untuk gambar saja (ImageOnly).
     */
    fun imageOnlyRequest(): PickVisualMediaRequest =
        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)

    /**
     * Apakah mode single (MAX_IMAGES <= 1)?
     */
    val isSingleMode: Boolean get() = MAX_IMAGES <= 1

    /**
     * Cek apakah URI masih valid / bisa diakses.
     */
    fun isUriValid(context: Context, uri: Uri): Boolean {
        return try {
            context.contentResolver.openInputStream(uri)?.close()
            true
        } catch (_: Exception) {
            false
        }
    }

    /**
     * Copy gambar dari URI Photo Picker (sementara, izin baca bisa expired)
     * ke internal storage app (permanen, selalu bisa dibaca kapan saja).
     *
     * Disimpan di filesDir/campaign_images/, return content:// URI via
     * FileProvider yang tetap bisa dibaca via ContentResolver kapanpun
     * (termasuk saat kirim otomatis via Fonnte beberapa hari kemudian).
     *
     * @return Uri file lokal, atau null jika copy gagal.
     */
    fun copyToAppStorage(context: Context, sourceUri: Uri): Uri? {
        return try {
            val dir = File(context.filesDir, "campaign_images").apply { mkdirs() }

            // Tentukan ekstensi dari mime type sumber
            val mime = context.contentResolver.getType(sourceUri)
            val ext = when {
                mime?.contains("png") == true -> "png"
                mime?.contains("webp") == true -> "webp"
                mime?.contains("gif") == true -> "gif"
                else -> "jpg"
            }

            val fileName = "img_${System.currentTimeMillis()}_${(1000..9999).random()}.$ext"
            val outFile = File(dir, fileName)

            context.contentResolver.openInputStream(sourceUri)?.use { input ->
                outFile.outputStream().use { output ->
                    input.copyTo(output)
                }
            } ?: return null

            androidx.core.content.FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                outFile
            )
        } catch (_: Exception) {
            null
        }
    }
}
