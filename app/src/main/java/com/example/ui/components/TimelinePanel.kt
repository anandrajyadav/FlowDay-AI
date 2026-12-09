package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.LaptopMac
import androidx.compose.material.icons.rounded.LocalMall
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SelfImprovement
import androidx.compose.material.icons.rounded.Update
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.DailySchedulePlan
import com.example.model.EnergyLevel
import com.example.model.FlowDayPresets
import com.example.model.FlowDayUiState
import com.example.model.SamplePreset
import com.example.model.ScheduleBlock
import com.example.model.ScheduleStatus
import com.example.model.ScheduleUiState
import com.example.model.TaskCategory
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalFlowDayColors

@Composable
fun TimelinePanel(
    uiState: FlowDayUiState,
    showCompactReplanDrawer: Boolean,
    onToggleCompletion: (String) -> Unit,
    onToggleReasoning: (String) -> Unit,
    onPresetSelected: (SamplePreset) -> Unit,
    onRetryClick: () -> Unit,
    onDisruptionChanged: (String) -> Unit,
    onQuickDisruptionSelected: (String) -> Unit,
    onRebalanceClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val extended = LocalFlowDayColors.current
    var inlineReplanExpanded by remember { mutableStateOf(false) }

    val plan = uiState.currentPlan
    val loadingState = uiState.scheduleState as? ScheduleUiState.Loading
    val errorState = uiState.scheduleState as? ScheduleUiState.Error

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("timeline_list"),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Loading banner
        if (loadingState != null) {
            item(key = "loading_card") {
                ScheduleLoadingCard(isReplan = loadingState.isReplan)
            }
        }

        // Transparent AI Error banner
        if (errorState != null) {
            item(key = "error_banner") {
                ScheduleErrorBanner(
                    message = errorState.message,
                    onRetryClick = onRetryClick
                )
            }
        }

        // Empty State when no plan exists yet and not loading
        if (plan == null && loadingState == null) {
            item(key = "empty_state") {
                EmptyTimelineStateCard(
                    onPresetSelected = onPresetSelected
                )
            }
        }

        // Active Schedule Content
        if (plan != null) {
            // Headline + Progress
            item(key = "plan_header") {
                PlanOverviewHeader(
                    plan = plan,
                    showCompactReplanTrigger = showCompactReplanDrawer && plan.blocks.isNotEmpty(),
                    inlineReplanExpanded = inlineReplanExpanded,
                    onToggleInlineReplan = { inlineReplanExpanded = !inlineReplanExpanded }
                )
            }

            // Inline compact mobile Re-Plan card (for single-column phone ergonomics)
            if (showCompactReplanDrawer && inlineReplanExpanded && plan.blocks.isNotEmpty()) {
                item(key = "inline_replan_card") {
                    DisruptionReplanCard(
                        disruptionInput = uiState.disruptionInput,
                        hasActiveSchedule = true,
                        isLoading = uiState.isLoading,
                        isRebalancing = loadingState?.isReplan == true,
                        onDisruptionChanged = onDisruptionChanged,
                        onQuickDisruptionSelected = onQuickDisruptionSelected,
                        onRebalanceClick = {
                            onRebalanceClick()
                            inlineReplanExpanded = false
                        }
                    )
                }
            }

            // Summary KPI Metric Cards (hidden only if INVALID_INPUT with 0 blocks)
            if (plan.status != ScheduleStatus.INVALID_INPUT || plan.blocks.isNotEmpty()) {
                item(key = "metrics_row") {
                    SummaryMetricsRow(plan = plan)
                }
            }

            // Graceful Failure / Capacity Overload or Invalid Input Warning Banner
            if (plan.status != ScheduleStatus.OPTIMAL || !plan.warningMessage.isNullOrBlank()) {
                item(key = "warning_banner") {
                    CapacityOrInputWarningBanner(
                        status = plan.status,
                        warningTitle = plan.warningTitle,
                        warningMessage = plan.warningMessage
                    )
                }
            }

            // "What Changed & Why" Re-Plan Diff Summary
            plan.replanSummary?.let { replan ->
                item(key = "replan_summary") {
                    ReplanDiffSummaryCard(replanSummary = replan)
                }
            }

            // Interactive Color-Coded Timeline Blocks
            itemsIndexed(
                items = plan.blocks,
                key = { _, block -> block.id }
            ) { index, block ->
                val isExpanded = block.id in uiState.expandedReasoningIds
                TimelineBlockRow(
                    block = block,
                    isFirst = index == 0,
                    isLast = index == plan.blocks.lastIndex,
                    isReasoningExpanded = isExpanded,
                    onToggleComplete = { onToggleCompletion(block.id) },
                    onToggleReasoning = { onToggleReasoning(block.id) }
                )
            }

            // Deferred / Moved-to-Tomorrow Section
            if (plan.deferredTasks.isNotEmpty()) {
                item(key = "deferred_section") {
                    DeferredTasksCard(deferredTasks = plan.deferredTasks)
                }
            }

            item(key = "bottom_spacer") {
                Spacer(modifier = Modifier.height(24.dp))
            }
        }
    }
}

