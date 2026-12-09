package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.BatteryFull
import androidx.compose.material.icons.rounded.BatteryStd
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Update
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material.icons.rounded.WorkOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberTimePickerState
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.EnergyLevel
import com.example.model.FlowDayPresets
import com.example.model.FlowDayUiState
import com.example.model.SamplePreset
import com.example.model.ScheduleUiState
import com.example.model.UserProfileMode
import com.example.model.formatTime12Hour
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalFlowDayColors
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PlannerInputPanel(
    uiState: FlowDayUiState,
    onBrainDumpChanged: (String) -> Unit,
    onProfileSelected: (UserProfileMode) -> Unit,
    onEnergySelected: (EnergyLevel) -> Unit,
    onWakeTimeSelected: (Int, Int) -> Unit,
    onSleepTimeSelected: (Int, Int) -> Unit,
    onPresetSelected: (SamplePreset) -> Unit,
    onGenerateClick: () -> Unit,
    onDisruptionChanged: (String) -> Unit,
    onQuickDisruptionSelected: (String) -> Unit,
    onRebalanceClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val extended = LocalFlowDayColors.current
    var showWakePicker by remember { mutableStateOf(false) }
    var showSleepPicker by remember { mutableStateOf(false) }

    val isGeneratingInitial = uiState.scheduleState is ScheduleUiState.Loading &&
        !(uiState.scheduleState as ScheduleUiState.Loading).isReplan
    val isRebalancing = uiState.scheduleState is ScheduleUiState.Loading &&
        (uiState.scheduleState as ScheduleUiState.Loading).isReplan

    Column(
        modifier = modifier
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // 1-Click Sample Presets Card
        Surface(
            shape = MaterialTheme.shapes.large,
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, extended.cardBorder),
            tonalElevation = 1.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.linearGradient(
                            colors = listOf(extended.heroGradientStart, extended.heroGradientEnd)
                        )
                    )
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Bolt,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = stringResource(R.string.section_presets_title),
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    FlowDayPresets.all.forEach { preset ->
                        val isSelected = uiState.activePresetId == preset.id
                        PresetActionCard(
                            preset = preset,
                            isSelected = isSelected,
                            enabled = !uiState.isLoading,
                            onClick = { onPresetSelected(preset) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("preset_${preset.id}_button")
                        )
                    }
                }
            }
        }

        // Brain Dump Input Card
        Surface(
            shape = MaterialTheme.shapes.large,
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, extended.cardBorder),
            tonalElevation = 1.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = stringResource(R.string.section_brain_dump_title),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }

                    if (uiState.brainDump.isNotEmpty()) {
                        IconButton(
                            onClick = { onBrainDumpChanged("") },
                            modifier = Modifier
                                .size(36.dp)
                                .testTag("clear_brain_dump_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Clear,
                                contentDescription = stringResource(R.string.cd_clear_brain_dump),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = uiState.brainDump,
                    onValueChange = onBrainDumpChanged,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 128.dp)
                        .testTag("brain_dump_input"),
                    placeholder = {
                        Text(
                            text = stringResource(R.string.brain_dump_placeholder),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f)
                        )
                    },
                    textStyle = MaterialTheme.typography.bodyLarge,
                    shape = MaterialTheme.shapes.medium,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = MaterialTheme.colorScheme.primary,
                        unfocusedBorderColor = extended.cardBorder,
                        focusedContainerColor = MaterialTheme.colorScheme.background.copy(alpha = 0.65f),
                        unfocusedContainerColor = MaterialTheme.colorScheme.background.copy(alpha = 0.45f)
                    ),
                    maxLines = 7
                )

                // Profile / Mode Selector
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = stringResource(R.string.section_profile_title),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        UserProfileMode.entries.forEach { mode ->
                            val selected = uiState.profileMode == mode
                            val icon = when (mode) {
                                UserProfileMode.STUDENT -> Icons.Rounded.School
                                UserProfileMode.PROFESSIONAL -> Icons.Rounded.WorkOutline
                                UserProfileMode.HOME_ROUTINE -> Icons.Rounded.Home
                            }
                            SelectablePill(
                                label = mode.label,
                                icon = icon,
                                selected = selected,
                                accentColor = MaterialTheme.colorScheme.secondary,
                                containerColor = MaterialTheme.colorScheme.secondaryContainer,
                                onClick = { onProfileSelected(mode) },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("profile_${mode.name.lowercase(Locale.US)}_chip")
                            )
                        }
                    }
                }

                // Current Energy Selector
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = stringResource(R.string.section_energy_title),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        EnergyLevel.entries.forEach { level ->
                            val selected = uiState.energyLevel == level
                            val (icon, tint) = when (level) {
                                EnergyLevel.HIGH -> Icons.Rounded.BatteryFull to extended.energyHigh
                                EnergyLevel.MEDIUM -> Icons.Rounded.BatteryChargingFull to extended.energyMedium
                                EnergyLevel.LOW -> Icons.Rounded.BatteryStd to extended.energyLow
                            }
                            SelectablePill(
                                label = level.shortTag,
                                icon = icon,
                                selected = selected,
                                accentColor = tint,
                                containerColor = tint.copy(alpha = 0.14f),
                                onClick = { onEnergySelected(level) },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("energy_${level.name.lowercase(Locale.US)}_chip")
                            )
                        }
                    }
                }

                // Wake & Sleep Window Pickers
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(R.string.section_hours_title),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant
                        ) {
                            Text(
                                text = String.format(Locale.US, "%.1f hrs awake", uiState.availableAwakeHours),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontWeight = FontWeight.SemiBold
                                ),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        TimeSlotPickerTile(
                            label = stringResource(R.string.label_wake_time),
                            timeFormatted = formatTime12Hour(uiState.wakeHour, uiState.wakeMinute),
                            icon = Icons.Rounded.WbSunny,
                            iconTint = extended.errandsAccent,
                            onClick = { showWakePicker = true },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("wake_time_button")
                        )
                        TimeSlotPickerTile(
                            label = stringResource(R.string.label_sleep_time),
                            timeFormatted = formatTime12Hour(uiState.sleepHour, uiState.sleepMinute),
                            icon = Icons.Rounded.Bedtime,
                            iconTint = extended.deepWorkAccent,
                            onClick = { showSleepPicker = true },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("sleep_time_button")
                        )
                    }
                }

                Spacer(modifier = Modifier.height(2.dp))

                // Primary Generate Button
                Button(
                    onClick = onGenerateClick,
                    enabled = !uiState.isLoading,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 52.dp)
                        .testTag("generate_schedule_button"),
                    shape = MaterialTheme.shapes.medium,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    ),
                    contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp)
                ) {
                    if (isGeneratingInitial) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.2.dp,
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = stringResource(R.string.action_generating_schedule),
                            style = MaterialTheme.typography.labelLarge
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.action_generate_schedule),
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
            }
        }

        // Interactive "I Fell Behind / Re-Plan My Day" Card
        DisruptionReplanCard(
            disruptionInput = uiState.disruptionInput,
            hasActiveSchedule = uiState.currentPlan != null && uiState.currentPlan!!.blocks.isNotEmpty(),
            isLoading = uiState.isLoading,
            isRebalancing = isRebalancing,
            onDisruptionChanged = onDisruptionChanged,
            onQuickDisruptionSelected = onQuickDisruptionSelected,
            onRebalanceClick = onRebalanceClick
        )

        Spacer(modifier = Modifier.height(16.dp))
    }

    if (showWakePicker) {
        FlowDayTimePickerDialog(
            title = "Select Wake Time",
            initialHour = uiState.wakeHour,
            initialMinute = uiState.wakeMinute,
            onDismiss = { showWakePicker = false },
            onConfirm = { h, m ->
                onWakeTimeSelected(h, m)
                showWakePicker = false
            }
        )
    }

    if (showSleepPicker) {
        FlowDayTimePickerDialog(
            title = "Select Sleep Time",
            initialHour = uiState.sleepHour,
            initialMinute = uiState.sleepMinute,
            onDismiss = { showSleepPicker = false },
            onConfirm = { h, m ->
                onSleepTimeSelected(h, m)
                showSleepPicker = false
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DisruptionReplanCard(
    disruptionInput: String,
    hasActiveSchedule: Boolean,
    isLoading: Boolean,
    isRebalancing: Boolean,
    onDisruptionChanged: (String) -> Unit,
    onQuickDisruptionSelected: (String) -> Unit,
    onRebalanceClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val extended = LocalFlowDayColors.current

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = 1.dp,
            color = if (hasActiveSchedule) extended.warningAmberAccent.copy(alpha = 0.45f) else extended.cardBorder
        ),
        tonalElevation = 1.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(extended.warningAmberContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Update,
                        contentDescription = null,
                        tint = extended.warningAmberAccent,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.section_replan_title),
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = stringResource(R.string.replan_subtitle),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            OutlinedTextField(
                value = disruptionInput,
                onValueChange = onDisruptionChanged,
                enabled = hasActiveSchedule && !isLoading,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("disruption_input"),
                placeholder = {
                    Text(
                        text = if (hasActiveSchedule) {
                            stringResource(R.string.replan_placeholder)
                        } else {
                            "Generate a schedule first to unlock live re-planning"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f)
                    )
                },
                textStyle = MaterialTheme.typography.bodyMedium,
                shape = MaterialTheme.shapes.medium,
                singleLine = false,
                maxLines = 3,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = extended.warningAmberAccent,
                    unfocusedBorderColor = extended.cardBorder
                )
            )

            AnimatedVisibility(visible = hasActiveSchedule) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    FlowDayPresets.quickDisruptions.forEachIndexed { idx, suggestion ->
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .clickable(enabled = !isLoading) { onQuickDisruptionSelected(suggestion) }
                                .testTag("quick_disruption_$idx")
                        ) {
                            Text(
                                text = suggestion,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                    }
                }
            }

            FilledTonalButton(
                onClick = onRebalanceClick,
                enabled = hasActiveSchedule && !isLoading && disruptionInput.isNotBlank(),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("rebalance_schedule_button"),
                shape = MaterialTheme.shapes.medium,
                colors = ButtonDefaults.filledTonalButtonColors(
                    containerColor = extended.warningAmberContainer,
                    contentColor = extended.warningAmberOnContainer
                )
            ) {
                if (isRebalancing) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(16.dp),
                        strokeWidth = 2.dp,
                        color = extended.warningAmberOnContainer
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.action_rebalancing),
                        style = MaterialTheme.typography.labelLarge
                    )
                } else {
                    Icon(
                        imageVector = Icons.Rounded.Tune,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.action_rebalance),
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }
        }
    }
}

