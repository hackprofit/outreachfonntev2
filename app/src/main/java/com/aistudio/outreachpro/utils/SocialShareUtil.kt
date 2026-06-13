package com.aistudio.outreachpro.utils

import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.util.Log
import androidx.core.content.FileProvider
import java.io.File

object SocialShareUtil {

    private const val TAG = "SocialShareUtil"

    /**
     * Batas maksimal gambar saat kirim ke WhatsApp.
     * Harus SAMA dengan ImagePickerUtil.MAX_IMAGES.
     * 1 = single attachment (ACTION_SEND), >= 2 = multi (ACTION_SEND_MULTIPLE).
     */
    private const val MAX_IMAGE_ATTACHMENTS = 1

    /**
     * Kirim pesan WhatsApp dengan opsional 1 gambar attachment.
     *
     * Ketika MAX_IMAGE_ATTACHMENTS = 1:
     *   - Selalu pakai ACTION_SEND (bukan SEND_MULTIPLE)
     *   - Hanya gambar pertama dari list yang dikirim
     *
     * @param context       Context aplikasi
     * @param phoneNumber   Nomor tujuan (format bebas, akan di-normalize)
     * @param message       Teks pesan
     * @param imageUris     List URI gambar; hanya index [0] yang dipakai saat limit = 1
     */
    fun sendWhatsApp(
        context: Context,
        phoneNumber: String,
        message: String,
        imageUris: List<Uri> = emptyList()
    ) {
        val cleanPhone = cleanPhone(phoneNumber)
        val limitedUris = imageUris.take(MAX_IMAGE_ATTACHMENTS)

        val intent: Intent = when {
            // ── Tidak ada gambar → text only ─────────────────────────────
            limitedUris.isEmpty() -> {
                Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_TEXT, message)
                    putExtra("jid", "$cleanPhone@s.whatsapp.net")
                    setPackage("com.whatsapp")
                }
            }

            // ── 1 gambar (atau MAX_IMAGE_ATTACHMENTS = 1) → ACTION_SEND ──
            limitedUris.size == 1 || MAX_IMAGE_ATTACHMENTS == 1 -> {
                val shareUri = toShareableUri(context, limitedUris[0])
                Intent(Intent.ACTION_SEND).apply {
                    type = "image/jpeg"
                    putExtra(Intent.EXTRA_TEXT, message)
                    putExtra(Intent.EXTRA_STREAM, shareUri)
                    putExtra("jid", "$cleanPhone@s.whatsapp.net")
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    clipData = ClipData.newRawUri("", shareUri)
                    setPackage("com.whatsapp")
                }
            }

            // ── Multi gambar → ACTION_SEND_MULTIPLE ───────────────────────
            else -> {
                val shareUris = ArrayList<Uri>(limitedUris.map { toShareableUri(context, it) })
                Intent(Intent.ACTION_SEND_MULTIPLE).apply {
                    type = "image/*"
                    putExtra(Intent.EXTRA_TEXT, message)
                    putParcelableArrayListExtra(Intent.EXTRA_STREAM, shareUris)
                    putExtra("jid", "$cleanPhone@s.whatsapp.net")
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    val clip = ClipData.newRawUri("", shareUris[0])
                    for (i in 1 until shareUris.size) clip.addItem(ClipData.Item(shareUris[i]))
                    clipData = clip
                    setPackage("com.whatsapp")
                }
            }
        }

        try {
            context.startActivity(intent)
        } catch (e: Exception) {
            Log.e(TAG, "Gagal membuka WhatsApp: ${e.message}")
            // Fallback tanpa package lock
            try {
                context.startActivity(Intent.createChooser(Intent(intent).apply { setPackage(null) }, "Kirim via WhatsApp"))
            } catch (ex: Exception) {
                Log.e(TAG, "Fallback gagal: ${ex.message}")
            }
        }
    }

    /**
     * Buka chat WhatsApp ke nomor tertentu.
     */
    fun openWhatsAppChat(context: Context, phoneNumber: String) {
        val cleanPhone = cleanPhone(phoneNumber)
        val intent = Intent(Intent.ACTION_VIEW).apply {
            data = Uri.parse("https://wa.me/$cleanPhone")
            setPackage("com.whatsapp")
        }
        try {
            context.startActivity(intent)
        } catch (_: Exception) {
            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://wa.me/$cleanPhone")))
        }
    }

    /**
     * Kirim pesan Instagram (semi-manual: copy teks, buka DM/profil).
     */
    fun sendInstagram(
        context: Context,
        username: String,
        message: String,
        imageUri: Uri? = null
    ) {
        copyToClipboard(context, message)
        val clean = username.trimStart('@').trim()
        if (!tryOpenInstagramDm(context, clean)) {
            openInstagramProfile(context, clean)
        }
    }

    fun tryOpenInstagramDm(context: Context, username: String): Boolean {
        return try {
            context.startActivity(Intent(Intent.ACTION_VIEW).apply {
                data = Uri.parse("instagram://user?username=$username")
                setPackage("com.instagram.android")
            })
            true
        } catch (_: Exception) { false }
    }

    fun openInstagramProfile(context: Context, username: String) {
        val clean = username.removePrefix("@")
        try {
            context.startActivity(Intent(Intent.ACTION_VIEW).apply {
                data = Uri.parse("https://instagram.com/$clean")
                setPackage("com.instagram.android")
            })
        } catch (_: Exception) {
            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://instagram.com/$clean")))
        }
    }

    fun copyToClipboard(context: Context, text: String) {
        val cb = context.getSystemService(Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
        cb.setPrimaryClip(ClipData.newPlainText("outreach_message", text))
    }

    /**
     * Konversi file:// URI ke FileProvider URI.
     * content:// URI dikembalikan apa adanya.
     */
    private fun toShareableUri(context: Context, uri: Uri): Uri {
        return when (uri.scheme) {
            "file" -> {
                val file = File(uri.path ?: return uri)
                FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
            }
            else -> uri
        }
    }

    /**
     * Helper untuk path string (backward compat).
     */
    fun getShareableUri(context: Context, imagePath: String): Uri? {
        return try {
            val file = File(imagePath)
            if (!file.exists()) return null
            FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        } catch (_: Exception) { null }
    }

    private fun cleanPhone(phone: String): String {
        var c = phone.replace(Regex("[^0-9]"), "")
        if (c.startsWith("0")) c = "62" + c.substring(1)
        if (!c.startsWith("62") && c.length > 8) c = "62$c"
        return c
    }
}
