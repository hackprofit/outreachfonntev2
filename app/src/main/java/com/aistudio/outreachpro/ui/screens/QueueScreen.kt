package com.aistudio.outreachpro.ui.screens

import android.net.Uri
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aistudio.outreachpro.data.model.FonnteResult
import com.aistudio.outreachpro.data.model.QueueItem
import com.aistudio.outreachpro.ui.viewmodel.MainViewModel
import com.aistudio.outreachpro.utils.SocialShareUtil

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QueueScreen(vm: MainViewModel) {
    val context      = LocalContext.current
    val queueItems   by vm.queueItems.collectAsState()
    val sendMode     by vm.sendMode.collectAsState()
    val fonnteApiKey by vm.fonnteApiKey.collectAsState()
    val fonnteResult by vm.fonnteResult.collectAsState()

    // Apakah mode Fonnte aktif dan API key sudah diisi
    val isFonnteActive = sendMode == "fonnte" && !fonnteApiKey.isNullOrBlank()

    var showImageDialog  by remember { mutableStateOf(false) }
    var pendingQueueItem by remember { mutableStateOf<QueueItem?>(null) }
    var extraImages      by remember { mutableStateOf<List<Uri>>(emptyList()) }

    // Snackbar untuk hasil Fonnte
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(fonnteResult) {
        fonnteResult?.let { result ->
            val msg = when (result) {
                is FonnteResult.Success     -> "✅ Pesan berhasil terkirim via Fonnte!"
                is FonnteResult.Error       -> "❌ Gagal kirim: ${result.message}"
                is FonnteResult.NoApiKey    -> "⚠️ API Key Fonnte belum diisi di Pengaturan"
                is FonnteResult.InvalidPhone -> "⚠️ Nomor tidak valid, periksa kontak"
            }
            snackbarHostState.showSnackbar(msg, duration = SnackbarDuration.Short)
            vm.clearFonnteResult()
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = { Text("Antrian Pesan") },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor    = MaterialTheme.colorScheme.primary,
                    titleContentColor = MaterialTheme.colorScheme.onPrimary
                ),
                actions = {
                    // Badge mode pengiriman
                    Surface(
                        color = if (isFonnteActive) Color(0xFF25D366) else Color(0xFFFF9800),
                        shape = MaterialTheme.shapes.small,
                        modifier = Modifier.padding(end = 8.dp)
                    ) {
                        Text(
                            if (isFonnteActive) "⚡ Fonnte" else "👋 Manual",
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White
                        )
                    }
                    if (queueItems.any { it.status == "sent" }) {
                        TextButton(onClick = { vm.clearSentItems() }) {
                            Text("Bersihkan", color = MaterialTheme.colorScheme.onPrimary)
                        }
                    }
                }
            )
        }
    ) { padding ->
        if (queueItems.isEmpty()) {
            Box(
                modifier = Modifier.fillMaxSize().padding(padding),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(Icons.Default.Inbox, null, modifier = Modifier.size(64.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.height(16.dp))
                    Text("Antrian kosong", style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text("Buat campaign untuk menambah antrian",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize().padding(padding),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(queueItems, key = { it.id }) { item ->
                    QueueItemCard(
                        item          = item,
                        isFonnteActive = isFonnteActive,
                        onOpenApp = {
                            // Hanya BUKA WA/IG — TIDAK langsung tandai sent
                            val imageUris: List<Uri> =
                                if (item.imagePath.isNotBlank()) listOf(Uri.parse(item.imagePath))
                                else emptyList()
                            when (item.platform) {
                                "whatsapp" -> SocialShareUtil.sendWhatsApp(
                                    context, item.contactPhone, item.message, imageUris)
                                "instagram" -> SocialShareUtil.sendInstagram(
                                    context, item.contactIg, item.message, imageUris.firstOrNull())
                                else -> {
                                    if (item.contactPhone.isNotEmpty())
                                        SocialShareUtil.sendWhatsApp(context, item.contactPhone, item.message, imageUris)
                                    if (item.contactIg.isNotEmpty())
                                        SocialShareUtil.sendInstagram(context, item.contactIg, item.message, imageUris.firstOrNull())
                                }
                            }
                            // TIDAK markSent di sini — user harus konfirmasi manual
                        },
                        onSendFonnte = {
                            // Kirim otomatis via Fonnte API
                            vm.sendViaFonnte(item)
                        },
                        onSendWithImages = {
                            pendingQueueItem = item
                            extraImages = if (item.imagePath.isNotBlank())
                                listOf(Uri.parse(item.imagePath)) else emptyList()
                            showImageDialog = true
                        },
                        onMarkSent   = { vm.markSent(item.id) },
                        onMarkFailed = { vm.markFailed(item.id) },
                        onSkip       = { vm.markSkipped(item.id) },
                        onDelete     = { vm.deleteQueueItem(item.id) }
                    )
                }
            }
        }
    }

    // Dialog pilih gambar sebelum kirim manual
    if (showImageDialog && pendingQueueItem != null) {
        SendWithImagesDialog(
            queueItem     = pendingQueueItem!!,
            initialImages = extraImages,
            onDismiss     = { showImageDialog = false; pendingQueueItem = null; extraImages = emptyList() },
            onSend        = { item, uris ->
                when (item.platform) {
                    "whatsapp" -> SocialShareUtil.sendWhatsApp(context, item.contactPhone, item.message, uris)
                    "instagram" -> SocialShareUtil.sendInstagram(context, item.contactIg, item.message, uris.firstOrNull())
                    else -> {
                        if (item.contactPhone.isNotEmpty())
                            SocialShareUtil.sendWhatsApp(context, item.contactPhone, item.message, uris)
                        if (item.contactIg.isNotEmpty())
                            SocialShareUtil.sendInstagram(context, item.contactIg, item.message, uris.firstOrNull())
                    }
                }
                // Tidak auto-markSent — tunggu user konfirmasi
                showImageDialog = false; pendingQueueItem = null; extraImages = emptyList()
            }
        )
    }
}

// ─── QueueItemCard ─────────────────────────────────────────────────────────────

@Composable
fun QueueItemCard(
    item: QueueItem,
    isFonnteActive: Boolean,
    onOpenApp: () -> Unit,
    onSendFonnte: () -> Unit,
    onSendWithImages: () -> Unit,
    onMarkSent: () -> Unit,
    onMarkFailed: () -> Unit,
    onSkip: () -> Unit,
    onDelete: () -> Unit
) {
    ElevatedCard(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp)) {

            // ── Header ────────────────────────────────────────────────────
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    val platformIcon = when (item.platform) {
                        "whatsapp"  -> "📱"
                        "instagram" -> "📸"
                        else        -> "📱📸"
                    }
                    Text("$platformIcon ${item.contactName}",
                        fontWeight = FontWeight.Bold, fontSize = 15.sp)
                    if (item.contactPhone.isNotEmpty())
                        Text(item.contactPhone, style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                    if (item.contactIg.isNotEmpty())
                        Text("@${item.contactIg}", style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                QueueStatusChip(status = item.status)
            }

            Spacer(Modifier.height(8.dp))

            if (item.message.isNotEmpty()) {
                Text(item.message, style = MaterialTheme.typography.bodySmall,
                    maxLines = 3, color = MaterialTheme.colorScheme.onSurface)
            }

            if (item.imagePath.isNotBlank()) {
                Spacer(Modifier.height(6.dp))
                ImageAttachmentBadge(imageCount = 1, onClick = {})
            }

            // ── Tombol Aksi (hanya untuk pending) ────────────────────────
            if (item.status == "pending") {
                Spacer(Modifier.height(12.dp))

                if (isFonnteActive && item.platform == "whatsapp" && item.contactPhone.isNotEmpty()) {
                    // ── Mode Fonnte: satu tombol kirim otomatis ───────────
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = onSendFonnte,
                            modifier = Modifier.weight(1f),
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF25D366)),
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp)
                        ) {
                            Icon(Icons.Default.Send, null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Kirim Otomatis", fontSize = 12.sp)
                        }
                        MoreActionsMenu(
                            onMarkSent   = onMarkSent,
                            onMarkFailed = onMarkFailed,
                            onSkip       = onSkip,
                            onDelete     = onDelete
                        )
                    }
                } else {
                    // ── Mode Manual: pisah "Buka WA" dan "✓ Sudah Kirim" ─
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        // Tombol buka app (tidak auto-mark sent)
                        Button(
                            onClick = onOpenApp,
                            modifier = Modifier.weight(1.2f),
                            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 6.dp)
                        ) {
                            Icon(Icons.Default.OpenInNew, null, modifier = Modifier.size(14.dp))
                            Spacer(Modifier.width(3.dp))
                            Text("Buka WA/IG", fontSize = 11.sp)
                        }

                        // Tombol konfirmasi sudah kirim manual
                        OutlinedButton(
                            onClick = onMarkSent,
                            modifier = Modifier.weight(1f),
                            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 6.dp)
                        ) {
                            Icon(Icons.Default.Check, null, modifier = Modifier.size(14.dp),
                                tint = Color(0xFF4CAF50))
                            Spacer(Modifier.width(3.dp))
                            Text("Terkirim", fontSize = 11.sp, color = Color(0xFF4CAF50))
                        }

                        // Kirim + gambar
                        OutlinedButton(
                            onClick = onSendWithImages,
                            modifier = Modifier.weight(0.7f),
                            contentPadding = PaddingValues(horizontal = 4.dp, vertical = 6.dp)
                        ) {
                            Icon(Icons.Default.AddAPhoto, null, modifier = Modifier.size(14.dp))
                        }

                        MoreActionsMenu(
                            onMarkSent   = onMarkSent,
                            onMarkFailed = onMarkFailed,
                            onSkip       = onSkip,
                            onDelete     = onDelete
                        )
                    }

                    // Info disclaimer untuk mode manual
                    Text(
                        "💡 Klik \"Buka WA/IG\" lalu kirim, kemudian tap ✓ Terkirim",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }
            } else {
                Row(horizontalArrangement = Arrangement.End, modifier = Modifier.fillMaxWidth()) {
                    if (item.status == "failed") {
                        TextButton(onClick = onOpenApp) { Text("Coba Lagi") }
                    }
                    IconButton(onClick = onDelete) {
                        Icon(Icons.Filled.Delete, "Hapus", tint = MaterialTheme.colorScheme.error)
                    }
                }
            }
        }
    }
}

