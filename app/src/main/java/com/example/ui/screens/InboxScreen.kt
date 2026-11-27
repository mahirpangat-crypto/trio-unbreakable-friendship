package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.MarkEmailRead
import androidx.compose.material.icons.rounded.MarkEmailUnread
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.MemberInbox
import com.example.model.RecipientOption
import com.example.model.ReportReason
import com.example.model.SecretMessage
import com.example.model.TrioMember
import com.example.model.UiState
import com.example.ui.components.GlowingGradientButton
import com.example.ui.components.LiquidGlassCard
import com.example.ui.theme.DeepAmethyst
import com.example.ui.theme.ElectricViolet
import com.example.ui.theme.GlassBorderDim
import com.example.ui.theme.GlassBorderLight
import com.example.ui.theme.InkMuted
import com.example.ui.theme.InkPure
import com.example.ui.theme.InkSubtle
import com.example.ui.theme.MidnightViolet
import com.example.ui.theme.NeonOrchid
import com.example.ui.theme.RoseQuartzGlow
import com.example.ui.theme.SoftLavender
import com.example.ui.theme.StatusDanger
import com.example.ui.theme.StatusSuccess
import com.example.viewmodel.InboxFilter
import java.text.SimpleDateFormat
import java.util.Locale

@Composable
fun InboxScreen(
    currentUserId: String,
    selectedMember: TrioMember,
    inboxFilter: InboxFilter,
    allSlots: Map<String, MemberInbox?>,
    messagesState: UiState<List<SecretMessage>>,
    isMutatingInbox: Boolean,
    hasNotificationPermission: Boolean,
    onRequestNotificationPermission: () -> Unit,
    onSelectMember: (TrioMember) -> Unit,
    onSelectFilter: (InboxFilter) -> Unit,
    onClaimInbox: (TrioMember) -> Unit,
    onReleaseInbox: (TrioMember) -> Unit,
    onOpenEnvelope: (SecretMessage) -> Unit,
    onToggleRead: (SecretMessage, Boolean) -> Unit,
    onRequestDelete: (SecretMessage) -> Unit,
    onRequestReport: (SecretMessage) -> Unit,
    onComposeForMember: (RecipientOption) -> Unit,
    modifier: Modifier = Modifier,
) {
    val activeSlot = allSlots[selectedMember.id]
    val isOwnedByMe = activeSlot?.ownerUid == currentUserId
    val isUnclaimed = activeSlot == null

    val allMessages = (messagesState as? UiState.Success)?.data.orEmpty()
    val memberMessages = remember(allMessages, selectedMember, isOwnedByMe) {
        if (!isOwnedByMe) emptyList()
        else allMessages.filter {
            it.recipientId == selectedMember.id || it.recipientId == RecipientOption.EVERYONE.id
        }
    }
    val filteredMessages = remember(memberMessages, inboxFilter, currentUserId) {
        when (inboxFilter) {
            InboxFilter.ALL -> memberMessages
            InboxFilter.UNREAD -> memberMessages.filter { !it.isReadBy(currentUserId) }
            InboxFilter.EVERYONE -> memberMessages.filter { it.recipientId == RecipientOption.EVERYONE.id }
        }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 12.dp, bottom = 116.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        // Header
        item {
            Column(
                modifier = Modifier
                    .widthIn(max = 600.dp)
                    .fillMaxWidth(),
            ) {
                Text(
                    text = "Private Inboxes 🔒",
                    style = MaterialTheme.typography.headlineMedium,
                    color = InkPure,
                )
                Text(
                    text = "Only the verified TRIO member can unlock and read private notes.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = InkMuted,
                )
            }
        }

        // Member Selector Tabs with Unread Counts
        item {
            Row(
                modifier = Modifier
                    .widthIn(max = 600.dp)
                    .fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                TrioMember.entries.forEach { member ->
                    val slot = allSlots[member.id]
                    val owned = slot?.ownerUid == currentUserId
                    val unread = if (owned) {
                        allMessages.count {
                            !it.isReadBy(currentUserId) &&
                                (it.recipientId == member.id || it.recipientId == RecipientOption.EVERYONE.id)
                        }
                    } else 0
                    val isSelected = selectedMember == member

                    MemberInboxTab(
                        member = member,
                        selected = isSelected,
                        ownedByMe = owned,
                        isLockedByOther = slot != null && !owned,
                        unreadCount = unread,
                        onClick = { onSelectMember(member) },
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }

        // Owned vs Unclaimed vs Locked State
        if (!isOwnedByMe) {
            item {
                LiquidGlassCard(
                    modifier = Modifier
                        .widthIn(max = 600.dp)
                        .fillMaxWidth(),
                    accentColor = selectedMember.primaryColor,
                    elevated = true,
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        Image(
                            painter = painterResource(id = selectedMember.avatarRes),
                            contentDescription = selectedMember.displayName,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(82.dp)
                                .clip(CircleShape)
                                .border(2.dp, selectedMember.primaryColor, CircleShape),
                        )

                        if (isUnclaimed) {
                            Text(
                                text = "Claim ${selectedMember.displayName}'s Inbox",
                                style = MaterialTheme.typography.headlineSmall,
                                color = InkPure,
                                textAlign = TextAlign.Center,
                            )
                            Text(
                                text = "Are you ${selectedMember.displayName}? Link your Google account to unlock private messages & Everyone drops sent to ${selectedMember.displayName}.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = InkMuted,
                                textAlign = TextAlign.Center,
                            )
                            GlowingGradientButton(
                                text = if (isMutatingInbox) "Unlocking..." else "Unlock as ${selectedMember.displayName}",
                                enabled = !isMutatingInbox,
                                onClick = { onClaimInbox(selectedMember) },
                                gradientColors = listOf(selectedMember.primaryColor, NeonOrchid),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("claim_inbox_button_${selectedMember.id}"),
                                leadingContent = {
                                    Icon(
                                        imageVector = Icons.Rounded.LockOpen,
                                        contentDescription = null,
                                        tint = InkPure,
                                        modifier = Modifier.size(18.dp),
                                    )
                                },
                            )
                        } else {
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .background(selectedMember.primaryColor.copy(alpha = 0.2f)),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Lock,
                                    contentDescription = "Locked inbox",
                                    tint = selectedMember.primaryColor,
                                )
                            }
                            Text(
                                text = "${selectedMember.displayName}'s Private Vault",
                                style = MaterialTheme.typography.headlineSmall,
                                color = InkPure,
                                textAlign = TextAlign.Center,
                            )
                            Text(
                                text = "Protected by ${activeSlot?.ownerDisplayName ?: selectedMember.displayName}'s Google authentication. Private messages here cannot be read by anyone else.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = InkMuted,
                                textAlign = TextAlign.Center,
                            )
                            GlowingGradientButton(
                                text = "Send ${selectedMember.displayName} a Secret 💌",
                                onClick = { onComposeForMember(RecipientOption.fromId(selectedMember.id)) },
                                gradientColors = listOf(selectedMember.primaryColor, ElectricViolet),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("send_to_locked_member_button"),
                            )
                        }
                    }
                }
            }
        } else {
            // Owned Inbox Toolbar + Notification Prompt + Filter Chips
            item {
                LiquidGlassCard(
                    modifier = Modifier
                        .widthIn(max = 600.dp)
                        .fillMaxWidth(),
                    accentColor = selectedMember.primaryColor,
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Image(
                                    painter = painterResource(id = selectedMember.avatarRes),
                                    contentDescription = selectedMember.displayName,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(CircleShape)
                                        .border(1.dp, selectedMember.primaryColor, CircleShape),
                                )
                                Spacer(Modifier.width(10.dp))
                                Column {
                                    Text(
                                        text = "${selectedMember.displayName}'s Inbox",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = InkPure,
                                    )
                                    Text(
                                        text = "${memberMessages.count { !it.isReadBy(currentUserId) }} unread • ${memberMessages.size} total",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = StatusSuccess,
                                    )
                                }
                            }

                            TextButton(
                                onClick = { onReleaseInbox(selectedMember) },
                                enabled = !isMutatingInbox,
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("release_inbox_button_${selectedMember.id}"),
                            ) {
                                Text(
                                    text = "Release Slot",
                                    color = InkMuted,
                                    style = MaterialTheme.typography.labelMedium,
                                )
                            }
                        }

                        if (!hasNotificationPermission) {
                            Surface(
                                onClick = onRequestNotificationPermission,
                                shape = RoundedCornerShape(14.dp),
                                color = ElectricViolet.copy(alpha = 0.18f),
                                border = BorderStroke(1.dp, ElectricViolet.copy(alpha = 0.5f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .testTag("inbox_enable_notifications_banner"),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.NotificationsActive,
                                        contentDescription = null,
                                        tint = SoftLavender,
                                        modifier = Modifier.size(18.dp),
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        text = "Tap to enable push alerts for new secrets",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = InkPure,
                                    )
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            InboxFilter.entries.forEach { filter ->
                                FilterChip(
                                    selected = inboxFilter == filter,
                                    onClick = { onSelectFilter(filter) },
                                    label = { Text(filter.label) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = selectedMember.primaryColor.copy(alpha = 0.28f),
                                        selectedLabelColor = InkPure,
                                        labelColor = InkMuted,
                                    ),
                                    border = FilterChipDefaults.filterChipBorder(
                                        enabled = true,
                                        selected = inboxFilter == filter,
                                        borderColor = GlassBorderDim,
                                        selectedBorderColor = selectedMember.primaryColor,
                                    ),
                                    modifier = Modifier.heightIn(min = 40.dp),
                                )
                            }
                        }
                    }
                }
            }

            // Messages Stream State
            when (messagesState) {
                is UiState.Loading -> {
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 40.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            CircularProgressIndicator(color = NeonOrchid)
                        }
                    }
                }

                is UiState.Error -> {
                    item {
                        LiquidGlassCard(
                            modifier = Modifier
                                .widthIn(max = 600.dp)
                                .fillMaxWidth(),
                            accentColor = StatusDanger,
                        ) {
                            Text(
                                text = messagesState.message,
                                style = MaterialTheme.typography.bodyMedium,
                                color = StatusDanger,
                            )
                        }
                    }
                }

                is UiState.Success -> {
                    if (filteredMessages.isEmpty()) {
                        item {
                            LiquidGlassCard(
                                modifier = Modifier
                                    .widthIn(max = 600.dp)
                                    .fillMaxWidth(),
                                accentColor = selectedMember.primaryColor,
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 18.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.AutoAwesome,
                                        contentDescription = null,
                                        tint = RoseQuartzGlow,
                                        modifier = Modifier.size(34.dp),
                                    )
                                    Text(
                                        text = "No secrets here yet ✨",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = InkPure,
                                    )
                                    Text(
                                        text = "When friends send notes to ${selectedMember.displayName} or Everyone, sealed 3D glass envelopes will appear here live.",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = InkMuted,
                                        textAlign = TextAlign.Center,
                                    )
                                }
                            }
                        }
                    } else {
                        items(filteredMessages, key = { it.id }) { msg ->
                            SecretEnvelopeListCard(
                                message = msg,
                                currentUserId = currentUserId,
                                accentColor = selectedMember.primaryColor,
                                onOpen = { onOpenEnvelope(msg) },
                                onToggleRead = { onToggleRead(msg, !msg.isReadBy(currentUserId)) },
                                onDelete = { onRequestDelete(msg) },
                                onReport = { onRequestReport(msg) },
                                modifier = Modifier
                                    .widthIn(max = 600.dp)
                                    .fillMaxWidth(),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MemberInboxTab(
    member: TrioMember,
    selected: Boolean,
    ownedByMe: Boolean,
    isLockedByOther: Boolean,
    unreadCount: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(18.dp)
    Box(
        modifier = modifier
            .heightIn(min = 58.dp)
            .clip(shape)
            .background(
                if (selected) member.primaryColor.copy(alpha = 0.28f)
                else Color.White.copy(alpha = 0.06f)
            )
            .border(
                width = if (selected) 1.5.dp else 1.dp,
                color = if (selected) member.primaryColor else GlassBorderDim,
                shape = shape,
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 10.dp)
            .testTag("inbox_member_tab_${member.id}"),
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = member.displayName,
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = InkPure,
                )
                if (isLockedByOther) {
                    Spacer(Modifier.width(4.dp))
                    Icon(
                        imageVector = Icons.Rounded.Lock,
                        contentDescription = "Locked",
                        tint = InkMuted,
                        modifier = Modifier.size(12.dp),
                    )
                }
            }
            Spacer(Modifier.height(3.dp))
            if (ownedByMe && unreadCount > 0) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = NeonOrchid,
                ) {
                    Text(
                        text = "$unreadCount unread",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = InkPure,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 1.dp),
                    )
                }
            } else {
                Text(
                    text = if (ownedByMe) "Yours" else if (isLockedByOther) "Private" else "Claim",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (ownedByMe) StatusSuccess else InkMuted,
                )
            }
        }
    }
}

