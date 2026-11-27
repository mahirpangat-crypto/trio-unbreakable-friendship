package com.example.model

import androidx.annotation.DrawableRes
import androidx.annotation.Keep
import androidx.compose.ui.graphics.Color
import com.example.R
import com.example.ui.theme.ElectricViolet
import com.example.ui.theme.FidhaAccent
import com.example.ui.theme.FidhaSecondary
import com.example.ui.theme.MahirAccent
import com.example.ui.theme.MahirSecondary
import com.example.ui.theme.NeonOrchid
import com.example.ui.theme.ShisnaAccent
import com.example.ui.theme.ShisnaSecondary
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class TrioMember(
    val id: String,
    val displayName: String,
    val roleTagline: String,
    val bioBlurb: String,
    val vibeEmoji: String,
    val primaryColor: Color,
    val secondaryColor: Color,
    @param:DrawableRes val avatarRes: Int,
) {
    MAHIR(
        id = "mahir",
        displayName = "Mahir",
        roleTagline = "Midnight Strategist",
        bioBlurb = "Keeper of inside jokes & late-night playlists",
        vibeEmoji = "🎧",
        primaryColor = MahirAccent,
        secondaryColor = MahirSecondary,
        avatarRes = R.drawable.img_avatar_mahir,
    ),
    SHISNA(
        id = "shisna",
        displayName = "Shisna",
        roleTagline = "Heart & Spark",
        bioBlurb = "Collector of memories, chaos & starlight vibes",
        vibeEmoji = "🦋",
        primaryColor = ShisnaAccent,
        secondaryColor = ShisnaSecondary,
        avatarRes = R.drawable.img_avatar_shisna,
    ),
    FIDHA(
        id = "fidha",
        displayName = "Fidha",
        roleTagline = "Moonlit Dreamer",
        bioBlurb = "Voice of reason, comfort & spontaneous plans",
        vibeEmoji = "🌙",
        primaryColor = FidhaAccent,
        secondaryColor = FidhaSecondary,
        avatarRes = R.drawable.img_avatar_fidha,
    );

    companion object {
        fun fromId(raw: String?): TrioMember? = entries.firstOrNull { it.id == raw }
    }
}

enum class RecipientOption(
    val id: String,
    val label: String,
    val subtitle: String,
    val primaryColor: Color,
    val secondaryColor: Color,
) {
    MAHIR(
        id = "mahir",
        label = "Mahir",
        subtitle = "Private to Mahir",
        primaryColor = MahirAccent,
        secondaryColor = MahirSecondary,
    ),
    SHISNA(
        id = "shisna",
        label = "Shisna",
        subtitle = "Private to Shisna",
        primaryColor = ShisnaAccent,
        secondaryColor = ShisnaSecondary,
    ),
    FIDHA(
        id = "fidha",
        label = "Fidha",
        subtitle = "Private to Fidha",
        primaryColor = FidhaAccent,
        secondaryColor = FidhaSecondary,
    ),
    EVERYONE(
        id = "everyone",
        label = "Everyone",
        subtitle = "Shared to all 3 TRIO inboxes",
        primaryColor = NeonOrchid,
        secondaryColor = ElectricViolet,
    );

    companion object {
        fun fromId(raw: String?): RecipientOption =
            entries.firstOrNull { it.id == raw } ?: EVERYONE
    }
}

enum class ReportReason(val id: String, val label: String) {
    HARASSMENT("harassment", "Harassment or bullying"),
    SPAM("spam", "Spam or unwanted noise"),
    INAPPROPRIATE("inappropriate", "Inappropriate content"),
    OTHER("other", "Other concern"),
}

@Keep
@IgnoreExtraProperties
data class MemberInbox(
    @DocumentId val id: String = "",
    val memberId: String = "",
    val displayName: String = "",
    val ownerUid: String = "",
    val ownerDisplayName: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class SecretMessage(
    @DocumentId val id: String = "",
    val senderUid: String = "",
    val senderDisplayName: String = "Anonymous",
    val anonymous: Boolean = true,
    val recipientId: String = "everyone",
    val body: String = "",
    val moodTag: String? = null,
    val recipientOwnerUids: List<String> = emptyList(),
    val pendingTargetIds: List<String> = emptyList(),
    val readByUids: List<String> = emptyList(),
    val deletedByUids: List<String> = emptyList(),
    val reportedByUids: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    fun isReadBy(uid: String): Boolean = readByUids.contains(uid)
    fun isDeletedBy(uid: String): Boolean = deletedByUids.contains(uid)
    fun isReportedBy(uid: String): Boolean = reportedByUids.contains(uid)
    fun recipientOption(): RecipientOption = RecipientOption.fromId(recipientId)
}

@Keep
@IgnoreExtraProperties
data class MessageReport(
    @DocumentId val id: String = "",
    val messageId: String = "",
    val reporterUid: String = "",
    val recipientId: String = "",
    val reason: String = "other",
    val details: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
)

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}
