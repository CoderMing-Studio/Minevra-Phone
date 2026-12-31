package com.coderming.minevraphone.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.coderming.minevraphone.data.model.BlockedNumber
import com.coderming.minevraphone.data.model.CallLogEntry
import com.coderming.minevraphone.data.model.CallType
import com.coderming.minevraphone.data.model.Contact
import com.coderming.minevraphone.data.model.GroupedCallLog
import com.coderming.minevraphone.data.model.RecentsFilter
import com.coderming.minevraphone.data.model.RecordingFile
import com.coderming.minevraphone.data.model.SimAccount
import com.coderming.minevraphone.data.model.ThemeMode
import com.coderming.minevraphone.data.model.UserSettings
import com.coderming.minevraphone.data.repository.CallLogRepository
import com.coderming.minevraphone.data.updater.ReleaseInfo
import com.coderming.minevraphone.data.updater.UpdateUiState
import com.coderming.minevraphone.data.util.T9Matcher
import com.coderming.minevraphone.di.AppContainer
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class DialerUiState(
    val groupedCallLogs: List<GroupedCallLog> = emptyList(),
    val contacts: List<Contact> = emptyList(),
    val favoriteContacts: List<Contact> = emptyList(),
    val matchedContacts: List<Contact> = emptyList(),
    val availableSims: List<SimAccount> = emptyList(),
    val selectedSimHandleId: String? = null,
    val blockedNumbers: List<BlockedNumber> = emptyList(),
    val recordings: List<RecordingFile> = emptyList(),
    val searchQuery: String = "",
    val dialpadInput: String = "",
    val isDialpadOpen: Boolean = false,
    val recentsFilter: RecentsFilter = RecentsFilter.ALL,
    val isLoading: Boolean = false,
    val settings: UserSettings = UserSettings()
)

class MainViewModel(private val container: AppContainer) : ViewModel() {

    private val rawCallLogs = MutableStateFlow<List<CallLogEntry>>(emptyList())
    private val rawContacts = MutableStateFlow<List<Contact>>(emptyList())
    private val availableSims = MutableStateFlow<List<SimAccount>>(emptyList())
    private val blockedNumbers = MutableStateFlow<List<BlockedNumber>>(emptyList())
    private val recordings = MutableStateFlow<List<RecordingFile>>(emptyList())

    private val searchQuery = MutableStateFlow("")
    private val dialpadInput = MutableStateFlow("")
    private val isDialpadOpen = MutableStateFlow(false)
    private val recentsFilter = MutableStateFlow(RecentsFilter.ALL)
    private val isLoading = MutableStateFlow(false)

    val settings: StateFlow<UserSettings> = container.settingsRepository.settings
    val updateState: StateFlow<UpdateUiState> = container.appUpdateManager.state
    val currentAppVersion: String = container.appUpdateManager.currentVersion

