package com.railsakshi.app.presentation.common

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.railsakshi.app.R
import com.railsakshi.app.presentation.theme.RailSakshiTokens
import com.railsakshi.app.presentation.theme.TabularNumberStyle
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RailSakshiTopBar(
    title: String,
    isOnline: Boolean,
    onBack: (() -> Unit)? = null,
    onSettings: (() -> Unit)? = null
) {
    TopAppBar(
        title = {
            Column {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        },
        navigationIcon = {
            if (onBack != null) {
                IconButton(onClick = onBack) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = stringResource(R.string.action_back)
                    )
                }
            }
        },
        actions = {
            NetworkStatusPill(isOnline = isOnline)
            if (onSettings != null) {
                IconButton(onClick = onSettings) {
                    Icon(
                        imageVector = Icons.Default.Settings,
                        contentDescription = "Settings"
                    )
                }
            }
        },
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = MaterialTheme.colorScheme.surface,
            titleContentColor = MaterialTheme.colorScheme.onSurface
        )
    )
}

@Composable
fun NetworkStatusPill(isOnline: Boolean, modifier: Modifier = Modifier) {
    val sem = RailSakshiTokens.colors
    val bg = if (isOnline) sem.verifiedContainer else sem.warningContainer
    val fg = if (isOnline) sem.verified else sem.warning
    val label = if (isOnline) stringResource(R.string.status_online) else stringResource(R.string.status_offline)

    Row(
        modifier = modifier
            .padding(end = 6.dp)
            .background(bg, shape = MaterialTheme.shapes.small)
            .padding(horizontal = 8.dp, vertical = 4.dp)
            .semantics { contentDescription = label },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Icon(
            imageVector = if (isOnline) Icons.Default.CloudDone else Icons.Default.CloudOff,
            contentDescription = null,
            tint = fg,
            modifier = Modifier.size(14.dp)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = fg
        )
    }
}

@Composable
fun InfoSectionCard(
    modifier: Modifier = Modifier,
    containerColor: Color = MaterialTheme.colorScheme.surface,
    borderColor: Color = RailSakshiTokens.colors.border,
    content: @Composable ColumnScope.() -> Unit
) {
    val spacing = RailSakshiTokens.spacing
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = containerColor,
        border = BorderStroke(spacing.cardBorderWidth, borderColor)
    ) {
        Column(
            modifier = Modifier.padding(spacing.md),
            verticalArrangement = Arrangement.spacedBy(spacing.xs),
            content = content
        )
    }
}

@Composable
fun ProvenanceBadge(
    label: String,
    tone: BadgeTone,
    modifier: Modifier = Modifier
) {
    val sem = RailSakshiTokens.colors
    val (bg, fg) = when (tone) {
        BadgeTone.VERIFIED -> sem.verifiedContainer to sem.verified
        BadgeTone.WARNING -> sem.warningContainer to sem.warning
        BadgeTone.RECORDING -> sem.recordingContainer to sem.recording
        BadgeTone.INFO -> sem.infoContainer to sem.info
        BadgeTone.NEUTRAL -> sem.surfaceSubtle to MaterialTheme.colorScheme.onSurfaceVariant
    }
    Box(
        modifier = modifier
            .background(bg, shape = MaterialTheme.shapes.extraSmall)
            .padding(horizontal = 8.dp, vertical = 4.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
            color = fg
        )
    }
}

enum class BadgeTone {
    VERIFIED,
    WARNING,
    RECORDING,
    INFO,
    NEUTRAL
}

@Composable
fun PrimaryActionButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    val spacing = RailSakshiTokens.spacing
    Button(
        onClick = onClick,
        enabled = enabled,
        shape = MaterialTheme.shapes.small,
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = spacing.buttonHeight),
        colors = ButtonDefaults.buttonColors(
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary
        )
    ) {
        Text(text = text, style = MaterialTheme.typography.labelLarge)
    }
}

@Composable
fun SecondaryActionButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    val spacing = RailSakshiTokens.spacing
    OutlinedButton(
        onClick = onClick,
        enabled = enabled,
        shape = MaterialTheme.shapes.small,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary),
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = spacing.buttonHeight)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.primary
        )
    }
}

@Composable
fun DestructiveActionButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    val spacing = RailSakshiTokens.spacing
    val sem = RailSakshiTokens.colors
    OutlinedButton(
        onClick = onClick,
        enabled = enabled,
        shape = MaterialTheme.shapes.small,
        border = BorderStroke(1.dp, sem.recording),
        colors = ButtonDefaults.outlinedButtonColors(contentColor = sem.recording),
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = spacing.buttonHeight)
    ) {
        Text(text = text, style = MaterialTheme.typography.labelLarge)
    }
}

@Composable
fun AudioWaveformStrip(
    amplitudes: List<Float>,
    isRecording: Boolean,
    modifier: Modifier = Modifier
) {
    val sem = RailSakshiTokens.colors
    val barColor = if (isRecording) sem.recording else MaterialTheme.colorScheme.primary
    val trackBg = sem.surfaceSubtle

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(64.dp)
            .background(trackBg, MaterialTheme.shapes.small)
            .border(1.dp, sem.border, MaterialTheme.shapes.small)
            .padding(horizontal = 12.dp, vertical = 8.dp)
    ) {
        Canvas(modifier = Modifier.matchParentSize()) {
            val count = 40
            val step = size.width / count
            val midY = size.height / 2f
            val padded = if (amplitudes.size >= count) {
                amplitudes.takeLast(count)
            } else {
                List(count - amplitudes.size) { 0.05f } + amplitudes
            }
            padded.forEachIndexed { index, amp ->
                val clamped = amp.coerceIn(0.05f, 1f)
                val halfHeight = (size.height * 0.45f) * clamped
                val x = (index * step) + (step / 2f)
                drawLine(
                    color = barColor,
                    start = Offset(x, midY - halfHeight),
                    end = Offset(x, midY + halfHeight),
                    strokeWidth = (step * 0.55f).coerceAtLeast(3f),
                    cap = StrokeCap.Butt
                )
            }
        }
    }
}

@Composable
fun AudioPlaybackBar(
    label: String,
    isPlaying: Boolean,
    positionMs: Long,
    durationMs: Long,
    onTogglePlay: () -> Unit,
    modifier: Modifier = Modifier
) {
    val sem = RailSakshiTokens.colors
    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(sem.surfaceSubtle, MaterialTheme.shapes.small)
            .border(1.dp, sem.border, MaterialTheme.shapes.small)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(
            onClick = onTogglePlay,
            modifier = Modifier
                .size(44.dp)
                .background(MaterialTheme.colorScheme.primary, MaterialTheme.shapes.small)
        ) {
            Icon(
                imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                contentDescription = if (isPlaying) "Pause $label" else "Play $label",
                tint = Color.White
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(4.dp))
            val progress = if (durationMs > 0L) (positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f) else 0f
            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "${formatDurationMs(positionMs)} / ${formatDurationMs(durationMs)}",
                style = MaterialTheme.typography.labelSmall.merge(TabularNumberStyle),
                color = sem.inkMuted
            )
        }
    }
}

fun formatDurationMs(ms: Long): String {
    val totalSec = (ms / 1000L).coerceAtLeast(0L)
    val min = totalSec / 60L
    val sec = totalSec % 60L
    return String.format(Locale.ENGLISH, "%02d:%02d", min, sec)
}

fun formatDurationSeconds(seconds: Long): String {
    val min = seconds / 60L
    val sec = seconds % 60L
    return String.format(Locale.ENGLISH, "%02d:%02d", min, sec)
}
