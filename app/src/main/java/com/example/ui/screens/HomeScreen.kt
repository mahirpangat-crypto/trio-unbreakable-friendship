package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MarkEmailUnread
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.MemberInbox
import com.example.model.RecipientOption
import com.example.model.SecretMessage
import com.example.model.TrioMember
import com.example.ui.components.GlowingGradientButton
import com.example.ui.components.LiquidGlassCard
import com.example.ui.theme.ElectricViolet
import com.example.ui.theme.GlassBorderLight
import com.example.ui.theme.InkMuted
import com.example.ui.theme.InkPure
import com.example.ui.theme.InkSubtle
import com.example.ui.theme.IridescentCyan
import com.example.ui.theme.NeonOrchid
import com.example.ui.theme.RoseQuartzGlow
import com.example.ui.theme.SoftLavender
import com.example.ui.theme.StatusSuccess
import com.example.ui.theme.VoidPlum

@Composable
fun HomeScreen(
    currentUserId: String,
    userDisplayName: String,
    allSlots: Map<String, MemberInbox?>,
    inboxMessages: List<SecretMessage>,
    hasNotificationPermission: Boolean,
    onRequestNotificationPermission: () -> Unit,
    onSendSecretClick: (RecipientOption) -> Unit,
    onOpenInboxClick: (TrioMember) -> Unit,
    onSignOutClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val totalUnread = inboxMessages.count { !it.isReadBy(currentUserId) }
    val ownedMembers = TrioMember.entries.filter { allSlots[it.id]?.ownerUid == currentUserId }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 12.dp, bottom = 112.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        // Top Header Bar
        item {
            Row(
                modifier = Modifier
                    .widthIn(max = 600.dp)
                    .fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = stringResource(R.string.trio_brand_title),
                            style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                            color = InkPure,
                        )
                        Spacer(Modifier.width(8.dp))
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = NeonOrchid.copy(alpha = 0.2f),
                            border = BorderStroke(1.dp, NeonOrchid.copy(alpha = 0.55f)),
                        ) {
                            Text(
                                text = "SECRETS",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = RoseQuartzGlow,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            )
                        }
                    }
                    Text(
                        text = "Signed in as $userDisplayName",
                        style = MaterialTheme.typography.labelMedium,
                        color = InkMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    if (!hasNotificationPermission) {
                        IconButton(
                            onClick = onRequestNotificationPermission,
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(ElectricViolet.copy(alpha = 0.22f))
                                .border(1.dp, ElectricViolet.copy(alpha = 0.5f), CircleShape)
                                .testTag("enable_notifications_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.NotificationsActive,
                                contentDescription = "Enable new message notifications",
                                tint = SoftLavender,
                            )
                        }
                    }

                    IconButton(
                        onClick = onSignOutClick,
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.08f))
                            .border(1.dp, GlassBorderLight, CircleShape)
                            .testTag("sign_out_button"),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Logout,
                            contentDescription = stringResource(R.string.sign_out),
                            tint = InkPure,
                        )
                    }
                }
            }
        }

        // TRIO Friendship Hero Card + Primary CTA
        item {
            LiquidGlassCard(
                modifier = Modifier
                    .widthIn(max = 600.dp)
                    .fillMaxWidth(),
                accentColor = NeonOrchid,
                elevated = true,
                contentPadding = PaddingValues(0.dp),
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(175.dp),
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.img_trio_hero),
                            contentDescription = stringResource(R.string.cd_trio_hero),
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize(),
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.verticalGradient(
                                        listOf(
                                            Color.Transparent,
                                            VoidPlum.copy(alpha = 0.85f),
                                        )
                                    )
                                )
                        )
                        Row(
                            modifier = Modifier
                                .align(Alignment.TopStart)
                                .padding(14.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = VoidPlum.copy(alpha = 0.65f),
                                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.3f)),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Favorite,
                                        contentDescription = null,
                                        tint = NeonOrchid,
                                        modifier = Modifier.size(14.dp),
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = "Best Friends Forever",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = InkPure,
                                    )
                                }
                            }
                        }

                        Column(
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .padding(16.dp),
                        ) {
                            Text(
                                text = "Leave a Secret Note ✨",
                                style = MaterialTheme.typography.headlineSmall,
                                color = InkPure,
                            )
                            Text(
                                text = "Confessions, hype, inside jokes & love for Mahir, Shisna & Fidha.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = InkMuted,
                            )
                        }
                    }

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        GlowingGradientButton(
                            text = stringResource(R.string.send_secret_cta),
                            onClick = { onSendSecretClick(RecipientOption.MAHIR) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("hero_send_secret_button"),
                            leadingContent = {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.Send,
                                    contentDescription = null,
                                    tint = InkPure,
                                    modifier = Modifier.size(19.dp),
                                )
                            },
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            OutlinedButton(
                                onClick = { onSendSecretClick(RecipientOption.EVERYONE) },
                                border = BorderStroke(1.dp, ElectricViolet.copy(alpha = 0.65f)),
                                shape = RoundedCornerShape(18.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("send_to_everyone_quick_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.AutoAwesome,
                                    contentDescription = null,
                                    tint = SoftLavender,
                                    modifier = Modifier.size(17.dp),
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = "Send to Everyone",
                                    color = InkPure,
                                    style = MaterialTheme.typography.labelLarge,
                                )
                            }

                            OutlinedButton(
                                onClick = {
                                    onOpenInboxClick(ownedMembers.firstOrNull() ?: TrioMember.MAHIR)
                                },
                                border = BorderStroke(1.dp, NeonOrchid.copy(alpha = 0.65f)),
                                shape = RoundedCornerShape(18.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("open_my_inbox_quick_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.MarkEmailUnread,
                                    contentDescription = null,
                                    tint = RoseQuartzGlow,
                                    modifier = Modifier.size(17.dp),
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = if (totalUnread > 0) "Inbox ($totalUnread)" else "Inboxes",
                                    color = RoseQuartzGlow,
                                    style = MaterialTheme.typography.labelLarge,
                                )
                            }
                        }
                    }
                }
            }
        }

        // Section Header: The TRIO Squad
        item {
            Row(
                modifier = Modifier
                    .widthIn(max = 600.dp)
                    .fillMaxWidth()
                    .padding(top = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column {
                    Text(
                        text = "The TRIO Squad",
                        style = MaterialTheme.typography.titleLarge,
                        color = InkPure,
                    )
                    Text(
                        text = "Tap a friend to send a secret or open their inbox",
                        style = MaterialTheme.typography.bodyMedium,
                        color = InkMuted,
                    )
                }
            }
        }

        // Member Cards: Mahir, Shisna, Fidha
        items(TrioMember.entries, key = { it.id }) { member ->
            val slot = allSlots[member.id]
            val isOwnedByMe = slot?.ownerUid == currentUserId
            val isClaimedByOther = slot != null && !isOwnedByMe
            val memberUnread = if (isOwnedByMe) {
                inboxMessages.count {
                    !it.isReadBy(currentUserId) &&
                        (it.recipientId == member.id || it.recipientId == RecipientOption.EVERYONE.id)
                }
            } else {
                0
            }

            TrioMemberShowcaseCard(
                member = member,
                isOwnedByMe = isOwnedByMe,
                isClaimedByOther = isClaimedByOther,
                ownerName = slot?.ownerDisplayName,
                unreadCount = memberUnread,
                onSendToMember = { onSendSecretClick(RecipientOption.fromId(member.id)) },
                onOpenMemberInbox = { onOpenInboxClick(member) },
                modifier = Modifier
                    .widthIn(max = 600.dp)
                    .fillMaxWidth(),
            )
        }

        // Friendship Stats & Privacy Vault Summary
        item {
            LiquidGlassCard(
                modifier = Modifier
                    .widthIn(max = 600.dp)
                    .fillMaxWidth(),
                accentColor = IridescentCyan,
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Real-Time Cloud Vault",
                            style = MaterialTheme.typography.titleMedium,
                            color = InkPure,
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = if (ownedMembers.isEmpty()) {
                                "Visit Inboxes to claim your TRIO profile (Mahir, Shisna, or Fidha) and unlock private secrets."
                            } else {
                                "Active inbox: ${ownedMembers.joinToString { it.displayName }} • $totalUnread unread secrets waiting."
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = InkMuted,
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(IridescentCyan.copy(alpha = 0.16f))
                            .border(1.dp, IridescentCyan.copy(alpha = 0.4f), CircleShape),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.VerifiedUser,
                            contentDescription = "Protected by Firebase Security Rules",
                            tint = IridescentCyan,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TrioMemberShowcaseCard(
    member: TrioMember,
    isOwnedByMe: Boolean,
    isClaimedByOther: Boolean,
    ownerName: String?,
    unreadCount: Int,
    onSendToMember: () -> Unit,
    onOpenMemberInbox: () -> Unit,
    modifier: Modifier = Modifier,
) {
    LiquidGlassCard(
        modifier = modifier.testTag("member_card_${member.id}"),
        accentColor = member.primaryColor,
        onClick = onOpenMemberInbox,
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(64.dp)
                        .clip(RoundedCornerShape(20.dp))
                        .border(
                            width = 1.5.dp,
                            brush = Brush.linearGradient(
                                listOf(member.primaryColor, member.secondaryColor)
                            ),
                            shape = RoundedCornerShape(20.dp),
                        ),
                ) {
                    Image(
                        painter = painterResource(id = member.avatarRes),
                        contentDescription = "${member.displayName} ${stringResource(R.string.cd_member_avatar)}",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                }

                Spacer(Modifier.width(14.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = "${member.displayName} ${member.vibeEmoji}",
                            style = MaterialTheme.typography.titleLarge,
                            color = InkPure,
                        )
                        if (unreadCount > 0) {
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = NeonOrchid,
                            ) {
                                Text(
                                    text = "$unreadCount new",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = InkPure,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                )
                            }
                        }
                    }

                    Text(
                        text = member.roleTagline,
                        style = MaterialTheme.typography.labelLarge,
                        color = member.primaryColor,
                    )
                    Text(
                        text = member.bioBlurb,
                        style = MaterialTheme.typography.bodyMedium,
                        color = InkMuted,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    val statusColor = when {
                        isOwnedByMe -> StatusSuccess
                        isClaimedByOther -> SoftLavender
                        else -> InkSubtle
                    }
                    Icon(
                        imageVector = if (isClaimedByOther) Icons.Rounded.Lock else Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = statusColor,
                        modifier = Modifier.size(15.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = when {
                            isOwnedByMe -> "Your Inbox Active"
                            isClaimedByOther -> "Owned by ${ownerName ?: member.displayName}"
                            else -> "Inbox Open to Claim"
                        },
                        style = MaterialTheme.typography.labelMedium,
                        color = statusColor,
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Surface(
                        onClick = onOpenMemberInbox,
                        shape = RoundedCornerShape(14.dp),
                        color = Color.White.copy(alpha = 0.08f),
                        border = BorderStroke(1.dp, GlassBorderLight),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("member_inbox_btn_${member.id}"),
                    ) {
                        Box(
                            modifier = Modifier.padding(horizontal = 14.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = if (isOwnedByMe) "Open Inbox" else "Inbox",
                                style = MaterialTheme.typography.labelLarge,
                                color = InkPure,
                            )
                        }
                    }

                    Surface(
                        onClick = onSendToMember,
                        shape = RoundedCornerShape(14.dp),
                        color = member.primaryColor.copy(alpha = 0.28f),
                        border = BorderStroke(1.dp, member.primaryColor.copy(alpha = 0.75f)),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("member_send_btn_${member.id}"),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "Secret",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = InkPure,
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(text = "💌", fontSize = 13.sp)
                        }
                    }
                }
            }
        }
    }
}
