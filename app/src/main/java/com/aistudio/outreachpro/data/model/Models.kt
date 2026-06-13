package com.aistudio.outreachpro.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

// ─── Contact ───────────────────────────────────────────────────────────────
@Entity(tableName = "contacts")
data class Contact(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val phone: String = "",
    val instagramUsername: String = "",
    val category: String = "",
    val notes: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

// ─── Message Template ──────────────────────────────────────────────────────
@Entity(tableName = "templates")
data class MessageTemplate(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val content: String,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

// ─── Campaign ──────────────────────────────────────────────────────────────
@Entity(tableName = "campaigns")
data class Campaign(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val templateId: Long = 0,
    val imagePath: String = "",
    val platform: String = "whatsapp",   // "whatsapp" | "instagram" | "both"
    val status: String = "draft",        // "draft" | "active" | "completed"
    val createdAt: Long = System.currentTimeMillis()
)

// ─── Queue Item ────────────────────────────────────────────────────────────
@Entity(tableName = "queue_items")
data class QueueItem(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val campaignId: Long,
    val contactId: Long,
    val contactName: String,
    val contactPhone: String = "",
    val contactIg: String = "",
    val message: String,
    val imagePath: String = "",
    val platform: String = "whatsapp",   // "whatsapp" | "instagram" | "both"
    val status: String = "pending",      // "pending" | "sent" | "failed" | "skipped"
    val sentAt: Long? = null,
    val createdAt: Long = System.currentTimeMillis()
)

// ─── App Settings (key-value store) ───────────────────────────────────────
@Entity(tableName = "app_settings")
data class AppSetting(
    @PrimaryKey val key: String,
    val value: String
)

// ─── Analytics Summary ─────────────────────────────────────────────────────
data class AnalyticsSummary(
    val totalContacts: Int = 0,
    val totalCampaigns: Int = 0,
    val totalSent: Int = 0,
    val totalPending: Int = 0,
    val totalFailed: Int = 0,
    val whatsappSent: Int = 0,
    val instagramSent: Int = 0
)

// ─── Fonnte Send Result ────────────────────────────────────────────────────
sealed class FonnteResult {
    object Success : FonnteResult()
    data class Error(val message: String) : FonnteResult()
    object NoApiKey : FonnteResult()
    object InvalidPhone : FonnteResult()
}
