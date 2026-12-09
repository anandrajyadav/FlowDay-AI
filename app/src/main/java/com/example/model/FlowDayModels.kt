package com.example.model

import java.util.Locale

enum class UserProfileMode(val label: String, val subtitle: String) {
    STUDENT("Student", "Classes, study blocks & exams"),
    PROFESSIONAL("Working Pro", "Deep work, meetings & focus"),
    HOME_ROUTINE("Home Routine", "Chores, meals, wellness & rest");

    companion object {
        fun fromKey(key: String?): UserProfileMode =
            entries.firstOrNull { it.name.equals(key, ignoreCase = true) } ?: PROFESSIONAL
    }
}

enum class EnergyLevel(val label: String, val shortTag: String) {
    HIGH("High Energy", "High"),
    MEDIUM("Medium Energy", "Medium"),
    LOW("Low Energy", "Low");

    companion object {
        fun fromKey(key: String?): EnergyLevel =
            entries.firstOrNull { it.name.equals(key, ignoreCase = true) } ?: MEDIUM
    }
}

enum class TaskCategory(val label: String) {
    DEEP_WORK("Deep Work"),
    HEALTH("Health"),
    ERRANDS("Errands"),
    REST("Rest");

    companion object {
        fun fromKey(key: String?): TaskCategory {
            val normalized = key?.trim()?.uppercase(Locale.US)?.replace(" ", "_")
            return entries.firstOrNull { it.name == normalized } ?: DEEP_WORK
        }
    }
}

enum class ScheduleStatus {
    OPTIMAL,
    OVERLOADED,
    INVALID_INPUT;

    companion object {
        fun fromKey(key: String?): ScheduleStatus =
            entries.firstOrNull { it.name.equals(key?.trim(), ignoreCase = true) } ?: OPTIMAL
    }
}

enum class ReplanAction(val label: String) {
    COMPRESSED("Compressed"),
    RESCHEDULED("Rescheduled"),
    DEFERRED("Moved to Tomorrow"),
    KEPT("Kept Intact");

    companion object {
        fun fromKey(key: String?): ReplanAction =
            entries.firstOrNull { it.name.equals(key?.trim(), ignoreCase = true) } ?: RESCHEDULED
    }
}

data class ScheduleBlock(
    val id: String,
    val startTime: String,
    val endTime: String,
    val durationMinutes: Int,
    val taskName: String,
    val category: TaskCategory,
    val energyTag: EnergyLevel,
    val aiReasoning: String,
    val isCompleted: Boolean = false,
    val isAdjusted: Boolean = false
)

data class DeferredTask(
    val taskName: String,
    val estimatedMinutes: Int,
    val reason: String
)

data class ReplanChange(
    val action: ReplanAction,
    val taskName: String,
    val detail: String
)

data class ReplanSummary(
    val headline: String,
    val changes: List<ReplanChange>
)

data class DailySchedulePlan(
    val status: ScheduleStatus,
    val summaryHeadline: String,
    val warningTitle: String? = null,
    val warningMessage: String? = null,
    val totalFocusHours: Double = 0.0,
    val breakBufferHours: Double = 0.0,
    val feasibilityScore: Int = 0,
    val blocks: List<ScheduleBlock> = emptyList(),
    val deferredTasks: List<DeferredTask> = emptyList(),
    val replanSummary: ReplanSummary? = null
) {
    val completedCount: Int
        get() = blocks.count { it.isCompleted }

    val completionRatio: Float
        get() = if (blocks.isEmpty()) 0f else completedCount.toFloat() / blocks.size.toFloat()
}

data class SamplePreset(
    val id: String,
    val title: String,
    val badge: String,
    val profileMode: UserProfileMode,
    val energyLevel: EnergyLevel,
    val wakeHour: Int,
    val wakeMinute: Int,
    val sleepHour: Int,
    val sleepMinute: Int,
    val brainDump: String
)

