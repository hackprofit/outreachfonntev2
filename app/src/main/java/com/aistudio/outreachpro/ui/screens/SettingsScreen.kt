package com.aistudio.outreachpro.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.aistudio.outreachpro.data.model.FonnteResult
import com.aistudio.outreachpro.ui.viewmodel.MainViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(vm: MainViewModel) {
    val fonnteApiKey  by vm.fonnteApiKey.collectAsState()
    val sendMode      by vm.sendMode.collectAsState()
    val sendDelay     by vm.sendDelay.collectAsState()
    val validateResult by vm.validateResult.collectAsState()

    var apiKeyInput    by remember(fonnteApiKey) { mutableStateOf(fonnteApiKey ?: "") }
    var showApiKey     by remember { mutableStateOf(false) }
    var delayInput     by remember(sendDelay) { mutableStateOf(sendDelay ?: "3") }
    val currentMode    = sendMode ?: "manual"

    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(validateResult) {
        validateResult?.let { result ->
            val msg = when (result) {
                is FonnteResult.Success  -> "✅ API Key valid! Device Fonnte terhubung."
                is FonnteResult.Error    -> "❌ ${result.message}"
                is FonnteResult.NoApiKey -> "⚠️ Masukkan API Key terlebih dahulu"
                else                     -> ""
            }
            if (msg.isNotBlank()) snackbarHostState.showSnackbar(msg)
            vm.clearValidateResult()
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = { Text("Pengaturan") },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor    = MaterialTheme.colorScheme.primary,
                    titleContentColor = Color.White
                )
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier.padding(padding).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // ── App Info ─────────────────────────────────────────────────
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
                ) {
                    Row(modifier = Modifier.padding(20.dp), verticalAlignment = Alignment.CenterVertically) {
                        Surface(shape = MaterialTheme.shapes.medium, color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(56.dp)) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.Filled.Campaign, null, tint = Color.White, modifier = Modifier.size(32.dp))
                            }
                        }
                        Spacer(Modifier.width(16.dp))
                        Column {
                            Text("AI Outreach Pro", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text("Versi 2.0.0", style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text("com.aistudio.outreachpro", style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }

            // ── Mode Pengiriman ──────────────────────────────────────────
            item {
                Text("Mode Pengiriman", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(8.dp))
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        // Mode Manual
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("👋 Manual", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                                Text("Buka WA/IG, kirim manual, lalu konfirmasi terkirim",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            RadioButton(
                                selected = currentMode == "manual",
                                onClick  = { vm.saveSendMode("manual") }
                            )
                        }
                        HorizontalDivider()
                        // Mode Fonnte
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("⚡ Fonnte (Otomatis)", style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold, color = Color(0xFF25D366))
                                Text("Pesan terkirim otomatis via API Fonnte. Butuh API Key.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            RadioButton(
                                selected = currentMode == "fonnte",
                                onClick  = { vm.saveSendMode("fonnte") }
                            )
                        }
                    }
                }
            }

            // ── Fonnte API Key ───────────────────────────────────────────
            item {
                Text("Konfigurasi Fonnte", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(8.dp))
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {

                        // Input API Key
                        OutlinedTextField(
                            value = apiKeyInput,
                            onValueChange = { apiKeyInput = it },
                            label = { Text("Fonnte API Key (Token)") },
                            placeholder = { Text("Paste token dari fonnte.com") },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true,
                            visualTransformation = if (showApiKey) VisualTransformation.None
                                                   else PasswordVisualTransformation(),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                            trailingIcon = {
                                IconButton(onClick = { showApiKey = !showApiKey }) {
                                    Icon(
                                        if (showApiKey) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                        if (showApiKey) "Sembunyikan" else "Tampilkan"
                                    )
                                }
                            }
                        )

                        // Delay pengiriman
                        OutlinedTextField(
                            value = delayInput,
                            onValueChange = { v -> if (v.all { it.isDigit() } && v.length <= 2) delayInput = v },
                            label = { Text("Delay antar pesan (detik)") },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            supportingText = { Text("Rekomendasi: 3-10 detik. Terlalu cepat berisiko ban WA.") }
                        )

                        // Tombol simpan + test
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = {
                                    vm.saveFonnteApiKey(apiKeyInput)
                                    vm.saveSendDelay(delayInput.ifBlank { "3" })
                                },
                                modifier = Modifier.weight(1f),
                                enabled  = apiKeyInput.isNotBlank()
                            ) {
                                Icon(Icons.Default.Save, null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Simpan")
                            }
                            OutlinedButton(
                                onClick  = { vm.validateFonnteKey(apiKeyInput) },
                                modifier = Modifier.weight(1f),
                                enabled  = apiKeyInput.isNotBlank()
                            ) {
                                Icon(Icons.Default.Wifi, null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Test Koneksi")
                            }
                        }

                        // Status API Key tersimpan
                        if (!fonnteApiKey.isNullOrBlank()) {
                            Surface(
                                color = Color(0xFF25D366).copy(alpha = 0.1f),
                                shape = MaterialTheme.shapes.small
                            ) {
                                Row(
                                    modifier = Modifier.padding(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Default.CheckCircle, null,
                                        tint = Color(0xFF25D366), modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("API Key tersimpan", style = MaterialTheme.typography.bodySmall,
                                        color = Color(0xFF25D366))
                                }
                            }
                        }

                        HorizontalDivider()

                        // Cara dapat API Key
                        Text("Cara mendapatkan API Key:", style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold)
                        Text(
                            "1. Daftar di fonnte.com\n" +
                            "2. Tambah device → scan QR dengan WA kamu\n" +
                            "3. Buka menu Token → copy token\n" +
                            "4. Paste di kolom API Key di atas",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // ── Disclaimer Penting ───────────────────────────────────────
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFFFF9800).copy(alpha = 0.1f))
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Warning, null, tint = Color(0xFFFF9800),
                                modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Disclaimer Penting", style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold, color = Color(0xFFFF9800))
                        }
                        Text(
                            "• Fonnte adalah API non-resmi (unofficial). Ada risiko nomor WA diblokir oleh Meta jika dianggap spam.\n" +
                            "• Gunakan nomor WA khusus untuk automation, bukan nomor pribadi utama.\n" +
                            "• Hindari kirim pesan massal ke orang yang tidak kenal atau tidak memberi izin.\n" +
                            "• Developer tidak bertanggung jawab atas pemblokiran nomor WA.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // ── Panduan ──────────────────────────────────────────────────
            item {
                Text("Panduan Penggunaan", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(8.dp))
                GuideSection()
            }

            // ── Format CSV ───────────────────────────────────────────────
            item {
                Text("Format CSV Import", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(8.dp))
                CsvFormatCard()
            }
        }
    }
}

