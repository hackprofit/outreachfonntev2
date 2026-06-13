package com.aistudio.outreachpro.ui

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.ui.graphics.vector.ImageVector

sealed class Screen(val route: String) {
    object Dashboard   : Screen("dashboard")
    object Campaign    : Screen("campaign")
    object CampaignDetail : Screen("campaign_detail/{campaignId}") {
        fun createRoute(id: Long) = "campaign_detail/$id"
    }
    object Queue       : Screen("queue")
    object Template    : Screen("template")
    object Import      : Screen("import")
    object Analytics   : Screen("analytics")
    object Settings    : Screen("settings")
    object ContactForm : Screen("contact_form?contactId={contactId}") {
        fun createRoute(id: Long? = null) = if (id != null) "contact_form?contactId=$id" else "contact_form?contactId=-1"
    }
}

data class BottomNavItem(
    val screen: Screen,
    val label: String,
    val icon: ImageVector
)

val bottomNavItems = listOf(
    BottomNavItem(Screen.Dashboard, "Dashboard", Icons.Filled.Home),
    BottomNavItem(Screen.Campaign, "Campaign", Icons.Filled.Campaign),
    BottomNavItem(Screen.Queue, "Queue", Icons.Filled.List),
    BottomNavItem(Screen.Analytics, "Analitik", Icons.Filled.BarChart),
    BottomNavItem(Screen.Settings, "Pengaturan", Icons.Filled.Settings)
)
