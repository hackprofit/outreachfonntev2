package com.aistudio.outreachpro.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.aistudio.outreachpro.data.model.Contact
import com.aistudio.outreachpro.ui.viewmodel.MainViewModel
import com.aistudio.outreachpro.utils.FonnteService
import com.opencsv.CSVReaderBuilder

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ImportScreen(vm: MainViewModel) {
    val context     = LocalContext.current
    val contacts    by vm.contacts.collectAsState()
    var searchQuery by remember { mutableStateOf("") }
    var showAddForm by remember { mutableStateOf(false) }
    var editContact by remember { mutableStateOf<Contact?>(null) }
    var importResult by remember { mutableStateOf<String?>(null) }
    var showDeleteAll by remember { mutableStateOf(false) }

    val csvLauncher = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        uri?.let {
            try {
                val stream = context.contentResolver.openInputStream(it)
                    ?: throw Exception("Tidak bisa buka file")

                // ── OpenCSV parser: handle koma di dalam quotes ──────────
                val reader = CSVReaderBuilder(stream.bufferedReader()).build()
                val allRows = reader.readAll()
                reader.close()

                if (allRows.isEmpty()) {
                    importResult = "⚠️ File CSV kosong."
                    return@let
                }

                // Deteksi header
                val firstRow = allRows.first().map { c -> c.trim().lowercase() }
                val hasHeader = firstRow.any { h ->
                    h.contains("nama") || h.contains("name") || h.contains("phone") || h.contains("no")
                }
                val dataRows = if (hasHeader) allRows.drop(1) else allRows

                val imported   = mutableListOf<Contact>()
                val skipped    = mutableListOf<String>()

                for (cols in dataRows) {
                    val name  = cols.getOrElse(0) { "" }.trim()
                    val phone = cols.getOrElse(1) { "" }.trim()
                    val ig    = cols.getOrElse(2) { "" }.trim().trimStart('@')

                    if (name.isBlank()) continue

                    // Validasi nomor WA jika ada
                    if (phone.isNotBlank() && !FonnteService.validatePhone(phone)) {
                        skipped.add("$name ($phone — format nomor tidak valid)")
                        continue
                    }

                    imported.add(
                        Contact(
                            name              = name,
                            phone             = if (phone.isNotBlank()) FonnteService.normalizePhone(phone) else "",
                            instagramUsername = ig,
                            category          = cols.getOrElse(3) { "" }.trim(),
                            notes             = cols.getOrElse(4) { "" }.trim()
                        )
                    )
                }

                if (imported.isNotEmpty()) vm.importContacts(imported)

                importResult = buildString {
                    if (imported.isNotEmpty()) append("✅ ${imported.size} kontak berhasil diimport!")
                    if (skipped.isNotEmpty()) {
                        if (imported.isNotEmpty()) append("\n")
                        append("⚠️ ${skipped.size} kontak dilewati (nomor tidak valid):\n")
                        append(skipped.take(3).joinToString("\n") { "• $it" })
                        if (skipped.size > 3) append("\n...dan ${skipped.size - 3} lainnya")
                    }
                    if (imported.isEmpty() && skipped.isEmpty()) {
                        append("⚠️ Tidak ada data yang bisa diimport. Cek format CSV.")
                    }
                }

            } catch (e: Exception) {
                importResult = "❌ Gagal import: ${e.message}"
            }
        }
    }

    vm.setSearchQuery(searchQuery)

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Kontak & Import") },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    titleContentColor = Color.White
                ),
                actions = {
                    IconButton(onClick = { editContact = null; showAddForm = true }) {
                        Icon(Icons.Filled.PersonAdd, "Tambah", tint = Color.White)
                    }
                }
            )
        }
    ) { padding ->
        Column(modifier = Modifier.padding(padding)) {

            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                placeholder = { Text("Cari kontak...") },
                leadingIcon  = { Icon(Icons.Filled.Search, null) },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { searchQuery = "" }) { Icon(Icons.Filled.Clear, null) }
                    }
                },
                singleLine = true
            )

            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = { csvLauncher.launch("text/*") },
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Filled.Upload, null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Import CSV")
                }
                if (contacts.isNotEmpty()) {
                    OutlinedButton(
                        onClick = { showDeleteAll = true },
                        colors  = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error)
                    ) {
                        Icon(Icons.Filled.DeleteSweep, null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Hapus Semua")
                    }
                }
            }

            importResult?.let { msg ->
                Card(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = if (msg.startsWith("✅"))
                            Color(0xFF25D366).copy(alpha = 0.1f)
                        else MaterialTheme.colorScheme.errorContainer
                    )
                ) {
                    Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(msg, modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodySmall)
                        IconButton(onClick = { importResult = null }) { Icon(Icons.Filled.Close, null) }
                    }
                }
            }

            if (contacts.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.padding(16.dp)
                    ) {
                        Icon(Icons.Filled.People, null, modifier = Modifier.size(64.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("Belum ada kontak", style = MaterialTheme.typography.titleMedium)
                        Text("Import CSV atau tambah manual",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Card(
                            colors  = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text("Format CSV:", style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold)
                                Text("nama,phone,instagram,kategori,catatan",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontFamily = FontFamily.Monospace)
                                Text("Budi,628123456789,budisantoso,VIP,Pelanggan lama",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontFamily = FontFamily.Monospace)
                                HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                                Text("• Nomor otomatis dinormalisasi (08xx → 628xx)\n• Nomor format salah akan dilewati saat import",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer)
                            }
                        }
                    }
                }
            } else {
                Text(
                    "${contacts.size} kontak",
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
                    style = MaterialTheme.typography.bodySmall,
                    color  = MaterialTheme.colorScheme.onSurfaceVariant
                )
                LazyColumn(
                    modifier = Modifier.padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(contacts, key = { it.id }) { c ->
                        ContactCard(
                            contact  = c,
                            onEdit   = { editContact = it; showAddForm = true },
                            onDelete = { vm.deleteContact(it) }
                        )
                    }
                    item { Spacer(Modifier.height(80.dp)) }
                }
            }
        }
    }

    if (showAddForm) {
        ContactFormDialog(
            initial  = editContact,
            onDismiss = { showAddForm = false },
            onSave   = { c -> vm.saveContact(c); showAddForm = false }
        )
    }

    if (showDeleteAll) {
        AlertDialog(
            onDismissRequest = { showDeleteAll = false },
            title   = { Text("Hapus Semua Kontak?") },
            text    = { Text("Semua ${contacts.size} kontak akan dihapus permanen.") },
            confirmButton = {
                TextButton(onClick = { vm.deleteAllContacts(); showDeleteAll = false }) {
                    Text("Hapus Semua", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = { TextButton(onClick = { showDeleteAll = false }) { Text("Batal") } }
        )
    }
}

@Composable
private fun ContactCard(contact: Contact, onEdit: (Contact) -> Unit, onDelete: (Contact) -> Unit) {
    var showDelete by remember { mutableStateOf(false) }

    Card(modifier = Modifier.fillMaxWidth()) {
        Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Surface(
                modifier  = Modifier.size(40.dp),
                shape     = MaterialTheme.shapes.extraLarge,
                color     = MaterialTheme.colorScheme.primaryContainer
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        contact.name.firstOrNull()?.uppercase() ?: "?",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(contact.name, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                if (contact.phone.isNotEmpty()) Text("📱 ${contact.phone}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                if (contact.instagramUsername.isNotEmpty()) Text("📸 @${contact.instagramUsername}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                if (contact.category.isNotEmpty()) AssistChip(
                    onClick = {}, modifier = Modifier.height(24.dp),
                    label   = { Text(contact.category, style = MaterialTheme.typography.bodySmall) }
                )
            }
            IconButton(onClick = { onEdit(contact) }) {
                Icon(Icons.Filled.Edit, "Edit", modifier = Modifier.size(20.dp))
            }
            IconButton(onClick = { showDelete = true }) {
                Icon(Icons.Filled.Delete, "Hapus", modifier = Modifier.size(20.dp),
                    tint = MaterialTheme.colorScheme.error)
            }
        }
    }

    if (showDelete) {
        AlertDialog(
            onDismissRequest = { showDelete = false },
            title   = { Text("Hapus Kontak?") },
            text    = { Text("Kontak \"${contact.name}\" akan dihapus.") },
            confirmButton = {
                TextButton(onClick = { onDelete(contact); showDelete = false }) {
                    Text("Hapus", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = { TextButton(onClick = { showDelete = false }) { Text("Batal") } }
        )
    }
}

@Composable
private fun ContactFormDialog(initial: Contact?, onDismiss: () -> Unit, onSave: (Contact) -> Unit) {
    var name     by remember { mutableStateOf(initial?.name ?: "") }
    var phone    by remember { mutableStateOf(initial?.phone ?: "") }
    var instagram by remember { mutableStateOf(initial?.instagramUsername ?: "") }
    var category by remember { mutableStateOf(initial?.category ?: "") }
    var notes    by remember { mutableStateOf(initial?.notes ?: "") }

    // Validasi nomor real-time
    val phoneError = phone.isNotBlank() && !FonnteService.validatePhone(phone)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "Tambah Kontak" else "Edit Kontak") },
        text  = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name, onValueChange = { name = it },
                    label = { Text("Nama *") },
                    modifier = Modifier.fillMaxWidth(), singleLine = true
                )
                OutlinedTextField(
                    value = phone, onValueChange = { phone = it },
                    label = { Text("Nomor WhatsApp") },
                    placeholder = { Text("08xx / 628xx") },
                    modifier = Modifier.fillMaxWidth(), singleLine = true,
                    isError = phoneError,
                    supportingText = {
                        if (phoneError) Text("Format tidak valid. Gunakan 08xx atau 628xx",
                            color = MaterialTheme.colorScheme.error)
                        else Text("Akan otomatis dinormalisasi ke 628xx")
                    }
                )
                OutlinedTextField(
                    value = instagram, onValueChange = { instagram = it.trimStart('@') },
                    label = { Text("Username Instagram") },
                    placeholder = { Text("username (tanpa @)") },
                    modifier = Modifier.fillMaxWidth(), singleLine = true,
                    leadingIcon = { Text("@", modifier = Modifier.padding(start = 12.dp)) }
                )
                OutlinedTextField(
                    value = category, onValueChange = { category = it },
                    label = { Text("Kategori") },
                    modifier = Modifier.fillMaxWidth(), singleLine = true
                )
                OutlinedTextField(
                    value = notes, onValueChange = { notes = it },
                    label = { Text("Catatan") },
                    modifier = Modifier.fillMaxWidth(), maxLines = 3
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (name.isNotBlank() && !phoneError) {
                        val normalizedPhone = if (phone.isNotBlank())
                            FonnteService.normalizePhone(phone) else ""
                        onSave(Contact(
                            id = initial?.id ?: 0L,
                            name = name.trim(),
                            phone = normalizedPhone,
                            instagramUsername = instagram.trim(),
                            category = category.trim(),
                            notes = notes.trim()
                        ))
                    }
                },
                enabled = name.isNotBlank() && !phoneError
            ) { Text("Simpan") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Batal") } }
    )
}