@Composable
private fun GuideSection() {
    val steps = listOf(
        Triple(Icons.Filled.Description, "1. Buat Template", "Buat template pesan di menu Template. Gunakan {nama} untuk menyisipkan nama kontak."),
        Triple(Icons.Filled.People, "2. Import Kontak", "Import CSV atau tambah manual. Nomor WA otomatis divalidasi dan dinormalisasi."),
        Triple(Icons.Filled.Campaign, "3. Buat Campaign", "Pilih template, platform, dan gambar opsional."),
        Triple(Icons.Filled.Settings, "4. Pilih Mode Kirim", "Manual: buka WA lalu konfirmasi. Fonnte: kirim otomatis langsung dari app."),
        Triple(Icons.Filled.Send, "5. Kirim dari Queue", "Tambah kontak ke queue, lalu kirim satu per satu atau gunakan Fonnte untuk otomatis.")
    )
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            steps.forEach { (icon, title, desc) ->
                Row(verticalAlignment = Alignment.Top) {
                    Icon(icon, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text(title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                        Text(desc, style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                if (steps.last().second != title) HorizontalDivider()
            }
        }
    }
}

@Composable
private fun CsvFormatCard() {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Format header:", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
            Text("nama,phone,instagram,kategori,catatan",
                style = MaterialTheme.typography.bodySmall, fontFamily = FontFamily.Monospace)
            HorizontalDivider()
            Text("Contoh:", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
            Text(
                "Budi Santoso,628123456789,budisantoso,VIP,Pelanggan lama\n" +
                "\"Toko Maju, Sejahtera\",08987654321,tokumaju,,",
                style = MaterialTheme.typography.bodySmall, fontFamily = FontFamily.Monospace
            )
            HorizontalDivider()
            Text(
                "• Nomor WA dinormalisasi otomatis (08xx → 628xx)\n" +
                "• Nama dengan koma wajib dibungkus tanda kutip\n" +
                "• Kolom kategori & catatan opsional",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSecondaryContainer
            )
        }
    }
}
