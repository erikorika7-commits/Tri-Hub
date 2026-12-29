package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.Splitscreen
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.InstanceProfileEntity
import com.example.data.local.LaunchPairEntity
import com.example.data.local.PairLayoutMode
import com.example.ui.components.StatusPill
import com.example.ui.components.TwinDeckSectionHeader
import com.example.ui.components.formatRelativeTime
import com.example.ui.theme.InstanceAccentColors
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.SignalAmber
import com.example.viewmodel.AfkTimerState
import com.example.viewmodel.PairLaunchProgress

@Composable
fun PairsScreen(
    instances: List<InstanceProfileEntity>,
    pairs: List<LaunchPairEntity>,
    afkTimer: AfkTimerState,
    pairProgress: PairLaunchProgress?,
    onCreatePair: () -> Unit,
    onEditPair: (LaunchPairEntity) -> Unit,
    onDeletePair: (LaunchPairEntity) -> Unit,
    onLaunchPair: (LaunchPairEntity) -> Unit,
    onCancelPairLaunch: () -> Unit,
    onSetAfkDuration: (Int) -> Unit,
    onToggleAfkTimer: () -> Unit,
    onResetAfkTimer: () -> Unit,
    onSetKeepScreenOn: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item(key = "header") {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "Split Pairs & Guard",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                Text(
                    text = "Stagger dual launches and track Roblox's 20-min idle limit",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        item(key = "live_progress") {
            AnimatedVisibility(visible = pairProgress != null) {
                pairProgress?.let { progress ->
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = MaterialTheme.shapes.large,
                        color = MaterialTheme.colorScheme.primaryContainer,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary),
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Running ${progress.pairName}",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    )
                                    Text(
                                        text = progress.stageLabel,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f),
                                    )
                                }
                                IconButton(onClick = onCancelPairLaunch) {
                                    Icon(
                                        imageVector = Icons.Rounded.Close,
                                        contentDescription = "Cancel pair launch",
                                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                    )
                                }
                            }
                            LinearProgressIndicator(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(6.dp)
                                    .clip(RoundedCornerShape(50)),
                            )
                        }
                    }
                }
            }
        }

        item(key = "afk_card") {
            AfkGuardCard(
                timer = afkTimer,
                onSetDuration = onSetAfkDuration,
                onToggle = onToggleAfkTimer,
                onReset = onResetAfkTimer,
                onSetKeepScreenOn = onSetKeepScreenOn,
            )
        }

        item(key = "pairs_header") {
            TwinDeckSectionHeader(
                title = "Dual-Launch Pairs",
                trailingText = "${pairs.size} saved",
            )
        }

        if (pairs.isEmpty()) {
            item(key = "pairs_empty") {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Splitscreen,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(36.dp),
                        )
                        Text(
                            text = stringResource(R.string.empty_pairs_title),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = if (instances.size < 2) {
                                "Create at least 2 instance profiles on the Deck tab first to pair them together."
                            } else {
                                stringResource(R.string.empty_pairs_body)
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                        )
                        if (instances.size >= 2) {
                            Spacer(modifier = Modifier.height(4.dp))
                            Button(
                                onClick = onCreatePair,
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("empty_create_pair_button"),
                            ) {
                                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Create Pair")
                            }
                        }
                    }
                }
            }
        } else {
            items(pairs, key = { it.id }) { pair ->
                val primary = instances.firstOrNull { it.id == pair.primaryInstanceId }
                val secondary = instances.firstOrNull { it.id == pair.secondaryInstanceId }
                PairCard(
                    pair = pair,
                    primary = primary,
                    secondary = secondary,
                    isLaunching = pairProgress?.pairId == pair.id,
                    onLaunch = { onLaunchPair(pair) },
                    onEdit = { onEditPair(pair) },
                    onDelete = { onDeletePair(pair) },
                )
            }
        }
    }
}

