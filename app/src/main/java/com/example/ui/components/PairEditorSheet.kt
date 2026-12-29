package com.example.ui.components

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import com.example.data.local.InstanceProfileEntity
import com.example.data.local.LaunchPairEntity
import com.example.data.local.PairLayoutMode
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PairEditorSheet(
    existing: LaunchPairEntity?,
    instances: List<InstanceProfileEntity>,
    defaultDelaySeconds: Int,
    onDismiss: () -> Unit,
    onSave: (
        existingId: Long,
        name: String,
        primaryId: Long,
        secondaryId: Long,
        delaySeconds: Int,
        layoutMode: PairLayoutMode,
    ) -> String?,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var name by remember(existing) { mutableStateOf(existing?.name.orEmpty()) }
    var primaryId by remember(existing, instances) {
        mutableLongStateOf(existing?.primaryInstanceId ?: instances.firstOrNull()?.id ?: 0L)
    }
    var secondaryId by remember(existing, instances) {
        mutableLongStateOf(
            existing?.secondaryInstanceId
                ?: instances.getOrNull(1)?.id
                ?: instances.firstOrNull()?.id
                ?: 0L
        )
    }
    var delayFloat by remember(existing) {
        mutableFloatStateOf((existing?.delaySeconds ?: defaultDelaySeconds).toFloat())
    }
    var layoutMode by remember(existing) {
        mutableStateOf(
            runCatching { PairLayoutMode.valueOf(existing?.layoutMode ?: PairLayoutMode.SPLIT_ADJACENT.name) }
                .getOrDefault(PairLayoutMode.SPLIT_ADJACENT)
        )
    }
    var errorText by remember { mutableStateOf<String?>(null) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Text(
                text = if (existing == null) "New Dual-Launch Pair" else "Edit Pair",
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onSurface,
            )

            OutlinedTextField(
                value = name,
                onValueChange = {
                    name = it
                    errorText = null
                },
                label = { Text("Pair Name") },
                placeholder = { Text("e.g. Grind + Trade Duo") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("pair_name_input"),
            )

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Slot A (launches first)", style = MaterialTheme.typography.titleSmall)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    instances.forEach { item ->
                        FilterChip(
                            selected = primaryId == item.id,
                            onClick = {
                                primaryId = item.id
                                errorText = null
                            },
                            label = { Text(item.name) },
                        )
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Slot B (launches adjacent)", style = MaterialTheme.typography.titleSmall)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    instances.forEach { item ->
                        FilterChip(
                            selected = secondaryId == item.id,
                            onClick = {
                                secondaryId = item.id
                                errorText = null
                            },
                            label = { Text(item.name) },
                        )
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Window Layout", style = MaterialTheme.typography.titleSmall)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    PairLayoutMode.entries.forEach { mode ->
                        FilterChip(
                            selected = layoutMode == mode,
                            onClick = { layoutMode = mode },
                            label = { Text(mode.label) },
                        )
                    }
                }
            }

            Column {
                val secs = delayFloat.roundToInt().coerceIn(1, 6)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text("Stagger Delay", style = MaterialTheme.typography.titleSmall)
                    Text(
                        text = "${secs}s between launches",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
                Slider(
                    value = delayFloat,
                    onValueChange = { delayFloat = it },
                    valueRange = 1f..6f,
                    steps = 4,
                )
            }

            if (errorText != null) {
                Text(
                    text = errorText!!,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                )
            }

            Spacer(modifier = Modifier.height(4.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                OutlinedButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp),
                ) {
                    Text("Cancel")
                }
                Button(
                    onClick = {
                        val err = onSave(
                            existing?.id ?: 0L,
                            name,
                            primaryId,
                            secondaryId,
                            delayFloat.roundToInt().coerceIn(1, 6),
                            layoutMode,
                        )
                        if (err != null) {
                            errorText = err
                        } else {
                            onDismiss()
                        }
                    },
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                        .testTag("save_pair_button"),
                ) {
                    Text("Save Pair")
                }
            }
        }
    }
}