// ─── More Actions Dropdown ────────────────────────────────────────────────────

@Composable
private fun MoreActionsMenu(
    onMarkSent: () -> Unit,
    onMarkFailed: () -> Unit,
    onSkip: () -> Unit,
    onDelete: () -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        IconButton(onClick = { expanded = true }) {
            Icon(Icons.Default.MoreVert, "More")
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            DropdownMenuItem(
                text = { Text("Tandai Terkirim") },
                onClick = { onMarkSent(); expanded = false },
                leadingIcon = { Icon(Icons.Default.Check, null) }
            )
            DropdownMenuItem(
                text = { Text("Tandai Gagal") },
                onClick = { onMarkFailed(); expanded = false },
                leadingIcon = { Icon(Icons.Default.Error, null) }
            )
            DropdownMenuItem(
                text = { Text("Lewati") },
                onClick = { onSkip(); expanded = false },
                leadingIcon = { Icon(Icons.Default.SkipNext, null) }
            )
            DropdownMenuItem(
                text = { Text("Hapus", color = MaterialTheme.colorScheme.error) },
                onClick = { onDelete(); expanded = false },
                leadingIcon = { Icon(Icons.Default.Delete, null, tint = MaterialTheme.colorScheme.error) }
            )
        }
    }
}

// ─── Status chip ──────────────────────────────────────────────────────────────

