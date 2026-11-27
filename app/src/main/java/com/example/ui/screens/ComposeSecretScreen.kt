package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.TrioRepository
import com.example.model.MemberInbox
import com.example.model.RecipientOption
import com.example.model.TrioMember
import com.example.ui.components.GlassEnvelope3D
import com.example.ui.components.GlowingGradientButton
import com.example.ui.components.LiquidGlassCard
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
import com.example.ui.theme.StatusWarning

@Composable
fun ComposeSecretScreen(
    selectedRecipient: RecipientOption,
    body: String,
    isAnonymous: Boolean,
    senderName: String,
    moodTag: String,
    isSending: Boolean,
    allSlots: Map<String, MemberInbox?>,
    onSelectRecipient: (RecipientOption) -> Unit,
    onBodyChange: (String) -> Unit,
    onAppendEmoji: (String) -> Unit,
    onAnonymousChange: (Boolean) -> Unit,
    onSenderNameChange: (String) -> Unit,
    onMoodTagChange: (String) -> Unit,
    onSendClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val quickEmojis = remember { listOf("💌", "💜", "✨", "🌸", "😂", "🥺", "🔥", "🫶", "😭", "💀") }
    val waxStamps = remember { listOf("💌", "💜", "✨", "🌸", "🔥", "🫶") }

    val charCount = body.length
    val maxChars = TrioRepository.MAX_BODY_LENGTH
    val counterColor = when {
        charCount >= maxChars -> StatusDanger
        charCount >= maxChars - 50 -> StatusWarning
        else -> InkMuted
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(start = 18.dp, end = 18.dp, top = 12.dp, bottom = 116.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 600.dp)
                .fillMaxWidth(),
        ) {
            Text(
                text = "Send a Secret Message 💌",
                style = MaterialTheme.typography.headlineMedium,
                color = InkPure,
            )
            Text(
                text = "Seal your note inside a 3D glass envelope.",
                style = MaterialTheme.typography.bodyMedium,
                color = InkMuted,
            )
        }

        // Live 3D Glass Envelope Preview
        Box(
            modifier = Modifier
                .widthIn(max = 600.dp)
                .fillMaxWidth(),
        ) {
            GlassEnvelope3D(
                isOpen = false,
                accentColor = selectedRecipient.primaryColor,
                secondaryColor = selectedRecipient.secondaryColor,
                stampEmoji = moodTag,
                modifier = Modifier.height(210.dp),
            )
        }

        // Step 1: Choose Recipient
        LiquidGlassCard(
            modifier = Modifier
                .widthIn(max = 600.dp)
                .fillMaxWidth(),
            accentColor = selectedRecipient.primaryColor,
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    text = "1. Choose Recipient",
                    style = MaterialTheme.typography.titleMedium,
                    color = InkPure,
                )

                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        RecipientChipCard(
                            option = RecipientOption.MAHIR,
                            member = TrioMember.MAHIR,
                            selected = selectedRecipient == RecipientOption.MAHIR,
                            isReady = allSlots[RecipientOption.MAHIR.id] != null,
                            onClick = { onSelectRecipient(RecipientOption.MAHIR) },
                            modifier = Modifier.weight(1f),
                        )
                        RecipientChipCard(
                            option = RecipientOption.SHISNA,
                            member = TrioMember.SHISNA,
                            selected = selectedRecipient == RecipientOption.SHISNA,
                            isReady = allSlots[RecipientOption.SHISNA.id] != null,
                            onClick = { onSelectRecipient(RecipientOption.SHISNA) },
                            modifier = Modifier.weight(1f),
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        RecipientChipCard(
                            option = RecipientOption.FIDHA,
                            member = TrioMember.FIDHA,
                            selected = selectedRecipient == RecipientOption.FIDHA,
                            isReady = allSlots[RecipientOption.FIDHA.id] != null,
                            onClick = { onSelectRecipient(RecipientOption.FIDHA) },
                            modifier = Modifier.weight(1f),
                        )
                        RecipientChipCard(
                            option = RecipientOption.EVERYONE,
                            member = null,
                            selected = selectedRecipient == RecipientOption.EVERYONE,
                            isReady = allSlots.values.any { it != null },
                            onClick = { onSelectRecipient(RecipientOption.EVERYONE) },
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
        }

        // Step 2: Sender Identity
        LiquidGlassCard(
            modifier = Modifier
                .widthIn(max = 600.dp)
                .fillMaxWidth(),
            accentColor = ElectricViolet,
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    text = "2. Sender Identity",
                    style = MaterialTheme.typography.titleMedium,
                    color = InkPure,
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    IdentityToggleCard(
                        title = "Send Anonymously",
                        subtitle = "Hide my name",
                        icon = Icons.Rounded.VisibilityOff,
                        selected = isAnonymous,
                        accent = NeonOrchid,
                        onClick = { onAnonymousChange(true) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("identity_anonymous_toggle"),
                    )
                    IdentityToggleCard(
                        title = "With My Name",
                        subtitle = "Sign the note",
                        icon = Icons.Rounded.Badge,
                        selected = !isAnonymous,
                        accent = ElectricViolet,
                        onClick = { onAnonymousChange(false) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("identity_named_toggle"),
                    )
                }

                AnimatedVisibility(visible = !isAnonymous) {
                    OutlinedTextField(
                        value = senderName,
                        onValueChange = onSenderNameChange,
                        label = { Text("Your name or nickname") },
                        singleLine = true,
                        shape = RoundedCornerShape(18.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = RoseQuartzGlow,
                            unfocusedBorderColor = GlassBorderLight,
                            focusedTextColor = InkPure,
                            unfocusedTextColor = InkPure,
                            focusedLabelColor = RoseQuartzGlow,
                            unfocusedLabelColor = InkMuted,
                            cursorColor = NeonOrchid,
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("sender_name_input"),
                    )
                }
            }
        }

        // Step 3: Write Secret Message + Emoji Bar + Character Counter
        LiquidGlassCard(
            modifier = Modifier
                .widthIn(max = 600.dp)
                .fillMaxWidth(),
            accentColor = NeonOrchid,
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "3. Write Your Secret",
                        style = MaterialTheme.typography.titleMedium,
                        color = InkPure,
                    )
                    Text(
                        text = "$charCount / $maxChars",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = counterColor,
                        modifier = Modifier.testTag("character_counter_text"),
                    )
                }

                // Seal Stamp Selector
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                ) {
                    Text(
                        text = "Seal:",
                        style = MaterialTheme.typography.labelMedium,
                        color = InkMuted,
                    )
                    waxStamps.forEach { stamp ->
                        val active = moodTag == stamp
                        Surface(
                            onClick = { onMoodTagChange(stamp) },
                            shape = CircleShape,
                            color = if (active) NeonOrchid.copy(alpha = 0.34f) else Color.White.copy(alpha = 0.06f),
                            border = BorderStroke(
                                1.dp,
                                if (active) RoseQuartzGlow else GlassBorderDim
                            ),
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("seal_stamp_$stamp"),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(text = stamp, fontSize = 18.sp)
                            }
                        }
                    }
                }

                // Large Multiline Message Input
                OutlinedTextField(
                    value = body,
                    onValueChange = onBodyChange,
                    placeholder = {
                        Text(
                            text = "Pour out a confession, an inside joke, or something sweet for ${selectedRecipient.label}... ✨",
                            color = InkSubtle,
                        )
                    },
                    minLines = 5,
                    maxLines = 9,
                    shape = RoundedCornerShape(20.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = NeonOrchid,
                        unfocusedBorderColor = GlassBorderLight,
                        focusedContainerColor = MidnightViolet.copy(alpha = 0.45f),
                        unfocusedContainerColor = MidnightViolet.copy(alpha = 0.3f),
                        focusedTextColor = InkPure,
                        unfocusedTextColor = InkPure,
                        cursorColor = NeonOrchid,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("secret_message_input"),
                )

                // Quick Emoji Picker Strip
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    quickEmojis.forEach { emoji ->
                        Surface(
                            onClick = { onAppendEmoji(emoji) },
                            shape = RoundedCornerShape(12.dp),
                            color = Color.White.copy(alpha = 0.08f),
                            border = BorderStroke(1.dp, GlassBorderDim),
                            modifier = Modifier.size(48.dp),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(text = emoji, fontSize = 18.sp)
                            }
                        }
                    }
                }
            }
        }

        GlowingGradientButton(
            text = if (isSending) "Sealing Glass Envelope..." else "Send Secret Message 💌",
            enabled = !isSending && body.trim().isNotEmpty(),
            onClick = onSendClick,
            gradientColors = listOf(selectedRecipient.primaryColor, NeonOrchid),
            modifier = Modifier
                .widthIn(max = 600.dp)
                .fillMaxWidth()
                .testTag("submit_secret_message_button"),
            leadingContent = if (isSending) {
                {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        color = InkPure,
                        strokeWidth = 2.dp,
                    )
                }
            } else {
                {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Send,
                        contentDescription = null,
                        tint = InkPure,
                        modifier = Modifier.size(19.dp),
                    )
                }
            },
        )
    }
}

