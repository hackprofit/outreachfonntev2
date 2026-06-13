package com.aistudio.outreachpro.ui.screens

import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.aistudio.outreachpro.data.model.Campaign
import com.aistudio.outreachpro.data.model.Contact
import com.aistudio.outreachpro.data.model.MessageTemplate
import com.aistudio.outreachpro.data.model.QueueItem
import com.aistudio.outreachpro.ui.viewmodel.MainViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CampaignScreen(vm: MainViewModel, onNavigateToQueue: () -> Unit) {
    val campaigns by vm.campaigns.collectAsState()
    val templates by vm.templates.collectAsState()
    val contacts by vm.contacts.collectAsState()
    var showForm by remember { mutableStateOf(false) }
    var editCampaign by remember { mutableStateOf<Campaign?>(null) }
    var showSendDialog by remember { mutableStateOf<Campaign?>(null) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Campaign") },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    titleContentColor = Color.White
                ),
                actions = {
                    IconButton(onClick = { editCampaign = null; showForm = true }) {
                        Icon(Icons.Filled.Add, "Tambah", tint = Color.White)
                    }
                }
            )
        }
    ) { padding ->
        if (campaigns.isEmpty()) {
            EmptyCampaignPlaceholder(modifier = Modifier.padding(padding)) { showForm = true }
        } else {
            LazyColumn(
                modifier = Modifier.padding(padding).padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(campaigns) { c ->
                    CampaignCard(
                        campaign = c,
                        onEdit = { editCampaign = it; showForm = true },
                        onDelete = { vm.deleteCampaign(it) },
                        onSend = { showSendDialog = it }
                    )
                }
            }
        }
    }

    if (showForm) {
        CampaignFormDialog(
            initial = editCampaign,
            templates = templates,
            onDismiss = { showForm = false },
            onSave = { c ->
                vm.saveCampaign(c)
                showForm = false
            }
        )
    }

    showSendDialog?.let { campaign ->
        SendCampaignDialog(
            campaign = campaign,
            contacts = contacts,
            templates = templates,
            onDismiss = { showSendDialog = null },
            onAddToQueue = { items ->
                vm.addToQueue(items)
                showSendDialog = null
                onNavigateToQueue()
            }
        )
    }
}

