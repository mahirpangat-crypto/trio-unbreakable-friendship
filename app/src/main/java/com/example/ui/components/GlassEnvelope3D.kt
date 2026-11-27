package com.example.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.MarkEmailRead
import androidx.compose.material.icons.rounded.MarkEmailUnread
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.RecipientOption
import com.example.model.SecretMessage
import com.example.ui.theme.AuroraGold
import com.example.ui.theme.DeepAmethyst
import com.example.ui.theme.ElectricViolet
import com.example.ui.theme.GlassBorderLight
import com.example.ui.theme.InkMuted
import com.example.ui.theme.InkPure
import com.example.ui.theme.InkSubtle
import com.example.ui.theme.IridescentCyan
import com.example.ui.theme.MidnightViolet
import com.example.ui.theme.NeonOrchid
import com.example.ui.theme.PlayfairDisplayFontFamily
import com.example.ui.theme.RoseQuartzGlow
import com.example.ui.theme.SoftLavender
import com.example.ui.theme.StatusDanger
import com.example.ui.theme.VoidPlum
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Locale
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private data class ParticleSpec(
    val xFraction: Float,
    val phaseOffset: Float,
    val speedMultiplier: Float,
    val sizeDp: Float,
    val isHeart: Boolean,
    val color: Color,
)

@Composable
fun FloatingHeartsAndSparkles(
    modifier: Modifier = Modifier,
    active: Boolean = true,
) {
    if (!active) return
    val particles = remember {
        listOf(
            ParticleSpec(0.12f, 0.05f, 1.0f, 18f, true, NeonOrchid),
            ParticleSpec(0.24f, 0.35f, 1.25f, 14f, false, AuroraGold),
            ParticleSpec(0.38f, 0.65f, 0.9f, 20f, true, RoseQuartzGlow),
            ParticleSpec(0.52f, 0.18f, 1.15f, 13f, false, IridescentCyan),
            ParticleSpec(0.68f, 0.50f, 1.05f, 17f, true, ElectricViolet),
            ParticleSpec(0.81f, 0.78f, 1.3f, 15f, false, SoftLavender),
            ParticleSpec(0.90f, 0.28f, 0.95f, 19f, true, NeonOrchid),
            ParticleSpec(0.18f, 0.82f, 1.1f, 12f, false, RoseQuartzGlow),
            ParticleSpec(0.60f, 0.90f, 0.85f, 16f, true, SoftLavender),
            ParticleSpec(0.45f, 0.44f, 1.2f, 14f, false, AuroraGold),
        )
    }

    val infiniteTransition = rememberInfiniteTransition(label = "hearts_sparkles")
    val masterProgress by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 4800, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "particle_progress",
    )

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        for (p in particles) {
            val t = (masterProgress * p.speedMultiplier + p.phaseOffset) % 1f
            val sway = sin(t * 2f * PI).toFloat() * 24f
            val cx = w * p.xFraction + sway
            val cy = h * (0.95f - t * 0.9f)
            val alpha = when {
                t < 0.15f -> t / 0.15f
                t > 0.75f -> (1f - t) / 0.25f
                else -> 1f
            }.coerceIn(0f, 1f) * 0.88f

            val radius = p.sizeDp.dp.toPx() * 0.5f
            if (p.isHeart) {
                val heartPath = Path().apply {
                    moveTo(cx, cy + radius * 0.85f)
                    cubicTo(
                        cx - radius * 1.4f, cy - radius * 0.15f,
                        cx - radius * 0.75f, cy - radius * 1.25f,
                        cx, cy - radius * 0.4f,
                    )
                    cubicTo(
                        cx + radius * 0.75f, cy - radius * 1.25f,
                        cx + radius * 1.4f, cy - radius * 0.15f,
                        cx, cy + radius * 0.85f,
                    )
                    close()
                }
                drawPath(path = heartPath, color = p.color.copy(alpha = alpha))
            } else {
                // 4-point star sparkle
                val starPath = Path().apply {
                    val inner = radius * 0.28f
                    for (i in 0 until 8) {
                        val r = if (i % 2 == 0) radius else inner
                        val angle = (i * PI / 4.0)
                        val px = cx + (r * cos(angle)).toFloat()
                        val py = cy + (r * sin(angle)).toFloat()
                        if (i == 0) moveTo(px, py) else lineTo(px, py)
                    }
                    close()
                }
                drawPath(path = starPath, color = p.color.copy(alpha = alpha))
            }
        }
    }
}

