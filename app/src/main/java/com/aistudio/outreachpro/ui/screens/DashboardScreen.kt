package com.aistudio.outreachpro.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.aistudio.outreachpro.data.model.AnalyticsSummary
import com.aistudio.outreachpro.ui.Screen
import com.aistudio.outreachpro.ui.viewmodel.MainViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DashboardScreen(vm: MainViewModel, onNavigate: (String) -> Unit) {
    val analytics by vm.analytics.collectAsState()

    LaunchedEffect(Unit) { vm.refreshAnalytics() }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("AI Outreach Pro", fontWeight = FontWeight.Bold) },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    titleContentColor = Color.White
                )
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Text("Ringkasan", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(8.dp))
                StatGrid(analytics)
            }
            item {
                Text("Menu Cepat", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(8.dp))
                QuickActions(onNavigate)
            }
            item {
                PlatformCard(analytics)
            }
        }
    }
}

@Composable
private fun StatGrid(s: AnalyticsSummary) {
    val stats = listOf(
        Triple("Kontak", s.totalContacts.toString(), Icons.Filled.People),
        Triple("Campaign", s.totalCampaigns.toString(), Icons.Filled.Campaign),
        Triple("Terkirim", s.totalSent.toString(), Icons.Filled.CheckCircle),
        Triple("Pending", s.totalPending.toString(), Icons.Filled.HourglassBottom)
    )
    LazyVerticalGrid(
        columns = GridCells.Fixed(2),
        modifier = Modifier.height(200.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        userScrollEnabled = false
    ) {
        items(stats) { (label, value, icon) ->
            StatCard(label, value, icon)
        }
    }
}

@Composable
private fun StatCard(label: String, value: String, icon: ImageVector) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(icon, null, tint = MaterialTheme.colorScheme.primary)
            Column {
                Text(value, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
private fun QuickActions(onNavigate: (String) -> Unit) {
    val actions = listOf(
        Triple("Buat Campaign", Icons.Filled.AddCircle, Screen.Campaign.route),
        Triple("Kelola Template", Icons.Filled.Description, Screen.Template.route),
        Triple("Import Kontak", Icons.Filled.Upload, Screen.Import.route),
        Triple("Lihat Queue", Icons.Filled.List, Screen.Queue.route)
    )
    LazyVerticalGrid(
        columns = GridCells.Fixed(2),
        modifier = Modifier.height(200.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        userScrollEnabled = false
    ) {
        items(actions) { (label, icon, route) ->
            OutlinedCard(
                onClick = { onNavigate(route) },
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp).fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(icon, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(32.dp))
                    Text(label, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                }
            }
        }
    }
}

@Composable
private fun PlatformCard(s: AnalyticsSummary) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Per Platform", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceAround) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("📱 WhatsApp", style = MaterialTheme.typography.bodyMedium)
                    Text("${s.whatsappSent} terkirim", style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Bold, color = Color(0xFF25D366))
                }
                Box(modifier = Modifier.height(48.dp).width(1.dp).background(MaterialTheme.colorScheme.outlineVariant))
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("📸 Instagram", style = MaterialTheme.typography.bodyMedium)
                    Text("${s.instagramSent} terkirim", style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Bold, color = Color(0xFFE1306C))
                }
            }
        }
    }
}