    val uiState: StateFlow<DialerUiState> = combine(
        combine(rawCallLogs, rawContacts, availableSims, blockedNumbers, recordings) { logs, contacts, sims, blocked, recs ->
            DataBundle(logs, contacts, sims, blocked, recs)
        },
        combine(searchQuery, dialpadInput, isDialpadOpen, recentsFilter, isLoading) { query, dial, open, filter, loading ->
            UiControls(query, dial, open, filter, loading)
        },
        settings
    ) { data, controls, userSettings ->
        val activeQuery = if (controls.isDialpadOpen && controls.dialpadInput.isNotBlank()) {
            controls.dialpadInput
        } else {
            controls.searchQuery
        }

        // Build lookup maps of known contact phone tails for accurate photo/name enrichment & Unknown filtering
        val knownNumberTails = HashSet<String>(data.contacts.size * 2)
        val contactByTail = HashMap<String, Contact>(data.contacts.size * 2)
        data.contacts.forEach { contact ->
            contact.phoneNumbers.forEach { phone ->
                val clean = T9Matcher.stripPhoneNumber(phone.number)
                if (clean.isNotEmpty()) {
                    knownNumberTails.add(clean)
                    contactByTail.putIfAbsent(clean, contact)
                    if (clean.length >= 7) {
                        val tail = clean.takeLast(7)
                        knownNumberTails.add(tail)
                        contactByTail.putIfAbsent(tail, contact)
                    }
                }
            }
        }

        val enrichedLogs = data.logs.map { entry ->
            val clean = T9Matcher.stripPhoneNumber(entry.number)
            val matched = contactByTail[clean] ?: if (clean.length >= 7) contactByTail[clean.takeLast(7)] else null
            if (matched != null && (entry.photoUri.isNullOrBlank() || entry.contactName.isNullOrBlank())) {
                entry.copy(
                    contactName = entry.contactName?.takeIf { it.isNotBlank() } ?: matched.displayName,
                    photoUri = entry.photoUri?.takeIf { it.isNotBlank() } ?: matched.photoUri
                )
            } else {
                entry
            }
        }

        val filteredRawLogs = enrichedLogs.filter { entry ->
            val passesFilter = when (controls.recentsFilter) {
                RecentsFilter.ALL -> true
                RecentsFilter.MISSED -> entry.type == CallType.MISSED
                RecentsFilter.OUTGOING -> entry.type == CallType.OUTGOING
                RecentsFilter.ANSWERED -> entry.type == CallType.INCOMING && entry.durationSeconds > 0L
                RecentsFilter.UNKNOWN_NUMBERS -> {
                    val clean = T9Matcher.stripPhoneNumber(entry.number)
                    val inContacts = clean.isNotEmpty() && (
                        knownNumberTails.contains(clean) ||
                            (clean.length >= 7 && knownNumberTails.contains(clean.takeLast(7)))
                        )
                    entry.contactName.isNullOrBlank() && !inContacts
                }
            }
            if (!passesFilter) return@filter false

            if (activeQuery.isBlank()) {
                true
            } else {
                T9Matcher.matches(
                    query = activeQuery,
                    name = entry.contactName,
                    numbers = listOf(entry.number, entry.formattedNumber),
                    enableT9 = userSettings.t9SearchEnabled
                )
            }
        }

        val groupedLogs = CallLogRepository.groupConsecutiveCalls(filteredRawLogs)

        val filteredContacts = if (activeQuery.isBlank()) {
            data.contacts
        } else {
            data.contacts.filter { contact ->
                T9Matcher.matches(
                    query = activeQuery,
                    name = contact.displayName,
                    numbers = contact.phoneNumbers.map { it.number },
                    enableT9 = userSettings.t9SearchEnabled
                )
            }
        }

        val selectedSim = userSettings.preferredSimHandleId
            ?.takeIf { id -> data.sims.any { it.handleId == id } }
            ?: data.sims.firstOrNull()?.handleId

        DialerUiState(
            groupedCallLogs = groupedLogs,
            contacts = if (controls.searchQuery.isBlank()) data.contacts else filteredContacts,
            favoriteContacts = data.contacts.filter { it.isStarred },
            matchedContacts = if (activeQuery.isNotBlank()) filteredContacts.take(8) else emptyList(),
            availableSims = data.sims,
            selectedSimHandleId = selectedSim,
            blockedNumbers = data.blocked,
            recordings = data.recordings,
            searchQuery = controls.searchQuery,
            dialpadInput = controls.dialpadInput,
            isDialpadOpen = controls.isDialpadOpen,
            recentsFilter = controls.recentsFilter,
            isLoading = controls.isLoading,
            settings = userSettings
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = DialerUiState(settings = settings.value)
    )

    init {
        refreshAll()
    }

    fun refreshAll() {
        viewModelScope.launch {
            isLoading.value = true
            rawCallLogs.value = container.callLogRepository.getCallLogs()
            rawContacts.value = container.contactsRepository.getContacts()
            availableSims.value = container.simRepository.getAvailableSims()
            blockedNumbers.value = container.blockedNumbersRepository.getBlockedNumbers()
            recordings.value = container.callRecorderManager.listRecordings()
            isLoading.value = false
        }
    }

    fun updateSearchQuery(query: String) {
        searchQuery.value = query
    }

    fun setRecentsFilter(filter: RecentsFilter) {
        recentsFilter.value = filter
    }

    fun setDialpadOpen(open: Boolean) {
        isDialpadOpen.value = open
    }

    fun toggleDialpad() {
        isDialpadOpen.update { !it }
    }

    fun appendDialpadDigit(digit: Char) {
        dialpadInput.update { it + digit }
        val s = settings.value
        if (s.dialpadTonesEnabled) {
            container.dialerHelper.playDialpadTone(digit)
        }
        if (s.hapticFeedbackEnabled) {
            container.dialerHelper.performHapticTick()
        }
    }

    fun setDialpadNumber(number: String, openDialpad: Boolean = true) {
        dialpadInput.value = number
        if (openDialpad) isDialpadOpen.value = true
    }

    fun backspaceDialpad() {
        dialpadInput.update { if (it.isNotEmpty()) it.dropLast(1) else it }
        if (settings.value.hapticFeedbackEnabled) {
            container.dialerHelper.performHapticTick()
        }
    }

    fun clearDialpad() {
        dialpadInput.value = ""
    }

    fun selectSim(handleId: String) {
        container.settingsRepository.setPreferredSimHandleId(handleId)
    }

    fun placeCall(number: String, overrideSimHandleId: String? = null) {
        val clean = number.trim()
        if (clean.isEmpty()) return
        val simId = overrideSimHandleId ?: uiState.value.selectedSimHandleId
        val simHandle = availableSims.value.firstOrNull { it.handleId == simId }?.handle
        container.dialerHelper.placeCall(clean, simHandle)
    }

    fun openSms(number: String, message: String = "") {
        container.dialerHelper.openSmsComposer(number, message)
    }

    fun toggleContactStarred(contact: Contact) {
        viewModelScope.launch {
            if (container.contactsRepository.setStarred(contact.id, !contact.isStarred)) {
                rawContacts.value = container.contactsRepository.getContacts()
            }
        }
    }

    suspend fun loadContactDraft(contactId: Long): com.coderming.minevraphone.data.model.ContactDraft {
        return container.contactsRepository.loadContactDraft(contactId)
    }

    fun saveContactDraft(
        draft: com.coderming.minevraphone.data.model.ContactDraft,
        onDone: (Boolean) -> Unit = {}
    ) {
        viewModelScope.launch {
            val ok = container.contactsRepository.saveContactDraft(draft)
            if (ok) {
                rawContacts.value = container.contactsRepository.getContacts()
                rawCallLogs.value = container.callLogRepository.getCallLogs()
            }
            onDone(ok)
        }
    }

    fun deleteContact(contactId: Long, onDone: (Boolean) -> Unit = {}) {
        viewModelScope.launch {
            val ok = container.contactsRepository.deleteContact(contactId)
            if (ok) {
                rawContacts.value = container.contactsRepository.getContacts()
            }
            onDone(ok)
        }
    }

    fun deleteCallLogEntry(id: Long) {
        viewModelScope.launch {
            if (container.callLogRepository.deleteCallLogEntry(id)) {
                rawCallLogs.value = container.callLogRepository.getCallLogs()
            }
        }
    }

    fun getHistoryForNumber(number: String): List<CallLogEntry> {
        val target = T9Matcher.stripPhoneNumber(number)
        if (target.isEmpty()) return emptyList()
        return rawCallLogs.value.filter { entry ->
            val clean = T9Matcher.stripPhoneNumber(entry.number)
            clean == target || (clean.length >= 7 && target.length >= 7 && clean.takeLast(7) == target.takeLast(7))
        }
    }

    fun blockNumber(number: String) {
        viewModelScope.launch {
            container.blockedNumbersRepository.blockNumber(number)
            blockedNumbers.value = container.blockedNumbersRepository.getBlockedNumbers()
        }
    }

    fun unblockNumber(number: String) {
        viewModelScope.launch {
            container.blockedNumbersRepository.unblockNumber(number)
            blockedNumbers.value = container.blockedNumbersRepository.getBlockedNumbers()
        }
    }

    fun isNumberBlocked(number: String): Boolean {
        val target = T9Matcher.stripPhoneNumber(number)
        if (target.isEmpty()) return false
        return blockedNumbers.value.any {
            val clean = T9Matcher.stripPhoneNumber(it.originalNumber)
            clean == target || (clean.length >= 7 && target.length >= 7 && clean.takeLast(7) == target.takeLast(7))
        }
    }

    fun deleteRecording(filePath: String) {
        viewModelScope.launch {
            container.callRecorderManager.deleteRecording(filePath)
            recordings.value = container.callRecorderManager.listRecordings()
        }
    }

    fun setThemeMode(mode: ThemeMode) = container.settingsRepository.setThemeMode(mode)
    fun setDialpadTones(enabled: Boolean) = container.settingsRepository.setDialpadTonesEnabled(enabled)
    fun setHapticFeedback(enabled: Boolean) = container.settingsRepository.setHapticFeedbackEnabled(enabled)
    fun setT9Search(enabled: Boolean) = container.settingsRepository.setT9SearchEnabled(enabled)
    fun setAutoRecord(enabled: Boolean) = container.settingsRepository.setAutoRecordEnabled(enabled)
    fun setIdentifyNumbers(enabled: Boolean) = container.settingsRepository.setIdentifyNumbersEnabled(enabled)
    fun setShowLocation(enabled: Boolean) = container.settingsRepository.setShowLocationEnabled(enabled)
    fun setAutoAnswer(enabled: Boolean) = container.settingsRepository.setAutoAnswerEnabled(enabled)
    fun setRaiseToAnswer(enabled: Boolean) = container.settingsRepository.setRaiseToAnswerEnabled(enabled)

    fun checkForUpdates() {
        viewModelScope.launch {
            container.appUpdateManager.checkForUpdates()
        }
    }

    fun downloadUpdate(release: ReleaseInfo) {
        viewModelScope.launch {
            container.appUpdateManager.downloadUpdate(release)
        }
    }

    fun installDownloadedUpdate(file: java.io.File) {
        container.appUpdateManager.installApk(file)
    }

    override fun onCleared() {
        container.dialerHelper.release()
        super.onCleared()
    }

    private data class DataBundle(
        val logs: List<CallLogEntry>,
        val contacts: List<Contact>,
        val sims: List<SimAccount>,
        val blocked: List<BlockedNumber>,
        val recordings: List<RecordingFile>
    )

    private data class UiControls(
        val searchQuery: String,
        val dialpadInput: String,
        val isDialpadOpen: Boolean,
        val recentsFilter: RecentsFilter,
        val isLoading: Boolean
    )

    class Factory(private val container: AppContainer) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return MainViewModel(container) as T
        }
    }
}