@Composable
fun GlassEnvelope3D(
    isOpen: Boolean,
    accentColor: Color,
    secondaryColor: Color,
    stampEmoji: String,
    modifier: Modifier = Modifier,
    letterContent: @Composable () -> Unit = {},
) {
    val density = LocalDensity.current.density
    val flapRotation by animateFloatAsState(
        targetValue = if (isOpen) -168f else 0f,
        animationSpec = spring(dampingRatio = 0.68f, stiffness = 220f),
        label = "flap_rotation_x",
    )
    val letterOffsetY by animateDpAsState(
        targetValue = if (isOpen) (-42).dp else 28.dp,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = 190f),
        label = "letter_slide_y",
    )
    val letterAlpha by animateFloatAsState(
        targetValue = if (isOpen) 1f else 0f,
        animationSpec = tween(durationMillis = 420),
        label = "letter_alpha",
    )
    val sealScale by animateFloatAsState(
        targetValue = if (isOpen) 0f else 1f,
        animationSpec = spring(dampingRatio = 0.6f),
        label = "seal_scale",
    )

    val shimmerTransition = rememberInfiniteTransition(label = "envelope_shimmer")
    val shimmerOffset by shimmerTransition.animateFloat(
        initialValue = -0.4f,
        targetValue = 1.4f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "shimmer_sweep",
    )

    Box(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 250.dp),
        contentAlignment = Alignment.Center,
    ) {
        // Back envelope interior wall
        Box(
            modifier = Modifier
                .widthIn(max = 360.dp)
                .fillMaxWidth()
                .height(210.dp)
                .shadow(26.dp, RoundedCornerShape(26.dp), ambientColor = accentColor, spotColor = secondaryColor)
                .clip(RoundedCornerShape(26.dp))
                .background(
                    Brush.linearGradient(
                        colors = listOf(
                            DeepAmethyst.copy(alpha = 0.92f),
                            MidnightViolet.copy(alpha = 0.95f),
                            accentColor.copy(alpha = 0.25f),
                        )
                    )
                )
                .border(
                    width = 1.5.dp,
                    brush = Brush.linearGradient(
                        listOf(Color.White.copy(alpha = 0.55f), accentColor.copy(alpha = 0.4f))
                    ),
                    shape = RoundedCornerShape(26.dp),
                )
        )

        // Sliding secret letter card rising from inside the 3D envelope
        Box(
            modifier = Modifier
                .widthIn(max = 330.dp)
                .fillMaxWidth(0.90f)
                .offset(y = letterOffsetY)
                .alpha(letterAlpha)
                .shadow(16.dp, RoundedCornerShape(20.dp), ambientColor = accentColor)
                .clip(RoundedCornerShape(20.dp))
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color(0xFF2B144D).copy(alpha = 0.97f),
                            Color(0xFF1A0B33).copy(alpha = 0.98f),
                        )
                    )
                )
                .border(
                    width = 1.dp,
                    brush = Brush.linearGradient(
                        listOf(Color.White.copy(alpha = 0.50f), RoseQuartzGlow.copy(alpha = 0.45f))
                    ),
                    shape = RoundedCornerShape(20.dp),
                )
                .padding(18.dp),
        ) {
            letterContent()
        }

        // Front translucent glass envelope pocket (sits in front of lower letter edge when closed)
        Canvas(
            modifier = Modifier
                .widthIn(max = 360.dp)
                .fillMaxWidth()
                .height(210.dp)
                .graphicsLayer { alpha = if (isOpen) 0.42f else 0.96f }
        ) {
            val w = size.width
            val h = size.height
            val pocketPath = Path().apply {
                moveTo(0f, h * 0.22f)
                lineTo(w * 0.5f, h * 0.58f)
                lineTo(w, h * 0.22f)
                lineTo(w, h)
                lineTo(0f, h)
                close()
            }
            drawPath(
                path = pocketPath,
                brush = Brush.linearGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.16f),
                        accentColor.copy(alpha = 0.22f),
                        secondaryColor.copy(alpha = 0.18f),
                    ),
                    start = Offset(0f, 0f),
                    end = Offset(w, h),
                ),
            )
            // Specular liquid glass sheen sweep
            drawPath(
                path = pocketPath,
                brush = Brush.linearGradient(
                    colors = listOf(
                        Color.Transparent,
                        Color.White.copy(alpha = 0.18f),
                        Color.Transparent,
                    ),
                    start = Offset(w * (shimmerOffset - 0.3f), 0f),
                    end = Offset(w * shimmerOffset, h),
                ),
            )
            drawPath(
                path = pocketPath,
                color = Color.White.copy(alpha = 0.45f),
                style = Stroke(width = 2.5f),
            )
        }

        // 3D Hinged Top Glass Flap (rotates in X around top edge)
        Box(
            modifier = Modifier
                .widthIn(max = 360.dp)
                .fillMaxWidth()
                .height(210.dp)
                .graphicsLayer {
                    transformOrigin = TransformOrigin(0.5f, 0.0f)
                    rotationX = flapRotation
                    cameraDistance = 16f * density
                }
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                val flapPath = Path().apply {
                    moveTo(0f, 0f)
                    lineTo(w, 0f)
                    lineTo(w * 0.5f, h * 0.56f)
                    close()
                }
                drawPath(
                    path = flapPath,
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            Color.White.copy(alpha = 0.28f),
                            accentColor.copy(alpha = 0.28f),
                        )
                    )
                )
                drawPath(
                    path = flapPath,
                    color = Color.White.copy(alpha = 0.55f),
                    style = Stroke(width = 2.5f),
                )
            }
        }

        // Glowing Heart Wax Seal with mood stamp
        Box(
            modifier = Modifier
                .offset(y = 10.dp)
                .graphicsLayer {
                    scaleX = sealScale
                    scaleY = sealScale
                    alpha = sealScale
                }
                .size(58.dp)
                .shadow(16.dp, CircleShape, ambientColor = NeonOrchid, spotColor = NeonOrchid)
                .clip(CircleShape)
                .background(Brush.radialGradient(listOf(RoseQuartzGlow, NeonOrchid, ElectricViolet)))
                .border(1.5.dp, Color.White.copy(alpha = 0.7f), CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Text(text = stampEmoji, fontSize = 24.sp)
        }
    }
}

