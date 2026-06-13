package com.aistudio.outreachpro.data.db

import androidx.room.*
import com.aistudio.outreachpro.data.model.*
import kotlinx.coroutines.flow.Flow

// ─── Contact DAO ───────────────────────────────────────────────────────────
@Dao
interface ContactDao {
    @Query("SELECT * FROM contacts ORDER BY name ASC")
    fun getAllContacts(): Flow<List<Contact>>

    @Query("SELECT * FROM contacts WHERE id = :id")
    suspend fun getById(id: Long): Contact?

    @Query("SELECT * FROM contacts WHERE name LIKE '%' || :query || '%' OR phone LIKE '%' || :query || '%' OR instagramUsername LIKE '%' || :query || '%'")
    fun search(query: String): Flow<List<Contact>>

    @Query("SELECT COUNT(*) FROM contacts")
    suspend fun count(): Int

    @Query("SELECT COUNT(*) FROM contacts")
    fun observeCount(): Flow<Int>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(contact: Contact): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(contacts: List<Contact>)

    @Update
    suspend fun update(contact: Contact)

    @Delete
    suspend fun delete(contact: Contact)

    @Query("DELETE FROM contacts")
    suspend fun deleteAll()
}

// ─── Template DAO ──────────────────────────────────────────────────────────
@Dao
interface TemplateDao {
    @Query("SELECT * FROM templates ORDER BY updatedAt DESC")
    fun getAll(): Flow<List<MessageTemplate>>

    @Query("SELECT * FROM templates WHERE id = :id")
    suspend fun getById(id: Long): MessageTemplate?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(template: MessageTemplate): Long

    @Update
    suspend fun update(template: MessageTemplate)

    @Delete
    suspend fun delete(template: MessageTemplate)

    @Query("SELECT COUNT(*) FROM templates")
    suspend fun count(): Int
}

// ─── Campaign DAO ──────────────────────────────────────────────────────────
@Dao
interface CampaignDao {
    @Query("SELECT * FROM campaigns ORDER BY createdAt DESC")
    fun getAll(): Flow<List<Campaign>>

    @Query("SELECT * FROM campaigns WHERE id = :id")
    suspend fun getById(id: Long): Campaign?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(campaign: Campaign): Long

    @Update
    suspend fun update(campaign: Campaign)

    @Delete
    suspend fun delete(campaign: Campaign)

    @Query("SELECT COUNT(*) FROM campaigns")
    suspend fun count(): Int

    @Query("SELECT COUNT(*) FROM campaigns")
    fun observeCount(): Flow<Int>
}

// ─── Queue DAO ─────────────────────────────────────────────────────────────
@Dao
interface QueueDao {
    @Query("SELECT * FROM queue_items ORDER BY createdAt DESC")
    fun getAll(): Flow<List<QueueItem>>

    @Query("SELECT * FROM queue_items WHERE campaignId = :campaignId ORDER BY createdAt ASC")
    fun getByCampaign(campaignId: Long): Flow<List<QueueItem>>

    @Query("SELECT * FROM queue_items WHERE status = 'pending' ORDER BY createdAt ASC")
    fun getPending(): Flow<List<QueueItem>>

    @Query("SELECT * FROM queue_items WHERE id = :id")
    suspend fun getById(id: Long): QueueItem?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(item: QueueItem): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(items: List<QueueItem>)

    @Update
    suspend fun update(item: QueueItem)

    @Query("UPDATE queue_items SET status = :status, sentAt = :sentAt WHERE id = :id")
    suspend fun updateStatus(id: Long, status: String, sentAt: Long? = null)

    @Delete
    suspend fun delete(item: QueueItem)

    @Query("DELETE FROM queue_items WHERE campaignId = :campaignId")
    suspend fun deleteByCampaign(campaignId: Long)

    @Query("SELECT COUNT(*) FROM queue_items WHERE status = 'sent'")
    suspend fun countSent(): Int

    @Query("SELECT COUNT(*) FROM queue_items WHERE status = 'pending'")
    suspend fun countPending(): Int

    @Query("SELECT COUNT(*) FROM queue_items WHERE status = 'failed'")
    suspend fun countFailed(): Int

    @Query("SELECT COUNT(*) FROM queue_items WHERE status = 'sent' AND platform = 'whatsapp'")
    suspend fun countWaSent(): Int

    @Query("SELECT COUNT(*) FROM queue_items WHERE status = 'sent' AND platform = 'instagram'")
    suspend fun countIgSent(): Int

    // ── Flow-based: auto-update saat data berubah ──────────────────────────
    @Query("SELECT COUNT(*) FROM queue_items WHERE status = 'sent'")
    fun observeSent(): Flow<Int>

    @Query("SELECT COUNT(*) FROM queue_items WHERE status = 'pending'")
    fun observePending(): Flow<Int>

    @Query("SELECT COUNT(*) FROM queue_items WHERE status = 'failed'")
    fun observeFailed(): Flow<Int>

    @Query("SELECT COUNT(*) FROM queue_items WHERE status = 'sent' AND platform = 'whatsapp'")
    fun observeWaSent(): Flow<Int>

    @Query("SELECT COUNT(*) FROM queue_items WHERE status = 'sent' AND platform = 'instagram'")
    fun observeIgSent(): Flow<Int>
}

// ─── Settings DAO ──────────────────────────────────────────────────────────
@Dao
interface SettingsDao {
    @Query("SELECT value FROM app_settings WHERE `key` = :key")
    suspend fun get(key: String): String?

    @Query("SELECT value FROM app_settings WHERE `key` = :key")
    fun observe(key: String): Flow<String?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun set(setting: AppSetting)

    @Query("DELETE FROM app_settings WHERE `key` = :key")
    suspend fun delete(key: String)
}
