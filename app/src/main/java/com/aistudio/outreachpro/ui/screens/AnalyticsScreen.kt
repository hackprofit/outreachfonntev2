package com.aistudio.outreachpro.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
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
import com.aistudio.outreachpro.ui.viewmodel.MainViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AnalyticsScreen(vm: MainViewModel) {
    val analytics by vm.analytics.collectAsState()

    LaunchedEffect(Unit) { vm.refreshAnalytics() }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Analitik") },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    titleContentColor = Color.White
                ),
                actions = {
                    IconButton(onClick = { vm.refreshAnalytics() }) {
                        Icon(Icons.Filled.Refresh, "Refresh", tint = Color.White)
                    }
                }
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier.padding(padding).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item { OverviewSection(analytics) }
            item { DeliveryRateCard(analytics) }
            item { PlatformBreakdownCard(analytics) }
            item { QueueStatusCard(analytics) }
        }
    }
}

@Composable
private fun OverviewSection(s: AnalyticsSummary) {
    Text("Overview", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
    Spacer(Modifier.height(8.dp))
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        OverviewTile("Kontak", s.totalContacts.toString(), Icons.Filled.People, Color(0xFF2196F3), Modifier.weight(1f))
        OverviewTile("Campaign", s.totalCampaigns.toString(), Icons.Filled.Campaign, Color(0xFF9C27B0), Modifier.weight(1f))
    }
    Spacer(Modifier.height(8.dp))
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        OverviewTile("Terkirim", s.totalSent.toString(), Icons.Filled.CheckCircle, Color(0xFF4CAF50), Modifier.weight(1f))
        OverviewTile("Pending", s.totalPending.toString(), Icons.Filled.HourglassBottom, Color(0xFFFF9800), Modifier.weight(1f))
    }
}

@Composable
private fun OverviewTile(label: String, value: String, icon: ImageVector, color: Color, modifier: Modifier) {
    Card(modifier = modifier, colors = CardDefaults.cardColors(containerColor = color.copy(alpha = 0.08f))) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Icon(icon, null, tint = color, modifier = Modifier.size(24.dp))
            Text(value, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold, color = color)
            Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun DeliveryRateCard(s: AnalyticsSummary) {
    val total = s.totalSent + s.totalPending + s.totalFailed
    val rate = if (total > 0) (s.totalSent.toFloat() / total) else 0f
    val rateColor = if (rate >= 0.8f) Color(0xFF4CAF50) else if (rate >= 0.5f) Color(0xFFFF9800) else MaterialTheme.colorScheme.error

    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Tingkat Pengiriman", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "${(rate * 100).toInt()}%",
                    style = MaterialTheme.typography.headlineLarge,
                    fontWeight = FontWeight.Bold,
                    color = rateColor
                )
                Spacer(Modifier.width(16.dp))
                Text("dari $total total antrian", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            LinearProgressIndicator(
                progress = { rate },
                modifier = Modifier.fillMaxWidth().height(8.dp),
                color = rateColor
            )
        }
    }
}

@Composable
private fun PlatformBreakdownCard(s: AnalyticsSummary) {
    val totalPlatform = s.whatsappSent + s.instagramSent
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("Per Platform (Terkirim)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("📱 WhatsApp", style = MaterialTheme.typography.bodyMedium)
                    Text("${s.whatsappSent} pesan", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                }
                val waProgress = if (totalPlatform > 0) s.whatsappSent.toFloat() / totalPlatform else 0f
                LinearProgressIndicator(
                    progress = { waProgress },
                    modifier = Modifier.fillMaxWidth().height(6.dp),
                    color = Color(0xFF25D366)
                )
            }
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("📸 Instagram", style = MaterialTheme.typography.bodyMedium)
                    Text("${s.instagramSent} pesan", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                }
                val igProgress = if (totalPlatform > 0) s.instagramSent.toFloat() / totalPlatform else 0f
                LinearProgressIndicator(
                    progress = { igProgress },
                    modifier = Modifier.fillMaxWidth().height(6.dp),
                    color = Color(0xFFE1306C)
                )
            }
        }
    }
}

@Composable
private fun QueueStatusCard(s: AnalyticsSummary) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Status Queue", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceAround) {
                StatusBadge("✅ Terkirim", s.totalSent.toString(), Color(0xFF4CAF50))
                StatusBadge("⏳ Pending", s.totalPending.toString(), Color(0xFFFF9800))
                StatusBadge("❌ Gagal", s.totalFailed.toString(), MaterialTheme.colorScheme.error)
            }
        }
    }
}

@Composable
private fun StatusBadge(label: String, value: String, color: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(value, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, color = color)
        Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