@Composable
private fun RecipientChipCard(
    option: RecipientOption,
    member: TrioMember?,
    selected: Boolean,
    isReady: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(18.dp)
    val bgColor = if (selected) option.primaryColor.copy(alpha = 0.26f) else Color.White.copy(alpha = 0.05f)
    val borderColor = if (selected) option.primaryColor else GlassBorderDim

    Box(
        modifier = modifier
            .heightIn(min = 68.dp)
            .clip(shape)
            .background(bgColor)
            .border(1.5.dp, borderColor, shape)
            .clickable(
                interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() },
                indication = ripple(color = option.primaryColor),
                onClick = onClick,
            )
            .padding(10.dp)
            .testTag("recipient_option_${option.id}"),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth(),
        ) {
            if (member != null) {
                Image(
                    painter = painterResource(id = member.avatarRes),
                    contentDescription = option.label,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .border(1.dp, option.primaryColor, CircleShape),
                )
            } else {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(Brush.linearGradient(listOf(NeonOrchid, ElectricViolet))),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Groups,
                        contentDescription = "Everyone in TRIO",
                        tint = InkPure,
                        modifier = Modifier.size(22.dp),
                    )
                }
            }
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = option.label,
                    style = MaterialTheme.typography.titleMedium,
                    color = InkPure,
                )
                Text(
                    text = if (option == RecipientOption.EVERYONE) {
                        "All 3 inboxes"
                    } else if (isReady) {
                        "Inbox ready"
                    } else {
                        "Delivers on claim"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = if (isReady) StatusSuccess else InkMuted,
                )
            }
            if (selected) {
                Icon(
                    imageVector = Icons.Rounded.CheckCircle,
                    contentDescription = "Selected",
                    tint = option.primaryColor,
                    modifier = Modifier.size(18.dp),
                )
            }
        }
    }
}

@Composable
private fun IdentityToggleCard(
    title: String,
    subtitle: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    selected: Boolean,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(18.dp)
    Box(
        modifier = modifier
            .heightIn(min = 66.dp)
            .clip(shape)
            .background(if (selected) accent.copy(alpha = 0.24f) else Color.White.copy(alpha = 0.05f))
            .border(1.5.dp, if (selected) accent else GlassBorderDim, shape)
            .clickable(
                interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() },
                indication = ripple(color = accent),
                onClick = onClick,
            )
            .padding(12.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected) SoftLavender else InkMuted,
                modifier = Modifier.size(20.dp),
            )
            Spacer(Modifier.width(10.dp))
            Column {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelLarge,
                    color = InkPure,
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = InkMuted,
                )
            }
        }
    }
}