@Composable
fun EnvelopeReaderModal(
    message: SecretMessage,
    currentUserId: String,
    onDismiss: () -> Unit,
    onToggleRead: (Boolean) -> Unit,
    onDelete: () -> Unit,
    onReport: () -> Unit,
) {
    BackHandler(onBack = onDismiss)

    var isOpen by remember(message.id) { mutableStateOf(false) }
    LaunchedEffect(message.id) {
        delay(240)
        isOpen = true
        if (!message.isReadBy(currentUserId)) {
            onToggleRead(true)
        }
    }

    val recipientOption = message.recipientOption()
    val isRead = message.isReadBy(currentUserId)
    val dateLabel = remember(message.createdAt) {
        val date = message.createdAt?.toDate()
        if (date != null) SimpleDateFormat("MMM d • h:mm a", Locale.getDefault()).format(date) else "Just now"
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(VoidPlum.copy(alpha = 0.86f))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = {},
            )
            .statusBarsPadding()
            .navigationBarsPadding(),
        contentAlignment = Alignment.Center,
    ) {
        // Floating hearts and sparkles background inside modal
        FloatingHeartsAndSparkles(
            modifier = Modifier.fillMaxSize(),
            active = isOpen,
        )

        Column(
            modifier = Modifier
                .widthIn(max = 520.dp)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = recipientOption.primaryColor.copy(alpha = 0.22f),
                    border = BorderStroke(1.dp, recipientOption.primaryColor.copy(alpha = 0.55f)),
                ) {
                    Text(
                        text = if (recipientOption == RecipientOption.EVERYONE) {
                            "✨ To Everyone in TRIO"
                        } else {
                            "🔒 Private to ${recipientOption.label}"
                        },
                        style = MaterialTheme.typography.labelLarge,
                        color = InkPure,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                    )
                }

                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.12f))
                        .testTag("close_envelope_modal_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Close secret message",
                        tint = InkPure,
                    )
                }
            }

            Spacer(Modifier.height(14.dp))

            Text(
                text = if (isOpen) "Secret Revealed ✨" else "Breaking Glass Seal...",
                style = MaterialTheme.typography.headlineSmall,
                color = InkPure,
                textAlign = TextAlign.Center,
            )

            Spacer(Modifier.height(26.dp))

            // 3D Glass Envelope Reveal
            GlassEnvelope3D(
                isOpen = isOpen,
                accentColor = recipientOption.primaryColor,
                secondaryColor = recipientOption.secondaryColor,
                stampEmoji = message.moodTag ?: "💌",
                modifier = Modifier
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = { isOpen = !isOpen },
                    ),
                letterContent = {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(text = message.moodTag ?: "💌", fontSize = 20.sp)
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = if (message.anonymous) "From Anonymous" else "From ${message.senderDisplayName}",
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontWeight = FontWeight.Bold,
                                        color = RoseQuartzGlow,
                                    ),
                                )
                            }
                            Text(
                                text = dateLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = InkSubtle,
                            )
                        }

                        Spacer(Modifier.height(14.dp))

                        Text(
                            text = message.body,
                            style = MaterialTheme.typography.bodyLarge.copy(
                                fontFamily = PlayfairDisplayFontFamily,
                                fontSize = 18.sp,
                                lineHeight = 27.sp,
                            ),
                            color = InkPure,
                        )

                        Spacer(Modifier.height(14.dp))

                        Text(
                            text = "Tap envelope to ${if (isOpen) "fold" else "reopen"}",
                            style = MaterialTheme.typography.labelSmall.copy(fontStyle = FontStyle.Italic),
                            color = InkSubtle,
                        )
                    }
                },
            )

            Spacer(Modifier.height(28.dp))

            // Message Management Actions
            LiquidGlassCard(
                modifier = Modifier.fillMaxWidth(),
                accentColor = recipientOption.primaryColor,
                shape = RoundedCornerShape(24.dp),
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(
                        text = "Message Controls",
                        style = MaterialTheme.typography.labelLarge,
                        color = InkMuted,
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        OutlinedButton(
                            onClick = { onToggleRead(!isRead) },
                            border = BorderStroke(1.dp, GlassBorderLight),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("toggle_read_button"),
                        ) {
                            Icon(
                                imageVector = if (isRead) Icons.Rounded.MarkEmailUnread else Icons.Rounded.MarkEmailRead,
                                contentDescription = null,
                                tint = SoftLavender,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = if (isRead) "Mark Unread" else "Mark Read",
                                color = InkPure,
                                style = MaterialTheme.typography.labelLarge,
                            )
                        }

                        OutlinedButton(
                            onClick = onReport,
                            border = BorderStroke(1.dp, NeonOrchid.copy(alpha = 0.5f)),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("report_message_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Flag,
                                contentDescription = null,
                                tint = RoseQuartzGlow,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "Report",
                                color = RoseQuartzGlow,
                                style = MaterialTheme.typography.labelLarge,
                            )
                        }
                    }

                    OutlinedButton(
                        onClick = onDelete,
                        border = BorderStroke(1.dp, StatusDanger.copy(alpha = 0.55f)),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("delete_message_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = null,
                            tint = StatusDanger,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = if (recipientOption == RecipientOption.EVERYONE) {
                                "Remove from My Inbox"
                            } else {
                                "Delete Secret Message"
                            },
                            color = StatusDanger,
                            style = MaterialTheme.typography.labelLarge,
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun SentEnvelopeOverlay(
    recipient: RecipientOption?,
    onDone: () -> Unit,
) {
    AnimatedVisibility(
        visible = recipient != null,
        enter = fadeIn() + scaleIn(initialScale = 0.88f),
        exit = fadeOut(),
    ) {
        if (recipient != null) {
            BackHandler(onBack = onDone)
            val liftAnim = remember { Animatable(24f) }
            LaunchedEffect(recipient) {
                liftAnim.animateTo(
                    targetValue = -14f,
                    animationSpec = spring(dampingRatio = 0.62f, stiffness = 170f),
                )
            }

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(VoidPlum.copy(alpha = 0.88f))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = onDone,
                    )
                    .padding(24.dp),
                contentAlignment = Alignment.Center,
            ) {
                FloatingHeartsAndSparkles(modifier = Modifier.fillMaxSize(), active = true)

                LiquidGlassCard(
                    modifier = Modifier
                        .widthIn(max = 420.dp)
                        .fillMaxWidth()
                        .offset(y = liftAnim.value.dp),
                    accentColor = recipient.primaryColor,
                    elevated = true,
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(74.dp)
                                .shadow(18.dp, CircleShape, ambientColor = recipient.primaryColor)
                                .clip(CircleShape)
                                .background(
                                    Brush.linearGradient(
                                        listOf(recipient.primaryColor, recipient.secondaryColor)
                                    )
                                ),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Favorite,
                                contentDescription = "Secret sent",
                                tint = InkPure,
                                modifier = Modifier.size(34.dp),
                            )
                        }
                        Spacer(Modifier.height(18.dp))
                        Text(
                            text = "Sealed & Delivered! 💌",
                            style = MaterialTheme.typography.headlineSmall,
                            color = InkPure,
                            textAlign = TextAlign.Center,
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = if (recipient == RecipientOption.EVERYONE) {
                                "Your glass envelope has been sent to Mahir, Shisna, and Fidha."
                            } else {
                                "Your secret message is waiting in ${recipient.label}'s private inbox."
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = InkMuted,
                            textAlign = TextAlign.Center,
                        )
                        Spacer(Modifier.height(20.dp))
                        GlowingGradientButton(
                            text = "Awesome ✨",
                            onClick = onDone,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("sent_overlay_done_button"),
                            leadingContent = {
                                Icon(
                                    imageVector = Icons.Rounded.AutoAwesome,
                                    contentDescription = null,
                                    tint = InkPure,
                                    modifier = Modifier.size(18.dp),
                                )
                            },
                        )
                    }
                }
            }
        }
    }
}
