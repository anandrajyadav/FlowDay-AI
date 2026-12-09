package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CalendarViewDay
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.model.FlowDayUiState
import com.example.model.MobileWorkspaceTab
import com.example.ui.components.PlannerInputPanel
import com.example.ui.components.TimelinePanel
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalFlowDayColors

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FlowDayScreen(
    viewModel: FlowDayViewModel
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val extended = LocalFlowDayColors.current

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            Column {
                TopAppBar(
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.background,
                        titleContentColor = MaterialTheme.colorScheme.onBackground
                    ),
                    title = {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(RoundedCornerShape(11.dp))
                                    .background(MaterialTheme.colorScheme.secondary),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.AutoAwesome,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Column {
                                Text(
                                    text = stringResource(R.string.app_name),
                                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onBackground
                                )
                                Text(
                                    text = stringResource(R.string.app_tagline),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    },
                    actions = {
                        if (uiState.brainDump.isNotBlank() || uiState.currentPlan != null) {
                            IconButton(
                                onClick = viewModel::clearPlanAndReset,
                                modifier = Modifier.testTag("reset_day_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.RestartAlt,
                                    contentDescription = stringResource(R.string.cd_reset_day),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                )
                HorizontalDivider(color = extended.cardBorder, thickness = 1.dp)
            }
        }
    ) { innerPadding ->
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            val isExpandedTwoColumn = maxWidth >= 840.dp

            if (isExpandedTwoColumn) {
                // Canonical Two-Column Adaptive Layout for Tablets / Landscape / Foldables
                Row(modifier = Modifier.fillMaxSize()) {
                    PlannerInputPanel(
                        uiState = uiState,
                        onBrainDumpChanged = viewModel::onBrainDumpChanged,
                        onProfileSelected = viewModel::onProfileModeSelected,
                        onEnergySelected = viewModel::onEnergyLevelSelected,
                        onWakeTimeSelected = viewModel::onWakeTimeSelected,
                        onSleepTimeSelected = viewModel::onSleepTimeSelected,
                        onPresetSelected = viewModel::applySamplePreset,
                        onGenerateClick = viewModel::generateSchedule,
                        onDisruptionChanged = viewModel::onDisruptionInputChanged,
                        onQuickDisruptionSelected = viewModel::onQuickDisruptionSelected,
                        onRebalanceClick = viewModel::rebalanceSchedule,
                        modifier = Modifier
                            .weight(0.44f)
                            .fillMaxHeight()
                    )

                    VerticalDivider(
                        color = extended.cardBorder,
                        thickness = 1.dp,
                        modifier = Modifier.fillMaxHeight()
                    )

                    TimelinePanel(
                        uiState = uiState,
                        showCompactReplanDrawer = false,
                        onToggleCompletion = viewModel::toggleBlockCompletion,
                        onToggleReasoning = viewModel::toggleBlockReasoning,
                        onPresetSelected = viewModel::applySamplePreset,
                        onRetryClick = viewModel::generateSchedule,
                        onDisruptionChanged = viewModel::onDisruptionInputChanged,
                        onQuickDisruptionSelected = viewModel::onQuickDisruptionSelected,
                        onRebalanceClick = viewModel::rebalanceSchedule,
                        modifier = Modifier
                            .weight(0.56f)
                            .fillMaxHeight()
                    )
                }
            } else {
                // Mobile Portrait Adaptive Layout with clean Plan / Timeline Workspace Switcher
                BackHandler(enabled = uiState.mobileTab == MobileWorkspaceTab.TIMELINE) {
                    viewModel.onMobileTabSelected(MobileWorkspaceTab.PLAN)
                }

                Column(modifier = Modifier.fillMaxSize()) {
                    MobileWorkspaceSwitcher(
                        uiState = uiState,
                        onTabSelected = viewModel::onMobileTabSelected,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
                    )

                    when (uiState.mobileTab) {
                        MobileWorkspaceTab.PLAN -> {
                            PlannerInputPanel(
                                uiState = uiState,
                                onBrainDumpChanged = viewModel::onBrainDumpChanged,
                                onProfileSelected = viewModel::onProfileModeSelected,
                                onEnergySelected = viewModel::onEnergyLevelSelected,
                                onWakeTimeSelected = viewModel::onWakeTimeSelected,
                                onSleepTimeSelected = viewModel::onSleepTimeSelected,
                                onPresetSelected = viewModel::applySamplePreset,
                                onGenerateClick = viewModel::generateSchedule,
                                onDisruptionChanged = viewModel::onDisruptionInputChanged,
                                onQuickDisruptionSelected = viewModel::onQuickDisruptionSelected,
                                onRebalanceClick = viewModel::rebalanceSchedule,
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxWidth()
                            )
                        }

                        MobileWorkspaceTab.TIMELINE -> {
                            TimelinePanel(
                                uiState = uiState,
                                showCompactReplanDrawer = true,
                                onToggleCompletion = viewModel::toggleBlockCompletion,
                                onToggleReasoning = viewModel::toggleBlockReasoning,
                                onPresetSelected = viewModel::applySamplePreset,
                                onRetryClick = viewModel::generateSchedule,
                                onDisruptionChanged = viewModel::onDisruptionInputChanged,
                                onQuickDisruptionSelected = viewModel::onQuickDisruptionSelected,
                                onRebalanceClick = viewModel::rebalanceSchedule,
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxWidth()
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MobileWorkspaceSwitcher(
    uiState: FlowDayUiState,
    onTabSelected: (MobileWorkspaceTab) -> Unit,
    modifier: Modifier = Modifier
) {
    val extended = LocalFlowDayColors.current
    val blockCount = uiState.currentPlan?.blocks?.size ?: 0

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceVariant,
        border = BorderStroke(1.dp, extended.cardBorder)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            MobileWorkspaceTab.entries.forEach { tab ->
                val selected = uiState.mobileTab == tab
                val icon = when (tab) {
                    MobileWorkspaceTab.PLAN -> Icons.Rounded.EditNote
                    MobileWorkspaceTab.TIMELINE -> Icons.Rounded.CalendarViewDay
                }
                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 44.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { onTabSelected(tab) }
                        .testTag("mobile_tab_${tab.name.lowercase()}"),
                    shape = RoundedCornerShape(12.dp),
                    color = if (selected) MaterialTheme.colorScheme.surface else MaterialTheme.colorScheme.surfaceVariant,
                    shadowElevation = if (selected) 1.dp else 0.dp
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = tab.label,
                            style = MaterialTheme.typography.labelLarge,
                            color = if (selected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (tab == MobileWorkspaceTab.TIMELINE && blockCount > 0) {
                            Spacer(modifier = Modifier.width(6.dp))
                            Box(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(
                                        if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondary
                                    )
                                    .padding(horizontal = 7.dp, vertical = 1.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "$blockCount",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFamily = JetBrainsMonoFontFamily,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = MaterialTheme.colorScheme.onPrimary
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