@Composable
private fun SecretEnvelopeListCard(
    message: SecretMessage,
    currentUserId: String,
    accentColor: Color,
    onOpen: () -> Unit,
    onToggleRead: () -> Unit,
    onDelete: () -> Unit,
    onReport: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val isRead = message.isReadBy(currentUserId)
    val isEveryone = message.recipientId == RecipientOption.EVERYONE.id
    val timeLabel = remember(message.createdAt) {
        val date = message.createdAt?.toDate()
        if (date != null) SimpleDateFormat("MMM d, h:mm a", Locale.getDefault()).format(date) else "Just now"
    }

    LiquidGlassCard(
        modifier = modifier.testTag("secret_message_card_${message.id}"),
        accentColor = if (isRead) GlassBorderLight else NeonOrchid,
        elevated = !isRead,
        onClick = onOpen,
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(
                                Brush.linearGradient(
                                    if (!isRead) listOf(NeonOrchid, accentColor)
                                    else listOf(Color.White.copy(alpha = 0.14f), Color.White.copy(alpha = 0.06f))
                                )
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(text = message.moodTag ?: "💌", fontSize = 20.sp)
                    }

                    Column {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Text(
                                text = if (message.anonymous) "Anonymous Secret" else message.senderDisplayName,
                                style = MaterialTheme.typography.titleMedium,
                                color = InkPure,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            if (!isRead) {
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .clip(CircleShape)
                                        .background(NeonOrchid)
                                )
                            }
                        }
                        Text(
                            text = if (isEveryone) "Everyone in TRIO • $timeLabel" else timeLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isEveryone) RoseQuartzGlow else InkMuted,
                        )
                    }
                }

                if (!isRead) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = NeonOrchid.copy(alpha = 0.24f),
                        border = BorderStroke(1.dp, NeonOrchid),
                    ) {
                        Text(
                            text = "SEALED",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = RoseQuartzGlow,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                        )
                    }
                }
            }

            if (isRead) {
                Text(
                    text = message.body,
                    style = MaterialTheme.typography.bodyMedium,
                    color = InkMuted,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            } else {
                Text(
                    text = "Tap to break the 3D glass seal & reveal this secret ✨",
                    style = MaterialTheme.typography.bodyMedium,
                    color = SoftLavender,
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(
                    onClick = onToggleRead,
                    modifier = Modifier.size(48.dp),
                ) {
                    Icon(
                        imageVector = if (isRead) Icons.Rounded.MarkEmailUnread else Icons.Rounded.MarkEmailRead,
                        contentDescription = if (isRead) "Mark as unread" else "Mark as read",
                        tint = SoftLavender,
                        modifier = Modifier.size(20.dp),
                    )
                }
                IconButton(
                    onClick = onReport,
                    modifier = Modifier.size(48.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Flag,
                        contentDescription = "Report inappropriate message",
                        tint = RoseQuartzGlow,
                        modifier = Modifier.size(20.dp),
                    )
                }
                IconButton(
                    onClick = onDelete,
                    modifier = Modifier.size(48.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = "Delete message",
                        tint = StatusDanger,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
        }
    }
}

@Composable
fun DeleteMessageConfirmDialog(
    message: SecretMessage,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MidnightViolet,
        titleContentColor = InkPure,
        textContentColor = InkMuted,
        title = {
            Text(
                text = if (message.recipientId == RecipientOption.EVERYONE.id) {
                    "Remove from Your Inbox?"
                } else {
                    "Delete Secret Message?"
                }
            )
        },
        text = {
            Text(
                text = if (message.recipientId == RecipientOption.EVERYONE.id) {
                    "This hides the Everyone message from your inbox while keeping it for the other TRIO members."
                } else {
                    "This permanently deletes the secret message from your inbox."
                }
            )
        },
        confirmButton = {
            OutlinedButton(
                onClick = onConfirm,
                colors = ButtonDefaults.outlinedButtonColors(contentColor = StatusDanger),
                border = BorderStroke(1.dp, StatusDanger),
                modifier = Modifier.testTag("confirm_delete_dialog_button"),
            ) {
                Text("Delete")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = InkMuted)
            }
        },
    )
}