@Composable
fun CampaignCard(
    campaign: Campaign,
    onEdit: (Campaign) -> Unit,
    onDelete: (Campaign) -> Unit,
    onSend: (Campaign) -> Unit
) {
    val platformColor = when (campaign.platform) {
        "whatsapp"  -> Color(0xFF25D366)
        "instagram" -> Color(0xFFE1306C)
        else        -> Color(0xFF5851DB)
    }
    val platformLabel = when (campaign.platform) {
        "whatsapp"  -> "📱 WhatsApp"
        "instagram" -> "📸 Instagram"
        else        -> "📱📸 Keduanya"
    }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(campaign.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    AssistChip(
                        onClick = {},
                        label = { Text(platformLabel, style = MaterialTheme.typography.bodySmall) },
                        colors = AssistChipDefaults.assistChipColors(containerColor = platformColor.copy(alpha = 0.12f)),
                        border = BorderStroke(1.dp, platformColor.copy(alpha = 0.3f))
                    )
                }
                if (campaign.imagePath.isNotEmpty()) {
                    AsyncImage(
                        model = campaign.imagePath,
                        contentDescription = null,
                        modifier = Modifier.size(56.dp).clip(RoundedCornerShape(8.dp)),
                        contentScale = ContentScale.Crop
                    )
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilledTonalButton(
                    onClick = { onSend(campaign) },
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Filled.Send, null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Kirim")
                }
                IconButton(onClick = { onEdit(campaign) }) {
                    Icon(Icons.Filled.Edit, "Edit")
                }
                IconButton(onClick = { showDeleteConfirm = true }) {
                    Icon(Icons.Filled.Delete, "Hapus", tint = MaterialTheme.colorScheme.error)
                }
            }
        }
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("Hapus Campaign?") },
            text = { Text("Campaign \"${campaign.name}\" dan semua queue-nya akan dihapus.") },
            confirmButton = {
                TextButton(onClick = { onDelete(campaign); showDeleteConfirm = false }) {
                    Text("Hapus", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) { Text("Batal") }
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CampaignFormDialog(
    initial: Campaign?,
    templates: List<MessageTemplate>,
    onDismiss: () -> Unit,
    onSave: (Campaign) -> Unit
) {
    var name by remember { mutableStateOf(initial?.name ?: "") }
    var selectedTemplateId by remember { mutableStateOf(initial?.templateId ?: 0L) }
    var platform by remember { mutableStateOf(initial?.platform ?: "whatsapp") }
    var templateExpanded by remember { mutableStateOf(false) }

    // Multi-image state: simpan list URI, imagePath ke DB = URI pertama
    var selectedImages by remember {
        mutableStateOf<List<Uri>>(
            if (initial?.imagePath.isNullOrBlank()) emptyList()
            else listOf(Uri.parse(initial!!.imagePath))
        )
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "Buat Campaign" else "Edit Campaign") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Nama Campaign") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )

                ExposedDropdownMenuBox(expanded = templateExpanded, onExpandedChange = { templateExpanded = it }) {
                    val selectedTemplate = templates.find { it.id == selectedTemplateId }
                    OutlinedTextField(
                        value = selectedTemplate?.title ?: "Pilih Template",
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Template Pesan") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(templateExpanded) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                    )
                    ExposedDropdownMenu(expanded = templateExpanded, onDismissRequest = { templateExpanded = false }) {
                        templates.forEach { t ->
                            DropdownMenuItem(
                                text = { Text(t.title) },
                                onClick = { selectedTemplateId = t.id; templateExpanded = false }
                            )
                        }
                    }
                }

                Text("Platform", style = MaterialTheme.typography.labelMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("whatsapp" to "📱 WA", "instagram" to "📸 IG", "both" to "📱📸 Keduanya").forEach { (value, label) ->
                        FilterChip(
                            selected = platform == value,
                            onClick = { platform = value },
                            label = { Text(label) }
                        )
                    }
                }

                // ── Multi-image picker (maks 4) ──────────────────────────
                ImagePickerSection(
                    selectedImages = selectedImages,
                    onImagesChanged = { selectedImages = it },
                    label = "Gambar Campaign (opsional, maks 4)"
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (name.isNotBlank()) {
                        // Simpan URI pertama sebagai imagePath (untuk backward compat)
                        val imagePath = selectedImages.firstOrNull()?.toString() ?: ""
                        onSave(Campaign(
                            id = initial?.id ?: 0L,
                            name = name.trim(),
                            templateId = selectedTemplateId,
                            imagePath = imagePath,
                            platform = platform,
                            status = initial?.status ?: "draft"
                        ))
                    }
                },
                enabled = name.isNotBlank()
            ) { Text("Simpan") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Batal") } }
    )
}

@Composable
fun SendCampaignDialog(
    campaign: Campaign,
    contacts: List<Contact>,
    templates: List<MessageTemplate>,
    onDismiss: () -> Unit,
    onAddToQueue: (List<QueueItem>) -> Unit
) {
    val template = templates.find { it.id == campaign.templateId }
    val selectedContacts = remember { mutableStateListOf<Contact>() }
    var searchQuery      by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf("Semua") }
    var showPreview      by remember { mutableStateOf(false) }

    // Daftar kategori unik dari semua kontak (yang sesuai platform)
    val platformFiltered = contacts.filter { c ->
        when (campaign.platform) {
            "whatsapp"  -> c.phone.isNotEmpty()
            "instagram" -> c.instagramUsername.isNotEmpty()
            else        -> c.phone.isNotEmpty() || c.instagramUsername.isNotEmpty()
        }
    }

    val categories = remember(platformFiltered) {
        listOf("Semua") + platformFiltered
            .map { it.category.ifBlank { "Tanpa Kategori" } }
            .distinct()
            .sorted()
    }

    // Filter berdasarkan kategori + search
    val filtered = platformFiltered.filter { c ->
        val matchCategory = selectedCategory == "Semua" ||
            (selectedCategory == "Tanpa Kategori" && c.category.isBlank()) ||
            c.category == selectedCategory
        val matchSearch = searchQuery.isBlank() ||
            c.name.contains(searchQuery, ignoreCase = true) ||
            c.phone.contains(searchQuery) ||
            c.instagramUsername.contains(searchQuery, ignoreCase = true)
        matchCategory && matchSearch
    }

    val allFilteredSelected = filtered.isNotEmpty() && filtered.all { it in selectedContacts }

    // Preview pesan (pakai kontak pertama yang dipilih sebagai contoh)
    val previewContact = selectedContacts.firstOrNull() ?: filtered.firstOrNull()
    val previewMessage = template?.content.orEmpty()
        .replace("{nama}", previewContact?.name ?: "Nama Kontak")
        .replace("{name}", previewContact?.name ?: "Nama Kontak")
        .replace("{phone}", previewContact?.phone ?: "08xx")
        .replace("{instagram}", previewContact?.instagramUsername ?: "username")
        .replace("{kategori}", previewContact?.category ?: "")
        .replace("{catatan}", previewContact?.notes ?: "")

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    Icons.Filled.Campaign, null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    campaign.name,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )
            }
        },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {

                // ── Info template ────────────────────────────────────────
                if (template == null) {
                    Card(colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.errorContainer)) {
                        Text(
                            "⚠️ Campaign ini belum punya template pesan.",
                            modifier = Modifier.padding(8.dp),
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                } else {
                    // Preview toggle
                    OutlinedCard(
                        onClick = { showPreview = !showPreview },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                Icons.Filled.Description, null,
                                modifier = Modifier.size(16.dp),
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Spacer(Modifier.width(6.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    "Template: ${template.title}",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    if (showPreview) "Ketuk untuk sembunyikan" else "Ketuk untuk preview pesan",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Icon(
                                if (showPreview) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                                null, modifier = Modifier.size(18.dp)
                            )
                        }
                        if (showPreview) {
                            HorizontalDivider()
                            Column(modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    "Preview (${previewContact?.name ?: "kontak pertama"}):",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Surface(
                                    color = Color(0xFF25D366).copy(alpha = 0.08f),
                                    shape = MaterialTheme.shapes.small
                                ) {
                                    Text(
                                        previewMessage,
                                        style = MaterialTheme.typography.bodySmall,
                                        modifier = Modifier.padding(10.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                // ── Search ───────────────────────────────────────────────
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Cari nama, nomor, username...") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    leadingIcon = { Icon(Icons.Filled.Search, null) },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { searchQuery = "" }) {
                                Icon(Icons.Filled.Clear, null)
                            }
                        }
                    }
                )

                // ── Filter kategori ──────────────────────────────────────
                if (categories.size > 1) {
                    androidx.compose.foundation.lazy.LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        items(categories) { cat ->
                            val count = if (cat == "Semua") platformFiltered.size
                                        else platformFiltered.count {
                                            if (cat == "Tanpa Kategori") it.category.isBlank()
                                            else it.category == cat
                                        }
                            FilterChip(
                                selected = selectedCategory == cat,
                                onClick  = {
                                    selectedCategory = cat
                                    // Clear selected saat ganti kategori supaya tidak membingungkan
                                    selectedContacts.clear()
                                },
                                label = { Text("$cat ($count)", style = MaterialTheme.typography.labelSmall) }
                            )
                        }
                    }
                }

                // ── Header: Select All + counter ─────────────────────────
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        if (selectedContacts.isEmpty())
                            "${filtered.size} kontak tersedia"
                        else
                            "${selectedContacts.size} dipilih dari ${filtered.size}",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = if (selectedContacts.isNotEmpty())
                            MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    // Tombol Select All / Deselect All
                    if (filtered.isNotEmpty()) {
                        TextButton(
                            onClick = {
                                if (allFilteredSelected) {
                                    // Deselect hanya yang sedang terfilter
                                    selectedContacts.removeAll(filtered.toSet())
                                } else {
                                    // Select semua yang terfilter (hindari duplikat)
                                    filtered.forEach { c ->
                                        if (c !in selectedContacts) selectedContacts.add(c)
                                    }
                                }
                            },
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Icon(
                                if (allFilteredSelected) Icons.Filled.Deselect
                                else Icons.Filled.SelectAll,
                                null, modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(
                                if (allFilteredSelected) "Batal Semua" else "Pilih Semua",
                                style = MaterialTheme.typography.labelMedium
                            )
                        }
                    }
                }

                // ── List kontak ──────────────────────────────────────────
                if (filtered.isEmpty()) {
                    Box(
                        modifier = Modifier.fillMaxWidth().height(80.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            if (searchQuery.isNotEmpty() || selectedCategory != "Semua")
                                "Tidak ada kontak yang cocok"
                            else "Tidak ada kontak dengan platform yang sesuai",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else {
                    LazyColumn(modifier = Modifier.heightIn(max = 220.dp)) {
                        items(filtered, key = { it.id }) { c ->
                            val selected = c in selectedContacts
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        if (selected) selectedContacts.remove(c)
                                        else selectedContacts.add(c)
                                    }
                                    .padding(vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Checkbox(
                                    checked = selected,
                                    onCheckedChange = {
                                        if (it) selectedContacts.add(c)
                                        else selectedContacts.remove(c)
                                    }
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            c.name,
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.Medium
                                        )
                                        if (c.category.isNotBlank()) {
                                            Surface(
                                                color = MaterialTheme.colorScheme.secondaryContainer,
                                                shape = MaterialTheme.shapes.extraSmall
                                            ) {
                                                Text(
                                                    c.category,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp),
                                                    color = MaterialTheme.colorScheme.onSecondaryContainer
                                                )
                                            }
                                        }
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        if (c.phone.isNotEmpty()) Text(
                                            "📱 ${c.phone}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        if (c.instagramUsername.isNotEmpty()) Text(
                                            "📸 @${c.instagramUsername}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                            HorizontalDivider(thickness = 0.5.dp)
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val baseMsg = template?.content ?: ""
                    val items = selectedContacts.map { c ->
                        val msg = baseMsg
                            .replace("{nama}", c.name)
                            .replace("{name}", c.name)
                            .replace("{phone}", c.phone)
                            .replace("{instagram}", c.instagramUsername)
                            .replace("{kategori}", c.category)
                            .replace("{catatan}", c.notes)
                        QueueItem(
                            campaignId   = campaign.id,
                            contactId    = c.id,
                            contactName  = c.name,
                            contactPhone = c.phone,
                            contactIg    = c.instagramUsername,
                            message      = msg,
                            imagePath    = campaign.imagePath,
                            platform     = campaign.platform
                        )
                    }
                    if (items.isNotEmpty()) onAddToQueue(items)
                },
                enabled = selectedContacts.isNotEmpty() && template != null
            ) {
                Icon(Icons.Filled.Queue, null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Tambah ke Queue (${selectedContacts.size})")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Batal") }
        }
    )
}

@Composable
private fun EmptyCampaignPlaceholder(modifier: Modifier, onCreate: () -> Unit) {
    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Icon(Icons.Filled.Campaign, null, modifier = Modifier.size(64.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
            Text("Belum ada campaign", style = MaterialTheme.typography.titleMedium)
            Text("Buat campaign pertama kamu", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Button(onClick = onCreate) {
                Icon(Icons.Filled.Add, null)
                Spacer(Modifier.width(8.dp))
                Text("Buat Campaign")
            }
        }
    }
}
