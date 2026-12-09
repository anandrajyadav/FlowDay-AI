package com.example.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoGraph
import androidx.compose.material.icons.rounded.Coffee
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.EventRepeat
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.DailySchedulePlan
import com.example.model.DeferredTask
import com.example.model.ReplanAction
import com.example.model.ReplanSummary
import com.example.model.ScheduleStatus
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalFlowDayColors
import java.util.Locale

@Composable
fun SummaryMetricsRow(
    plan: DailySchedulePlan,
    modifier: Modifier = Modifier
) {
    val extended = LocalFlowDayColors.current
    val feasibilityColor = when {
        plan.feasibilityScore >= 75 -> extended.successGreen
        plan.feasibilityScore >= 45 -> extended.warningAmberAccent
        else -> extended.dangerRedAccent
    }
    val animatedScore by animateFloatAsState(
        targetValue = (plan.feasibilityScore / 100f).coerceIn(0f, 1f),
        animationSpec = spring(stiffness = 220f),
        label = "feasibility_progress"
    )

    Row(
        modifier = modifier
            .fillMaxWidth()
            .testTag("summary_metrics_row"),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        MetricKpiCard(
            title = stringResource(R.string.metric_focus_hours),
            value = String.format(Locale.US, "%.1fh", plan.totalFocusHours),
            icon = Icons.Rounded.Psychology,
            accentColor = extended.deepWorkAccent,
            iconBgColor = extended.deepWorkContainer,
            modifier = Modifier
                .weight(1f)
                .testTag("metric_focus_card")
        )
        MetricKpiCard(
            title = stringResource(R.string.metric_break_buffer),
            value = String.format(Locale.US, "%.1fh", plan.breakBufferHours),
            icon = Icons.Rounded.Coffee,
            accentColor = extended.restAccent,
            iconBgColor = extended.restContainer,
            modifier = Modifier
                .weight(1f)
                .testTag("metric_buffer_card")
        )
        MetricKpiCard(
            title = stringResource(R.string.metric_feasibility),
            value = "${plan.feasibilityScore}%",
            icon = Icons.Rounded.AutoGraph,
            accentColor = feasibilityColor,
            iconBgColor = feasibilityColor.copy(alpha = 0.14f),
            progressFraction = animatedScore,
            modifier = Modifier
                .weight(1f)
                .testTag("metric_feasibility_card")
        )
    }
}

@Composable
private fun MetricKpiCard(
    title: String,
    value: String,
    icon: ImageVector,
    accentColor: Color,
    iconBgColor: Color,
    modifier: Modifier = Modifier,
    progressFraction: Float? = null
) {
    val extended = LocalFlowDayColors.current
    Surface(
        modifier = modifier,
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, extended.cardBorder),
        tonalElevation = 1.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(iconBgColor),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accentColor,
                    modifier = Modifier.size(16.dp)
                )
            }
            Text(
                text = value,
                style = MaterialTheme.typography.headlineSmall.copy(
                    fontFamily = JetBrainsMonoFontFamily,
                    fontWeight = FontWeight.Bold
                ),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1
            )
            Text(
                text = title,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (progressFraction != null) {
                LinearProgressIndicator(
                    progress = { progressFraction },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(4.dp)
                        .clip(RoundedCornerShape(999.dp)),
                    color = accentColor,
                    trackColor = accentColor.copy(alpha = 0.18f),
                    strokeCap = StrokeCap.Round
                )
            }
        }
    }
}

@Composable
fun CapacityOrInputWarningBanner(
    status: ScheduleStatus,
    warningTitle: String?,
    warningMessage: String?,
    modifier: Modifier = Modifier
) {
    if (status == ScheduleStatus.OPTIMAL && warningMessage.isNullOrBlank()) return

    val extended = LocalFlowDayColors.current
    val isInvalid = status == ScheduleStatus.INVALID_INPUT
    val accent = if (isInvalid) extended.dangerRedAccent else extended.warningAmberAccent
    val bg = if (isInvalid) extended.dangerRedContainer else extended.warningAmberContainer
    val onBg = if (isInvalid) extended.dangerRedOnContainer else extended.warningAmberOnContainer
    val icon = if (isInvalid) Icons.Rounded.ErrorOutline else Icons.Rounded.WarningAmber
    val defaultTitle = if (isInvalid) {
        "Input Warning"
    } else {
        "Capacity Overload Detected"
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("capacity_warning_banner"),
        shape = MaterialTheme.shapes.large,
        color = bg,
        border = BorderStroke(1.2.dp, accent.copy(alpha = 0.6f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.Top
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(accent.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(20.dp)
                )
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = warningTitle ?: defaultTitle,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = onBg
                )
                if (!warningMessage.isNullOrBlank()) {
                    Text(
                        text = warningMessage,
                        style = MaterialTheme.typography.bodyMedium,
                        color = onBg.copy(alpha = 0.92f)
                    )
                }
            }
        }
    }
}

@Composable
fun ReplanDiffSummaryCard(
    replanSummary: ReplanSummary,
    modifier: Modifier = Modifier
) {
    val extended = LocalFlowDayColors.current

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("replan_summary_card"),
        shape = MaterialTheme.shapes.large,
        color = extended.deepWorkContainer.copy(alpha = 0.65f),
        border = BorderStroke(1.dp, extended.deepWorkAccent.copy(alpha = 0.45f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.SwapHoriz,
                    contentDescription = null,
                    tint = extended.deepWorkAccent,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = stringResource(R.string.section_replan_summary_title),
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            Text(
                text = replanSummary.headline,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface
            )

            replanSummary.changes.forEach { change ->
                val badgeColor = when (change.action) {
                    ReplanAction.COMPRESSED -> extended.warningAmberAccent
                    ReplanAction.RESCHEDULED -> extended.deepWorkAccent
                    ReplanAction.DEFERRED -> extended.dangerRedAccent
                    ReplanAction.KEPT -> extended.healthAccent
                }
                Surface(
                    shape = MaterialTheme.shapes.small,
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f),
                    border = BorderStroke(1.dp, extended.cardBorder)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = badgeColor.copy(alpha = 0.14f)
                            ) {
                                Text(
                                    text = change.action.label.uppercase(Locale.US),
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFamily = JetBrainsMonoFontFamily,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = badgeColor,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                            Text(
                                text = change.taskName,
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        if (change.detail.isNotBlank()) {
                            Text(
                                text = change.detail,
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

@Composable
fun DeferredTasksCard(
    deferredTasks: List<DeferredTask>,
    modifier: Modifier = Modifier
) {
    if (deferredTasks.isEmpty()) return
    val extended = LocalFlowDayColors.current

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("deferred_tasks_card"),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, extended.warningAmberAccent.copy(alpha = 0.45f)),
        tonalElevation = 1.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.EventRepeat,
                    contentDescription = null,
                    tint = extended.warningAmberAccent,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = "${stringResource(R.string.section_deferred_title)} (${deferredTasks.size})",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            deferredTasks.forEach { task ->
                Surface(
                    shape = MaterialTheme.shapes.small,
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = task.taskName,
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = formatDurationShort(task.estimatedMinutes),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontWeight = FontWeight.SemiBold
                                ),
                                color = extended.warningAmberAccent
                            )
                        }
                        Text(
                            text = task.reason,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

fun formatDurationShort(minutes: Int): String {
    val hrs = minutes / 60
    val mins = minutes % 60
    return when {
        hrs > 0 && mins > 0 -> "${hrs}h ${mins}m"
        hrs > 0 -> "${hrs}h"
        else -> "${mins}m"
    }
}
