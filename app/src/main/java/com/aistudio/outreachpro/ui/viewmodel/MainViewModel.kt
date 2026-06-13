package com.aistudio.outreachpro.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.aistudio.outreachpro.data.db.AppDatabase
import com.aistudio.outreachpro.data.model.*
import com.aistudio.outreachpro.data.repository.OutreachRepository
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

class MainViewModel(app: Application) : AndroidViewModel(app) {

    private val db   = AppDatabase.getInstance(app)
    private val repo = OutreachRepository(
        db.contactDao(), db.templateDao(), db.campaignDao(), db.queueDao(), db.settingsDao()
    )

    // ── Contacts ──────────────────────────────────────────────────────────
    private val _searchQuery = MutableStateFlow("")
    val contacts: StateFlow<List<Contact>> = _searchQuery
        .debounce(300)
        .flatMapLatest { q ->
            if (q.isBlank()) repo.getAllContacts() else repo.searchContacts(q)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun setSearchQuery(q: String) { _searchQuery.value = q }

    fun saveContact(c: Contact) = viewModelScope.launch {
        if (c.id == 0L) repo.insertContact(c) else repo.updateContact(c)
    }

    fun deleteContact(c: Contact) = viewModelScope.launch { repo.deleteContact(c) }
    fun deleteAllContacts() = viewModelScope.launch { repo.deleteAllContacts() }
    fun importContacts(list: List<Contact>) = viewModelScope.launch { repo.insertContacts(list) }

    // ── Templates ─────────────────────────────────────────────────────────
    val templates: StateFlow<List<MessageTemplate>> = repo.getAllTemplates()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun saveTemplate(t: MessageTemplate) = viewModelScope.launch {
        if (t.id == 0L) repo.insertTemplate(t)
        else repo.updateTemplate(t.copy(updatedAt = System.currentTimeMillis()))
    }

    fun deleteTemplate(t: MessageTemplate) = viewModelScope.launch { repo.deleteTemplate(t) }

    // ── Campaigns ─────────────────────────────────────────────────────────
    val campaigns: StateFlow<List<Campaign>> = repo.getAllCampaigns()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun saveCampaign(c: Campaign) = viewModelScope.launch {
        if (c.id == 0L) repo.insertCampaign(c) else repo.updateCampaign(c)
    }

    fun deleteCampaign(c: Campaign) = viewModelScope.launch {
        repo.deleteQueueByCampaign(c.id)
        repo.deleteCampaign(c)
    }

    // ── Queue ─────────────────────────────────────────────────────────────
    val allQueue: StateFlow<List<QueueItem>> = repo.getAllQueue()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val queueItems: StateFlow<List<QueueItem>> = allQueue

    val pendingQueue: StateFlow<List<QueueItem>> = repo.getPendingQueue()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun addToQueue(items: List<QueueItem>) = viewModelScope.launch { repo.insertQueueItems(items) }

    fun markSent(item: QueueItem) = viewModelScope.launch {
        repo.updateQueueStatus(item.id, "sent", System.currentTimeMillis())
    }

    fun markSent(id: Long) = viewModelScope.launch {
        repo.updateQueueStatus(id, "sent", System.currentTimeMillis())
    }

    fun markFailed(item: QueueItem) = viewModelScope.launch { repo.updateQueueStatus(item.id, "failed") }
    fun markFailed(id: Long) = viewModelScope.launch { repo.updateQueueStatus(id, "failed") }
    fun markSkipped(item: QueueItem) = viewModelScope.launch { repo.updateQueueStatus(item.id, "skipped") }
    fun markSkipped(id: Long) = viewModelScope.launch { repo.updateQueueStatus(id, "skipped") }

    fun deleteQueueItem(item: QueueItem) = viewModelScope.launch { repo.deleteQueueItem(item) }
    fun deleteQueueItem(id: Long) = viewModelScope.launch {
        val item = allQueue.value.find { it.id == id }
        if (item != null) repo.deleteQueueItem(item)
    }

    fun clearSentItems() = viewModelScope.launch {
        allQueue.value.filter { it.status == "sent" }.forEach { repo.deleteQueueItem(it) }
    }

    // ── Fonnte Send ───────────────────────────────────────────────────────
    private val _fonnteResult = MutableStateFlow<FonnteResult?>(null)
    val fonnteResult: StateFlow<FonnteResult?> = _fonnteResult.asStateFlow()

    fun clearFonnteResult() { _fonnteResult.value = null }

    fun sendViaFonnte(item: QueueItem) = viewModelScope.launch {
        _fonnteResult.value = null
        val result = repo.sendViaFonnte(getApplication(), item)
        _fonnteResult.value = result
        if (result is FonnteResult.Success) {
            repo.updateQueueStatus(item.id, "sent", System.currentTimeMillis())
        } else if (result is FonnteResult.Error || result is FonnteResult.InvalidPhone) {
            repo.updateQueueStatus(item.id, "failed")
        }
    }

    // ── Settings ──────────────────────────────────────────────────────────
    val fonnteApiKey: StateFlow<String?> =
        repo.observeSetting(OutreachRepository.KEY_FONNTE_API)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val sendMode: StateFlow<String?> =
        repo.observeSetting(OutreachRepository.KEY_SEND_MODE)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val sendDelay: StateFlow<String?> =
        repo.observeSetting(OutreachRepository.KEY_SEND_DELAY)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    fun saveFonnteApiKey(key: String) = viewModelScope.launch {
        repo.setSetting(OutreachRepository.KEY_FONNTE_API, key.trim())
    }

    fun saveSendMode(mode: String) = viewModelScope.launch {
        repo.setSetting(OutreachRepository.KEY_SEND_MODE, mode)
    }

    fun saveSendDelay(seconds: String) = viewModelScope.launch {
        repo.setSetting(OutreachRepository.KEY_SEND_DELAY, seconds)
    }

    // ── Validate Fonnte Key ───────────────────────────────────────────────
    private val _validateResult = MutableStateFlow<FonnteResult?>(null)
    val validateResult: StateFlow<FonnteResult?> = _validateResult.asStateFlow()

    fun validateFonnteKey(key: String) = viewModelScope.launch {
        _validateResult.value = null
        _validateResult.value = repo.validateFonnteKey(key)
    }

    fun clearValidateResult() { _validateResult.value = null }

    // ── Analytics (fully reactive) ────────────────────────────────────────
    val analytics: StateFlow<AnalyticsSummary> = repo.observeAnalytics()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), AnalyticsSummary())

    fun refreshAnalytics() = Unit // no-op: Flow sudah reaktif
}
