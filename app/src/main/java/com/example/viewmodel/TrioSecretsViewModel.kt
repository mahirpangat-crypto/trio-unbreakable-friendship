package com.example.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.TrioRepository
import com.example.model.MemberInbox
import com.example.model.RecipientOption
import com.example.model.ReportReason
import com.example.model.SecretMessage
import com.example.model.TrioMember
import com.example.model.UiState
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class InboxFilter(val label: String) {
    ALL("All"),
    UNREAD("Unread"),
    EVERYONE("Everyone"),
}

data class InAppSecretBanner(
    val messageId: String,
    val title: String,
    val subtitle: String,
    val targetMember: TrioMember,
)

class TrioSecretsViewModel(
    private val repository: TrioRepository,
    val currentUserId: String,
    val defaultSenderName: String,
) : ViewModel() {

    private val seenMessageIds = mutableSetOf<String>()
    private var initialSnapshotLoaded = false

    private val _newMessageEvents = MutableSharedFlow<SecretMessage>(extraBufferCapacity = 8)
    val newMessageEvents = _newMessageEvents.asSharedFlow()

    private val _inAppBanner = MutableStateFlow<InAppSecretBanner?>(null)
    val inAppBanner: StateFlow<InAppSecretBanner?> = _inAppBanner.asStateFlow()

    val claimedInboxes: StateFlow<List<MemberInbox>> = repository.observeMyClaimedInboxes(currentUserId)
        .onEach { list ->
            val firstOwned = list.firstOrNull()?.let { TrioMember.fromId(it.memberId) }
            if (firstOwned != null && !_hasUserSelectedMember.value) {
                _selectedInboxMember.value = firstOwned
            }
            refreshAllInboxSlots()
        }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            Log.w(TAG, "Error observing claimed inboxes", firestoreError ?: error)
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = emptyList()
        )

    val inboxMessagesState: StateFlow<UiState<List<SecretMessage>>> = repository
        .observeIncomingMessages(currentUserId)
        .onEach { messages ->
            if (!initialSnapshotLoaded) {
                seenMessageIds.addAll(messages.map { it.id })
                initialSnapshotLoaded = true
            } else {
                val newlyArrivedUnread = messages.filter {
                    it.id.isNotBlank() &&
                        !seenMessageIds.contains(it.id) &&
                        !it.isReadBy(currentUserId)
                }
                seenMessageIds.addAll(messages.map { it.id })
                newlyArrivedUnread.firstOrNull()?.let { latest ->
                    _newMessageEvents.tryEmit(latest)
                    val targetMember = TrioMember.fromId(latest.recipientId) ?: _selectedInboxMember.value
                    val recipientTitle = when (latest.recipientOption()) {
                        RecipientOption.EVERYONE -> "New Everyone Secret ✨"
                        else -> "New Secret for ${latest.recipientOption().label} 💌"
                    }
                    val subtitle = if (latest.anonymous) {
                        "From Anonymous • Tap to open envelope"
                    } else {
                        "From ${latest.senderDisplayName} • Tap to open envelope"
                    }
                    _inAppBanner.value = InAppSecretBanner(
                        messageId = latest.id,
                        title = recipientTitle,
                        subtitle = subtitle,
                        targetMember = targetMember,
                    )
                }
            }
        }
        .map<List<SecretMessage>, UiState<List<SecretMessage>>> { UiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w(TAG, "Error observing incoming messages", rootError)
            emit(UiState.Error(rootError.message ?: "Failed to load secret messages"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading
        )

    private val _allInboxSlots = MutableStateFlow<Map<String, MemberInbox?>>(emptyMap())
    val allInboxSlots: StateFlow<Map<String, MemberInbox?>> = _allInboxSlots.asStateFlow()

    private val _hasUserSelectedMember = MutableStateFlow(false)
    private val _selectedInboxMember = MutableStateFlow(TrioMember.MAHIR)
    val selectedInboxMember: StateFlow<TrioMember> = _selectedInboxMember.asStateFlow()

    private val _inboxFilter = MutableStateFlow(InboxFilter.ALL)
    val inboxFilter: StateFlow<InboxFilter> = _inboxFilter.asStateFlow()

    // Compose Screen State
    private val _composeRecipient = MutableStateFlow(RecipientOption.MAHIR)
    val composeRecipient: StateFlow<RecipientOption> = _composeRecipient.asStateFlow()

    private val _composeBody = MutableStateFlow("")
    val composeBody: StateFlow<String> = _composeBody.asStateFlow()

    private val _composeAnonymous = MutableStateFlow(true)
    val composeAnonymous: StateFlow<Boolean> = _composeAnonymous.asStateFlow()

    private val _composeSenderName = MutableStateFlow(defaultSenderName)
    val composeSenderName: StateFlow<String> = _composeSenderName.asStateFlow()

    private val _composeMoodTag = MutableStateFlow("💌")
    val composeMoodTag: StateFlow<String> = _composeMoodTag.asStateFlow()

    private val _isSending = MutableStateFlow(false)
    val isSending: StateFlow<Boolean> = _isSending.asStateFlow()

    private val _showSentAnimation = MutableStateFlow<RecipientOption?>(null)
    val showSentAnimation: StateFlow<RecipientOption?> = _showSentAnimation.asStateFlow()

    private val _isMutatingInbox = MutableStateFlow(false)
    val isMutatingInbox: StateFlow<Boolean> = _isMutatingInbox.asStateFlow()

    private val _feedbackMessage = MutableStateFlow<String?>(null)
    val feedbackMessage: StateFlow<String?> = _feedbackMessage.asStateFlow()

    init {
        refreshAllInboxSlots()
        viewModelScope.launch {
            repository.syncPendingSentMessages(currentUserId)
        }
    }

    fun refreshAllInboxSlots() {
        viewModelScope.launch {
            repository.fetchAllMemberInboxSlots()
                .onSuccess { _allInboxSlots.value = it }
        }
    }

    fun selectInboxMember(member: TrioMember) {
        _hasUserSelectedMember.value = true
        _selectedInboxMember.value = member
    }

    fun setInboxFilter(filter: InboxFilter) {
        _inboxFilter.value = filter
    }

    fun setComposeRecipient(option: RecipientOption) {
        _composeRecipient.value = option
    }

    fun setComposeBody(text: String) {
        if (text.length <= TrioRepository.MAX_BODY_LENGTH) {
            _composeBody.value = text
        }
    }

    fun appendEmojiToBody(emoji: String) {
        val current = _composeBody.value
        if (current.length + emoji.length <= TrioRepository.MAX_BODY_LENGTH) {
            _composeBody.value = current + emoji
        }
    }

    fun setComposeAnonymous(anonymous: Boolean) {
        _composeAnonymous.value = anonymous
    }

    fun setComposeSenderName(name: String) {
        if (name.length <= 60) {
            _composeSenderName.value = name
        }
    }

    fun setComposeMoodTag(tag: String) {
        _composeMoodTag.value = tag
    }

    fun dismissSentAnimation() {
        _showSentAnimation.value = null
    }

    fun dismissBanner() {
        _inAppBanner.value = null
    }

    fun clearFeedback() {
        _feedbackMessage.value = null
    }

    fun sendSecretMessage() {
        val body = _composeBody.value.trim()
        if (body.isEmpty()) {
            _feedbackMessage.value = "Write a secret message first 💌"
            return
        }
        val recipient = _composeRecipient.value
        val anonymous = _composeAnonymous.value
        val senderName = _composeSenderName.value.trim()
        if (!anonymous && senderName.isEmpty()) {
            _feedbackMessage.value = "Enter your name or switch to Anonymous."
            return
        }

        viewModelScope.launch {
            _isSending.value = true
            val result = repository.sendSecretMessage(
                recipient = recipient,
                body = body,
                anonymous = anonymous,
                senderName = senderName,
                moodTag = _composeMoodTag.value,
            )
            _isSending.value = false
            result.onSuccess {
                _composeBody.value = ""
                _showSentAnimation.value = recipient
            }.onFailure { err ->
                _feedbackMessage.value = err.localizedMessage ?: "Could not deliver secret message."
            }
        }
    }

    fun claimInbox(member: TrioMember) {
        viewModelScope.launch {
            _isMutatingInbox.value = true
            val result = repository.claimMemberInbox(member, defaultSenderName)
            _isMutatingInbox.value = false
            result.onSuccess {
                _hasUserSelectedMember.value = true
                _selectedInboxMember.value = member
                refreshAllInboxSlots()
                _feedbackMessage.value = "${member.displayName}'s private inbox unlocked!"
            }.onFailure { err ->
                _feedbackMessage.value = err.localizedMessage ?: "Failed to unlock inbox."
            }
        }
    }

    fun releaseInbox(member: TrioMember) {
        viewModelScope.launch {
            _isMutatingInbox.value = true
            val result = repository.releaseMemberInbox(member)
            _isMutatingInbox.value = false
            result.onSuccess {
                refreshAllInboxSlots()
                _feedbackMessage.value = "${member.displayName}'s inbox slot released."
            }.onFailure { err ->
                _feedbackMessage.value = err.localizedMessage ?: "Failed to release inbox."
            }
        }
    }

    fun markMessageRead(message: SecretMessage, read: Boolean) {
        viewModelScope.launch {
            repository.markMessageRead(message, read).onFailure { err ->
                _feedbackMessage.value = err.localizedMessage ?: "Failed to update read status."
            }
        }
    }

    fun deleteMessage(message: SecretMessage, onDeleted: () -> Unit = {}) {
        viewModelScope.launch {
            repository.deleteMessageFromInbox(message).onSuccess {
                _feedbackMessage.value = "Secret message removed from inbox."
                onDeleted()
            }.onFailure { err ->
                _feedbackMessage.value = err.localizedMessage ?: "Failed to delete message."
            }
        }
    }

    fun reportMessage(
        message: SecretMessage,
        reason: ReportReason,
        details: String?,
        onReported: () -> Unit = {},
    ) {
        viewModelScope.launch {
            repository.reportMessage(message, reason, details).onSuccess {
                _feedbackMessage.value = "Report submitted. Message hidden from your inbox."
                onReported()
            }.onFailure { err ->
                _feedbackMessage.value = err.localizedMessage ?: "Failed to submit report."
            }
        }
    }

    companion object {
        private const val TAG = "TrioSecretsVM"
        private const val STOP_TIMEOUT_MILLIS = 5000L
    }
}