@Composable
fun ReportMessageDialog(
    onSubmit: (ReportReason, String) -> Unit,
    onDismiss: () -> Unit,
) {
    var selectedReason by remember { mutableStateOf(ReportReason.INAPPROPRIATE) }
    var details by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = DeepAmethyst,
        titleContentColor = InkPure,
        textContentColor = InkMuted,
        title = { Text("Report Secret Message") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Select a reason. Reporting hides this message from your inbox.",
                    style = MaterialTheme.typography.bodyMedium,
                )
                ReportReason.entries.forEach { reason ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { selectedReason = reason }
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        RadioButton(
                            selected = selectedReason == reason,
                            onClick = { selectedReason = reason },
                            colors = RadioButtonDefaults.colors(
                                selectedColor = NeonOrchid,
                                unselectedColor = InkMuted,
                            ),
                        )
                        Text(
                            text = reason.label,
                            style = MaterialTheme.typography.bodyMedium,
                            color = InkPure,
                        )
                    }
                }
                OutlinedTextField(
                    value = details,
                    onValueChange = { if (it.length <= 300) details = it },
                    label = { Text("Optional details") },
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            GlowingGradientButton(
                text = "Submit Report",
                onClick = { onSubmit(selectedReason, details) },
                modifier = Modifier.testTag("confirm_report_dialog_button"),
            )
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = InkMuted)
            }
        },
    )
}