object FlowDayPresets {
    val overloadedStudentDay = SamplePreset(
        id = "overloaded_student",
        title = "Overloaded Student Day",
        badge = "Tests overload",
        profileMode = UserProfileMode.STUDENT,
        energyLevel = EnergyLevel.MEDIUM,
        wakeHour = 9,
        wakeMinute = 0,
        sleepHour = 21,
        sleepMinute = 0,
        brainDump = "Write 2000-word history essay (4 hrs), study for calculus midterm (3.5 hrs), complete CS lab project (3 hrs), attend 11 AM seminar (1.5 hrs), hit the gym (1 hr), grocery shopping (1 hr), cook dinner (1 hr), and organize lecture notes (1.5 hrs). Feeling low energy after 3 PM and need short breaks so I don't burn out."
    )

    val lateStartWorkday = SamplePreset(
        id = "late_start_workday",
        title = "Late Start Workday",
        badge = "Late recovery",
        profileMode = UserProfileMode.PROFESSIONAL,
        energyLevel = EnergyLevel.LOW,
        wakeHour = 10,
        wakeMinute = 30,
        sleepHour = 22,
        sleepMinute = 30,
        brainDump = "Overslept a bit! Need to finish Q3 product spec (2 hrs), clear urgent client emails (45 mins), join team sync at 11:30 AM (30 mins), prepare slides for 4 PM review (1.5 hrs), quick 30-min mobility workout, pick up dry cleaning, and cook a simple dinner. Sluggish this morning, peak focus usually hits right after lunch."
    )

    val all: List<SamplePreset> = listOf(overloadedStudentDay, lateStartWorkday)

    val quickDisruptions: List<String> = listOf(
        "Lost 2 hours in the morning",
        "Unexpected errand at 3 PM (1 hr)",
        "Energy crashed early — need lighter afternoon",
        "Meeting ran 45 mins over"
    )
}

sealed interface ScheduleUiState {
    data object Empty : ScheduleUiState
    data class Loading(val isReplan: Boolean, val previousPlan: DailySchedulePlan? = null) : ScheduleUiState
    data class Success(val plan: DailySchedulePlan) : ScheduleUiState
    data class Error(val message: String, val previousPlan: DailySchedulePlan? = null) : ScheduleUiState
}

enum class MobileWorkspaceTab(val label: String) {
    PLAN("Plan"),
    TIMELINE("Timeline")
}

data class FlowDayUiState(
    val brainDump: String = "",
    val profileMode: UserProfileMode = UserProfileMode.PROFESSIONAL,
    val energyLevel: EnergyLevel = EnergyLevel.MEDIUM,
    val wakeHour: Int = 7,
    val wakeMinute: Int = 30,
    val sleepHour: Int = 23,
    val sleepMinute: Int = 0,
    val disruptionInput: String = "",
    val activePresetId: String? = null,
    val scheduleState: ScheduleUiState = ScheduleUiState.Empty,
    val mobileTab: MobileWorkspaceTab = MobileWorkspaceTab.PLAN,
    val expandedReasoningIds: Set<String> = emptySet()
) {
    val currentPlan: DailySchedulePlan?
        get() = when (val state = scheduleState) {
            is ScheduleUiState.Success -> state.plan
            is ScheduleUiState.Loading -> state.previousPlan
            is ScheduleUiState.Error -> state.previousPlan
            ScheduleUiState.Empty -> null
        }

    val isLoading: Boolean
        get() = scheduleState is ScheduleUiState.Loading

    val availableAwakeHours: Double
        get() {
            val wakeTotal = wakeHour * 60 + wakeMinute
            var sleepTotal = sleepHour * 60 + sleepMinute
            if (sleepTotal <= wakeTotal) {
                sleepTotal += 24 * 60
            }
            return (sleepTotal - wakeTotal) / 60.0
        }
}

fun formatTime12Hour(hour24: Int, minute: Int): String {
    val period = if (hour24 < 12) "AM" else "PM"
    val displayHour = when {
        hour24 == 0 -> 12
        hour24 > 12 -> hour24 - 12
        else -> hour24
    }
    return String.format(Locale.US, "%d:%02d %s", displayHour, minute, period)
}