@Composable
private fun AfkGuardCard(
    timer: AfkTimerState,
    onSetDuration: (Int) -> Unit,
    onToggle: () -> Unit,
    onReset: () -> Unit,
    onSetKeepScreenOn: (Boolean) -> Unit,
) {
    val targetColor = when {
        timer.remainingSeconds == 0 -> MaterialTheme.colorScheme.error
        timer.isWarningWindow -> SignalAmber
        timer.isRunning -> MaterialTheme.colorScheme.primary
        else -> MaterialTheme.colorScheme.secondary
    }
    val ringColor by animateColorAsState(
        targetValue = targetColor,
        animationSpec = tween(300),
        label = "afkRingColor",
    )
    val sweep by animateFloatAsState(
        targetValue = timer.progress * 360f,
        animationSpec = tween(400),
        label = "afkSweep",
    )
    val trackColor = MaterialTheme.colorScheme.surfaceContainerHighest

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, ringColor.copy(alpha = 0.35f)),
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Timer,
                        contentDescription = null,
                        tint = ringColor,
                    )
                    Column {
                        Text(
                            text = "AFK Guard Timer",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = "Haptic ping before Roblox 20m idle kick",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                StatusPill(
                    label = when {
                        timer.remainingSeconds == 0 -> "PING NOW"
                        timer.isWarningWindow -> "SOON"
                        timer.isRunning -> "ACTIVE"
                        else -> "READY"
                    },
                    accentColor = ringColor,
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(18.dp),
            ) {
                Box(
                    modifier = Modifier.size(92.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val stroke = 8.dp.toPx()
                        drawArc(
                            color = trackColor,
                            startAngle = -90f,
                            sweepAngle = 360f,
                            useCenter = false,
                            style = Stroke(width = stroke, cap = StrokeCap.Round),
                        )
                        drawArc(
                            color = ringColor,
                            startAngle = -90f,
                            sweepAngle = sweep,
                            useCenter = false,
                            style = Stroke(width = stroke, cap = StrokeCap.Round),
                        )
                    }
                    Text(
                        text = timer.formattedTime,
                        style = MaterialTheme.typography.titleMedium.copy(fontFamily = MonoFontFamily),
                        color = MaterialTheme.colorScheme.onSurface,
                        fontWeight = FontWeight.Bold,
                    )
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(10, 15, 18, 19).forEach { mins ->
                            FilterChip(
                                selected = timer.durationMinutes == mins,
                                onClick = { onSetDuration(mins) },
                                label = { Text("${mins}m", style = MaterialTheme.typography.labelSmall) },
                            )
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = onToggle,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("afk_toggle_button"),
                        ) {
                            Icon(
                                imageVector = if (timer.isRunning) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                contentDescription = stringResource(R.string.cd_timer_play),
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(if (timer.isRunning) "Pause" else "Start")
                        }
                        FilledTonalIconButton(
                            onClick = onReset,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("afk_reset_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Replay,
                                contentDescription = stringResource(R.string.cd_timer_reset),
                            )
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Keep screen awake while TwinDeck is open",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Switch(
                    checked = timer.keepScreenOn,
                    onCheckedChange = onSetKeepScreenOn,
                    modifier = Modifier.testTag("keep_screen_on_switch"),
                )
            }
        }
    }
}

@Composable
private fun PairCard(
    pair: LaunchPairEntity,
    primary: InstanceProfileEntity?,
    secondary: InstanceProfileEntity?,
    isLaunching: Boolean,
    onLaunch: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
) {
    val colorA = InstanceAccentColors[(primary?.accentColorIndex ?: 0).coerceIn(0, InstanceAccentColors.lastIndex)]
    val colorB = InstanceAccentColors[(secondary?.accentColorIndex ?: 1).coerceIn(0, InstanceAccentColors.lastIndex)]
    val layout = runCatching { PairLayoutMode.valueOf(pair.layoutMode) }
        .getOrDefault(PairLayoutMode.SPLIT_ADJACENT)

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("pair_card_${pair.id}"),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = pair.name,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = "${layout.label} · ${pair.delaySeconds}s stagger · ${formatRelativeTime(pair.lastLaunchedAt)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Row {
                    IconButton(onClick = onEdit) {
                        Icon(
                            imageVector = Icons.Rounded.Edit,
                            contentDescription = "Edit pair",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    IconButton(onClick = onDelete) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = "Delete pair",
                            tint = MaterialTheme.colorScheme.error,
                        )
                    }
                }
            }

            // Visual split diagram
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                PairSlotPill(
                    slotTag = "SLOT A",
                    name = primary?.name ?: "Missing",
                    profileLabel = primary?.profileLabel ?: "—",
                    accent = colorA,
                    modifier = Modifier.weight(1f),
                )
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHighest,
                ) {
                    Text(
                        text = "+${pair.delaySeconds}s",
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp),
                    )
                }
                PairSlotPill(
                    slotTag = "SLOT B",
                    name = secondary?.name ?: "Missing",
                    profileLabel = secondary?.profileLabel ?: "—",
                    accent = colorB,
                    modifier = Modifier.weight(1f),
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Button(
                    onClick = onLaunch,
                    enabled = !isLaunching && primary != null && secondary != null,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("launch_pair_${pair.id}"),
                ) {
                    Icon(Icons.Rounded.Splitscreen, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(if (isLaunching) "Launching…" else "Launch Pair", fontWeight = FontWeight.Bold)
                }
                OutlinedButton(
                    onClick = onEdit,
                    modifier = Modifier.height(48.dp),
                ) {
                    Text("Tune")
                }
            }
        }
    }
}

@Composable
private fun PairSlotPill(
    slotTag: String,
    name: String,
    profileLabel: String,
    accent: Color,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = MaterialTheme.shapes.medium,
        color = accent.copy(alpha = 0.11f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.35f)),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = slotTag,
                style = MaterialTheme.typography.labelSmall,
                color = accent,
            )
            Text(
                text = name,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = profileLabel,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