@Composable
private fun EmptyTimelineStateCard(
    onPresetSelected: (SamplePreset) -> Unit
) {
    val extended = LocalFlowDayColors.current
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("empty_timeline_card"),
        shape = MaterialTheme.shapes.extraLarge,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, extended.cardBorder),
        tonalElevation = 1.dp
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Image(
                painter = painterResource(id = R.drawable.img_flowday_empty_1796703668074),
                contentDescription = stringResource(R.string.cd_empty_illustration),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(190.dp)
                    .clip(RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)),
                contentScale = ContentScale.Crop
            )
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = stringResource(R.string.empty_timeline_title),
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = stringResource(R.string.empty_timeline_subtitle),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(4.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    FlowDayPresets.all.forEach { preset ->
                        FilledTonalButton(
                            onClick = { onPresetSelected(preset) },
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("empty_preset_${preset.id}_button"),
                            shape = MaterialTheme.shapes.medium,
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Bolt,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = preset.title,
                                style = MaterialTheme.typography.labelMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ScheduleLoadingCard(isReplan: Boolean) {
    val extended = LocalFlowDayColors.current
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("schedule_loading_card"),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            CircularProgressIndicator(
                modifier = Modifier.size(26.dp),
                strokeWidth = 2.8.dp,
                color = MaterialTheme.colorScheme.primary
            )
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = if (isReplan) {
                        "Re-balancing your remaining schedule…"
                    } else {
                        "Building your adaptive daily timeline…"
                    },
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = if (isReplan) {
                        "Protecting completed blocks, adjusting durations, and checking capacity."
                    } else {
                        "Aligning focus blocks to your energy curve with realistic buffers."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun ScheduleErrorBanner(
    message: String,
    onRetryClick: () -> Unit
) {
    val extended = LocalFlowDayColors.current
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("schedule_error_banner"),
        shape = MaterialTheme.shapes.large,
        color = extended.dangerRedContainer,
        border = BorderStroke(1.dp, extended.dangerRedAccent.copy(alpha = 0.5f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.ErrorOutline,
                    contentDescription = null,
                    tint = extended.dangerRedAccent,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = message,
                    style = MaterialTheme.typography.bodyMedium,
                    color = extended.dangerRedOnContainer,
                    modifier = Modifier.weight(1f)
                )
            }
            Button(
                onClick = onRetryClick,
                modifier = Modifier
                    .align(Alignment.End)
                    .heightIn(min = 48.dp)
                    .testTag("retry_schedule_button"),
                shape = MaterialTheme.shapes.small
            ) {
                Icon(
                    imageVector = Icons.Rounded.Refresh,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(text = stringResource(R.string.action_retry))
            }
        }
    }
}

@Composable
private fun PlanOverviewHeader(
    plan: DailySchedulePlan,
    showCompactReplanTrigger: Boolean,
    inlineReplanExpanded: Boolean,
    onToggleInlineReplan: () -> Unit
) {
    val extended = LocalFlowDayColors.current
    val animatedCompletion by animateFloatAsState(
        targetValue = plan.completionRatio,
        animationSpec = spring(stiffness = 220f),
        label = "completion_progress"
    )

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = plan.summaryHeadline,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.weight(1f)
            )
            if (showCompactReplanTrigger) {
                Spacer(modifier = Modifier.width(8.dp))
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = extended.warningAmberContainer,
                    border = BorderStroke(1.dp, extended.warningAmberAccent.copy(alpha = 0.45f)),
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .clickable(onClick = onToggleInlineReplan)
                        .testTag("mobile_quick_replan_toggle")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Update,
                            contentDescription = null,
                            tint = extended.warningAmberAccent,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = if (inlineReplanExpanded) "Close" else "Fell Behind?",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = extended.warningAmberOnContainer
                        )
                    }
                }
            }
        }

        if (plan.blocks.isNotEmpty()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                LinearProgressIndicator(
                    progress = { animatedCompletion },
                    modifier = Modifier
                        .weight(1f)
                        .height(6.dp)
                        .clip(RoundedCornerShape(999.dp)),
                    color = extended.healthAccent,
                    trackColor = MaterialTheme.colorScheme.surfaceVariant,
                    strokeCap = StrokeCap.Round
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CheckCircle,
                        contentDescription = null,
                        tint = extended.healthAccent,
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        text = "${plan.completedCount}/${plan.blocks.size} done",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.SemiBold
                        ),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TimelineBlockRow(
    block: ScheduleBlock,
    isFirst: Boolean,
    isLast: Boolean,
    isReasoningExpanded: Boolean,
    onToggleComplete: () -> Unit,
    onToggleReasoning: () -> Unit
) {
    val extended = LocalFlowDayColors.current
    val (catAccent, catContainer, catIcon) = categoryStyle(block.category)
    val energyColor = when (block.energyTag) {
        EnergyLevel.HIGH -> extended.energyHigh
        EnergyLevel.MEDIUM -> extended.energyMedium
        EnergyLevel.LOW -> extended.energyLow
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min)
            .testTag("timeline_block_${block.id}"),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Left connected timeline rail
        Column(
            modifier = Modifier
                .width(18.dp)
                .fillMaxHeight(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .width(2.dp)
                    .height(18.dp)
                    .background(if (isFirst) Color.Transparent else extended.timelineRail)
            )
            Box(
                modifier = Modifier
                    .size(12.dp)
                    .clip(CircleShape)
                    .background(if (block.isCompleted) extended.healthAccent else catAccent)
            )
            Box(
                modifier = Modifier
                    .width(2.dp)
                    .weight(1f)
                    .background(if (isLast) Color.Transparent else extended.timelineRail)
            )
        }

        // Color-coded Time Block Card
        Surface(
            modifier = Modifier
                .weight(1f)
                .alpha(if (block.isCompleted) 0.72f else 1f),
            shape = MaterialTheme.shapes.large,
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(
                width = if (block.isAdjusted) 1.5.dp else 1.dp,
                color = if (block.isAdjusted) MaterialTheme.colorScheme.primary.copy(alpha = 0.6f) else extended.cardBorder
            ),
            tonalElevation = if (block.isCompleted) 0.dp else 1.dp
        ) {
            Row(modifier = Modifier.height(IntrinsicSize.Min)) {
                // Category color bar along leading edge
                Box(
                    modifier = Modifier
                        .width(5.dp)
                        .fillMaxHeight()
                        .background(if (block.isCompleted) extended.healthAccent else catAccent)
                )

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(start = 12.dp, end = 10.dp, top = 12.dp, bottom = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // Time slot + Duration + Checkbox
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(
                                text = "${block.startTime} – ${block.endTime}",
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontWeight = FontWeight.SemiBold
                                ),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant
                            ) {
                                Text(
                                    text = formatDurationShort(block.durationMinutes),
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFamily = JetBrainsMonoFontFamily
                                    ),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                            if (block.isAdjusted) {
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = MaterialTheme.colorScheme.primaryContainer
                                ) {
                                    Text(
                                        text = stringResource(R.string.label_adjusted),
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontWeight = FontWeight.Bold
                                        ),
                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }
                        }

                        Checkbox(
                            checked = block.isCompleted,
                            onCheckedChange = { onToggleComplete() },
                            colors = CheckboxDefaults.colors(
                                checkedColor = extended.healthAccent,
                                uncheckedColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f)
                            ),
                            modifier = Modifier.testTag("checkbox_${block.id}")
                        )
                    }

                    // Task Title
                    Text(
                        text = block.taskName,
                        style = MaterialTheme.typography.titleMedium.copy(
                            textDecoration = if (block.isCompleted) TextDecoration.LineThrough else TextDecoration.None
                        ),
                        color = MaterialTheme.colorScheme.onSurface
                    )

                    // Category, Energy Tag & AI Reasoning Toggle Pill
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        // Category Pill
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = catContainer
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = catIcon,
                                    contentDescription = null,
                                    tint = catAccent,
                                    modifier = Modifier.size(13.dp)
                                )
                                Text(
                                    text = block.category.label,
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = catAccent
                                )
                            }
                        }

                        // Energy Pill
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = energyColor.copy(alpha = 0.13f)
                        ) {
                            Text(
                                text = "${block.energyTag.shortTag} Energy",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = energyColor,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                            )
                        }

                        // AI Reasoning Badge Button
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = if (isReasoningExpanded) {
                                MaterialTheme.colorScheme.secondaryContainer
                            } else {
                                MaterialTheme.colorScheme.surfaceVariant
                            },
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .clickable(onClick = onToggleReasoning)
                                .testTag("reasoning_toggle_${block.id}")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.AutoAwesome,
                                    contentDescription = stringResource(R.string.cd_toggle_reasoning),
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(13.dp)
                                )
                                Text(
                                    text = stringResource(R.string.label_ai_reasoning),
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Icon(
                                    imageVector = if (isReasoningExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                        }
                    }

                    // Expandable AI Reasoning Drawer
                    AnimatedVisibility(visible = isReasoningExpanded) {
                        Surface(
                            shape = MaterialTheme.shapes.small,
                            color = MaterialTheme.colorScheme.background.copy(alpha = 0.78f),
                            border = BorderStroke(1.dp, extended.cardBorder)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 10.dp, vertical = 8.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.Top
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.AutoAwesome,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier
                                        .padding(top = 2.dp)
                                        .size(14.dp)
                                )
                                Text(
                                    text = block.aiReasoning,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun categoryStyle(category: TaskCategory): Triple<Color, Color, ImageVector> {
    val extended = LocalFlowDayColors.current
    return when (category) {
        TaskCategory.DEEP_WORK -> Triple(
            extended.deepWorkAccent,
            extended.deepWorkContainer,
            Icons.Rounded.LaptopMac
        )
        TaskCategory.HEALTH -> Triple(
            extended.healthAccent,
            extended.healthContainer,
            Icons.Rounded.FitnessCenter
        )
        TaskCategory.ERRANDS -> Triple(
            extended.errandsAccent,
            extended.errandsContainer,
            Icons.Rounded.LocalMall
        )
        TaskCategory.REST -> Triple(
            extended.restAccent,
            extended.restContainer,
            Icons.Rounded.SelfImprovement
        )
    }
}
