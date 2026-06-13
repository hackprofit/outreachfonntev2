package com.aistudio.outreachpro.utils

import com.aistudio.outreachpro.data.model.FonnteResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.FormBody
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.MultipartBody
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.util.concurrent.TimeUnit

object FonnteService {

    private val client = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .build()

    private const val API_URL = "https://api.fonnte.com/send"

    /**
     * Validasi format nomor WhatsApp Indonesia.
     * Menerima: 08xx, 628xx, +628xx
     * Menolak: huruf, terlalu pendek/panjang
     */
    fun validatePhone(phone: String): Boolean {
        val clean = phone.replace(Regex("[^0-9]"), "")
        if (clean.length < 9 || clean.length > 15) return false
        return clean.startsWith("62") || clean.startsWith("08") || clean.startsWith("8")
    }

    /**
     * Normalisasi nomor: apapun formatnya → 628xxxxxxxxx
     */
    fun normalizePhone(phone: String): String {
        var c = phone.replace(Regex("[^0-9]"), "")
        if (c.startsWith("0")) c = "62" + c.substring(1)
        if (c.startsWith("8")) c = "62$c"
        return c
    }

    /**
     * Kirim pesan via Fonnte API.
     * @param apiKey   Token Fonnte dari Settings
     * @param target   Nomor WA tujuan (format apapun, akan dinormalisasi)
     * @param message  Isi pesan
     * @param delay    Delay dalam detik (default 3 detik, hindari spam detection)
     * @param imageBytes  Byte array gambar (opsional, jika ada lampiran)
     * @param imageFileName  Nama file gambar, untuk menentukan mime type (opsional)
     */
    suspend fun sendMessage(
        apiKey: String,
        target: String,
        message: String,
        delay: Int = 3,
        imageBytes: ByteArray? = null,
        imageFileName: String? = null
    ): FonnteResult = withContext(Dispatchers.IO) {
        if (apiKey.isBlank()) return@withContext FonnteResult.NoApiKey
        if (!validatePhone(target)) return@withContext FonnteResult.InvalidPhone

        val normalizedTarget = normalizePhone(target)

        try {
            val request = if (imageBytes != null && imageBytes.isNotEmpty()) {
                // Tentukan mime type dari ekstensi file
                val extension = imageFileName
                    ?.substringAfterLast('.', "")
                    ?.lowercase()
                val mime = when (extension) {
                    "png" -> "image/png"
                    "webp" -> "image/webp"
                    "gif" -> "image/gif"
                    else -> "image/jpeg"
                }
                val safeName = imageFileName?.takeIf { it.isNotBlank() } ?: "image.jpg"

                val multipart = MultipartBody.Builder()
                    .setType(MultipartBody.FORM)
                    .addFormDataPart("target", normalizedTarget)
                    .addFormDataPart("message", message)
                    .addFormDataPart("countryCode", "62")
                    .addFormDataPart("delay", delay.toString())
                    .addFormDataPart(
                        "file",
                        safeName,
                        imageBytes.toRequestBody(mime.toMediaTypeOrNull())
                    )
                    .build()

                Request.Builder()
                    .url(API_URL)
                    .addHeader("Authorization", apiKey)
                    .post(multipart)
                    .build()
            } else {
                val body = FormBody.Builder()
                    .add("target", normalizedTarget)
                    .add("message", message)
                    .add("countryCode", "62")
                    .add("delay", delay.toString())
                    .build()

                Request.Builder()
                    .url(API_URL)
                    .addHeader("Authorization", apiKey)
                    .post(body)
                    .build()
            }

            val response = client.newCall(request).execute()
            val responseBody = response.body?.string() ?: ""

            return@withContext try {
                val json = JSONObject(responseBody)
                val status = json.optBoolean("status", false)
                if (status) {
                    FonnteResult.Success
                } else {
                    val reason = json.optString("reason", "Unknown error")
                    FonnteResult.Error(reason)
                }
            } catch (e: Exception) {
                if (response.isSuccessful) FonnteResult.Success
                else FonnteResult.Error("HTTP ${response.code}: $responseBody")
            }
        } catch (e: Exception) {
            FonnteResult.Error(e.message ?: "Network error")
        }
    }

    /**
     * Test koneksi Fonnte dengan validasi API key.
     */
    suspend fun validateApiKey(apiKey: String): FonnteResult = withContext(Dispatchers.IO) {
        if (apiKey.isBlank()) return@withContext FonnteResult.NoApiKey
        try {
            val request = Request.Builder()
                .url("https://api.fonnte.com/device")
                .addHeader("Authorization", apiKey)
                .get()
                .build()

            val response = client.newCall(request).execute()
            val responseBody = response.body?.string() ?: ""

            return@withContext try {
                val json = JSONObject(responseBody)
                val status = json.optBoolean("status", false)
                if (status) FonnteResult.Success
                else FonnteResult.Error(json.optString("reason", "API key tidak valid"))
            } catch (e: Exception) {
                if (response.isSuccessful) FonnteResult.Success
                else FonnteResult.Error("API key tidak valid (${response.code})")
            }
        } catch (e: Exception) {
            FonnteResult.Error("Gagal koneksi: ${e.message}")
        }
    }
}