@Composable
private fun QueueStatusChip(status: String) {
    val (color, label) = when (status) {
        "sent"    -> MaterialTheme.colorScheme.primary   to "✅ Terkirim"
        "failed"  -> MaterialTheme.colorScheme.error     to "❌ Gagal"
        "skipped" -> MaterialTheme.colorScheme.tertiary  to "⏭ Dilewati"
        else      -> MaterialTheme.colorScheme.secondary to "⏳ Pending"
    }
    AssistChip(
        onClick = {},
        label   = { Text(label, fontSize = 11.sp) },
        colors  = AssistChipDefaults.assistChipColors(
            containerColor = color.copy(alpha = 0.12f),
            labelColor     = color
        )
    )
}

// ─── Dialog kirim + pilih gambar ─────────────────────────────────────────────

@Composable
private fun SendWithImagesDialog(
    queueItem: QueueItem,
    initialImages: List<Uri>,
    onDismiss: () -> Unit,
    onSend: (QueueItem, List<Uri>) -> Unit
) {
    var images by remember { mutableStateOf(initialImages) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Kirim ke ${queueItem.contactName}") },
        text  = {
            Column {
                Text(queueItem.message, style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 3)
                Spacer(Modifier.height(8.dp))
                Card(colors = CardDefaults.cardColors(
                    containerColor = Color(0xFFFF9800).copy(alpha = 0.1f))) {
                    Text(
                        "⚠️ Setelah WhatsApp terbuka, pastikan pesan benar-benar terkirim sebelum kembali ke app ini.",
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(8.dp)
                    )
                }
                Spacer(Modifier.height(8.dp))
                ImagePickerSection(
                    selectedImages  = images,
                    onImagesChanged = { images = it },
                    label           = "Lampiran Gambar (maks 4)"
                )
            }
        },
        confirmButton = {
            Button(onClick = { onSend(queueItem, images) }) {
                Icon(Icons.Default.OpenInNew, null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text(if (images.isEmpty()) "Buka WA/IG" else "Buka (${images.size} gambar)")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Batal") } }
    )
}
