package com.aistudio.outreachpro.data.repository

import android.content.Context
import android.net.Uri
import com.aistudio.outreachpro.data.db.*
import com.aistudio.outreachpro.data.model.*
import com.aistudio.outreachpro.utils.FonnteService
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine

class OutreachRepository(
    private val contactDao: ContactDao,
    private val templateDao: TemplateDao,
    private val campaignDao: CampaignDao,
    private val queueDao: QueueDao,
    private val settingsDao: SettingsDao
) {
    companion object {
        const val KEY_FONNTE_API = "fonnte_api_key"
        const val KEY_SEND_DELAY = "fonnte_send_delay"
        const val KEY_SEND_MODE  = "send_mode"
    }

    // ── Contacts ──────────────────────────────────────────────────────────
    fun getAllContacts(): Flow<List<Contact>> = contactDao.getAllContacts()
    fun searchContacts(q: String): Flow<List<Contact>> = contactDao.search(q)
    suspend fun getContactById(id: Long) = contactDao.getById(id)
    suspend fun insertContact(c: Contact) = contactDao.insert(c)
    suspend fun insertContacts(list: List<Contact>) = contactDao.insertAll(list)
    suspend fun updateContact(c: Contact) = contactDao.update(c)
    suspend fun deleteContact(c: Contact) = contactDao.delete(c)
    suspend fun deleteAllContacts() = contactDao.deleteAll()
    suspend fun contactCount() = contactDao.count()

    // ── Templates ─────────────────────────────────────────────────────────
    fun getAllTemplates(): Flow<List<MessageTemplate>> = templateDao.getAll()
    suspend fun getTemplateById(id: Long) = templateDao.getById(id)
    suspend fun insertTemplate(t: MessageTemplate) = templateDao.insert(t)
    suspend fun updateTemplate(t: MessageTemplate) = templateDao.update(t)
    suspend fun deleteTemplate(t: MessageTemplate) = templateDao.delete(t)

    // ── Campaigns ─────────────────────────────────────────────────────────
    fun getAllCampaigns(): Flow<List<Campaign>> = campaignDao.getAll()
    suspend fun getCampaignById(id: Long) = campaignDao.getById(id)
    suspend fun insertCampaign(c: Campaign) = campaignDao.insert(c)
    suspend fun updateCampaign(c: Campaign) = campaignDao.update(c)
    suspend fun deleteCampaign(c: Campaign) = campaignDao.delete(c)

    // ── Queue ─────────────────────────────────────────────────────────────
    fun getAllQueue(): Flow<List<QueueItem>> = queueDao.getAll()
    fun getQueueByCampaign(id: Long): Flow<List<QueueItem>> = queueDao.getByCampaign(id)
    fun getPendingQueue(): Flow<List<QueueItem>> = queueDao.getPending()
    suspend fun insertQueueItem(item: QueueItem) = queueDao.insert(item)
    suspend fun insertQueueItems(items: List<QueueItem>) = queueDao.insertAll(items)
    suspend fun updateQueueItem(item: QueueItem) = queueDao.update(item)
    suspend fun updateQueueStatus(id: Long, status: String, sentAt: Long? = null) =
        queueDao.updateStatus(id, status, sentAt)
    suspend fun deleteQueueItem(item: QueueItem) = queueDao.delete(item)
    suspend fun deleteQueueByCampaign(id: Long) = queueDao.deleteByCampaign(id)

    // ── Settings ──────────────────────────────────────────────────────────
    suspend fun getSetting(key: String): String? = settingsDao.get(key)
    fun observeSetting(key: String): Flow<String?> = settingsDao.observe(key)
    suspend fun setSetting(key: String, value: String) = settingsDao.set(AppSetting(key, value))
    suspend fun deleteSetting(key: String) = settingsDao.delete(key)

    // ── Fonnte ────────────────────────────────────────────────────────────
    suspend fun sendViaFonnte(context: Context, item: QueueItem): FonnteResult {
        val apiKey = getSetting(KEY_FONNTE_API) ?: return FonnteResult.NoApiKey
        val delay  = getSetting(KEY_SEND_DELAY)?.toIntOrNull() ?: 3

        var imageBytes: ByteArray? = null
        var imageFileName: String? = null

        if (item.imagePath.isNotBlank()) {
            try {
                val uri = Uri.parse(item.imagePath)
                context.contentResolver.openInputStream(uri)?.use { input ->
                    imageBytes = input.readBytes()
                }
                // Tentukan ekstensi dari mime type, fallback ke jpg
                val mime = context.contentResolver.getType(uri)
                val ext = when {
                    mime?.contains("png") == true -> "png"
                    mime?.contains("webp") == true -> "webp"
                    mime?.contains("gif") == true -> "gif"
                    else -> "jpg"
                }
                imageFileName = "image_${item.id}.$ext"
            } catch (e: Exception) {
                // Jika gambar gagal dibaca (URI sudah tidak valid/expired),
                // pesan tetap dikirim tanpa gambar
                imageBytes = null
                imageFileName = null
            }
        }

        return FonnteService.sendMessage(
            apiKey  = apiKey,
            target  = item.contactPhone,
            message = item.message,
            delay   = delay,
            imageBytes = imageBytes,
            imageFileName = imageFileName
        )
    }

    suspend fun validateFonnteKey(apiKey: String): FonnteResult =
        FonnteService.validateApiKey(apiKey)

    // ── Analytics: 7 Flow digabung dengan nested combine ──────────────────
    // Kotlin combine() hanya support maks 5 parameter.
    // Solusi: combine 5 queue flows dulu → hasilkan data class sementara,
    // lalu combine lagi dengan 2 count flows.
    fun observeAnalytics(): Flow<AnalyticsSummary> {
        // Tahap 1: gabung 5 queue flow
        val queueFlow = combine(
            queueDao.observeSent(),
            queueDao.observePending(),
            queueDao.observeFailed(),
            queueDao.observeWaSent(),
            queueDao.observeIgSent()
        ) { sent, pending, failed, waSent, igSent ->
            intArrayOf(sent, pending, failed, waSent, igSent)
        }

        // Tahap 2: gabung dengan 2 count flow contacts & campaigns
        return combine(
            queueFlow,
            contactDao.observeCount(),
            campaignDao.observeCount()
        ) { queueCounts, contacts, campaigns ->
            AnalyticsSummary(
                totalContacts  = contacts,
                totalCampaigns = campaigns,
                totalSent      = queueCounts[0],
                totalPending   = queueCounts[1],
                totalFailed    = queueCounts[2],
                whatsappSent   = queueCounts[3],
                instagramSent  = queueCounts[4]
            )
        }
    }
}