@Composable
private fun PresetActionCard(
    preset: SamplePreset,
    isSelected: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val extended = LocalFlowDayColors.current
    val borderColor = if (isSelected) MaterialTheme.colorScheme.primary else extended.cardBorder
    val bgColor = if (isSelected) {
        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
    } else {
        MaterialTheme.colorScheme.surface
    }

    Surface(
        modifier = modifier
            .heightIn(min = 74.dp)
            .clip(MaterialTheme.shapes.medium)
            .clickable(enabled = enabled, onClick = onClick),
        shape = MaterialTheme.shapes.medium,
        color = bgColor,
        border = BorderStroke(if (isSelected) 1.5.dp else 1.dp, borderColor)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = preset.badge.uppercase(Locale.US),
                style = MaterialTheme.typography.labelSmall.copy(
                    fontFamily = JetBrainsMonoFontFamily,
                    fontWeight = FontWeight.SemiBold
                ),
                color = MaterialTheme.colorScheme.primary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = preset.title,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun SelectablePill(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    accentColor: Color,
    containerColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val extended = LocalFlowDayColors.current
    Surface(
        modifier = modifier
            .heightIn(min = 48.dp)
            .clip(MaterialTheme.shapes.small)
            .clickable(onClick = onClick),
        shape = MaterialTheme.shapes.small,
        color = if (selected) containerColor else MaterialTheme.colorScheme.background,
        border = BorderStroke(
            width = if (selected) 1.5.dp else 1.dp,
            color = if (selected) accentColor else extended.cardBorder
        )
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected) accentColor else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(5.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                ),
                color = if (selected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun TimeSlotPickerTile(
    label: String,
    timeFormatted: String,
    icon: ImageVector,
    iconTint: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val extended = LocalFlowDayColors.current
    OutlinedCard(
        modifier = modifier
            .heightIn(min = 56.dp)
            .clip(MaterialTheme.shapes.medium)
            .clickable(onClick = onClick),
        shape = MaterialTheme.shapes.medium,
        border = BorderStroke(1.dp, extended.cardBorder)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.background.copy(alpha = 0.6f))
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(20.dp)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = timeFormatted,
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontFamily = JetBrainsMonoFontFamily,
                        fontWeight = FontWeight.SemiBold
                    ),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1
                )
            }
            Icon(
                imageVector = Icons.Rounded.Schedule,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                modifier = Modifier.size(16.dp)
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun FlowDayTimePickerDialog(
    title: String,
    initialHour: Int,
    initialMinute: Int,
    onDismiss: () -> Unit,
    onConfirm: (Int, Int) -> Unit
) {
    val pickerState = rememberTimePickerState(
        initialHour = initialHour,
        initialMinute = initialMinute,
        is24Hour = false
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge
            )
        },
        text = {
            Box(
                modifier = Modifier.fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                TimePicker(state = pickerState)
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onConfirm(pickerState.hour, pickerState.minute) },
                modifier = Modifier.testTag("time_picker_confirm_button")
            ) {
                Text(stringResource(R.string.dialog_confirm))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.dialog_cancel))
            }
        }
    )
}
