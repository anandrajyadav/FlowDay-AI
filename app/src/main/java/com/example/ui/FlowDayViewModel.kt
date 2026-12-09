package com.example.ui

import android.content.Context
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.FlowDayAiRepository
import com.example.data.FlowDayPreferencesStore
import com.example.model.DailySchedulePlan
import com.example.model.EnergyLevel
import com.example.model.FlowDayUiState
import com.example.model.MobileWorkspaceTab
import com.example.model.SamplePreset
import com.example.model.ScheduleStatus
import com.example.model.ScheduleUiState
import com.example.model.UserProfileMode
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

private const val TAG = "FlowDayViewModel"

class FlowDayViewModel(
    private val aiRepository: FlowDayAiRepository,
    private val preferencesStore: FlowDayPreferencesStore
) : ViewModel() {

    private val _uiState = MutableStateFlow(FlowDayUiState())
    val uiState: StateFlow<FlowDayUiState> = _uiState.asStateFlow()

    private var activeAiJob: Job? = null

    init {
        viewModelScope.launch {
            val restored = preferencesStore.loadState()
            if (restored != null) {
                _uiState.update { current ->
                    current.copy(
                        brainDump = restored.brainDump,
                        profileMode = restored.profileMode,
                        energyLevel = restored.energyLevel,
                        wakeHour = restored.wakeHour,
                        wakeMinute = restored.wakeMinute,
                        sleepHour = restored.sleepHour,
                        sleepMinute = restored.sleepMinute,
                        scheduleState = restored.cachedPlan?.let { ScheduleUiState.Success(it) }
                            ?: ScheduleUiState.Empty
                    )
                }
            }
        }
    }

    fun onBrainDumpChanged(text: String) {
        _uiState.update { it.copy(brainDump = text, activePresetId = null) }
    }

    fun onProfileModeSelected(mode: UserProfileMode) {
        _uiState.update { it.copy(profileMode = mode) }
        persistCurrentState()
    }

    fun onEnergyLevelSelected(level: EnergyLevel) {
        _uiState.update { it.copy(energyLevel = level) }
        persistCurrentState()
    }

    fun onWakeTimeSelected(hour: Int, minute: Int) {
        _uiState.update { it.copy(wakeHour = hour, wakeMinute = minute) }
        persistCurrentState()
    }

    fun onSleepTimeSelected(hour: Int, minute: Int) {
        _uiState.update { it.copy(sleepHour = hour, sleepMinute = minute) }
        persistCurrentState()
    }

    fun onDisruptionInputChanged(text: String) {
        _uiState.update { it.copy(disruptionInput = text) }
    }

    fun onQuickDisruptionSelected(suggestion: String) {
        _uiState.update { it.copy(disruptionInput = suggestion) }
    }

    fun onMobileTabSelected(tab: MobileWorkspaceTab) {
        _uiState.update { it.copy(mobileTab = tab) }
    }

    fun toggleBlockReasoning(blockId: String) {
        _uiState.update { current ->
            val updated = if (blockId in current.expandedReasoningIds) {
                current.expandedReasoningIds - blockId
            } else {
                current.expandedReasoningIds + blockId
            }
            current.copy(expandedReasoningIds = updated)
        }
    }

    fun toggleBlockCompletion(blockId: String) {
        val currentPlan = _uiState.value.currentPlan ?: return
        val updatedBlocks = currentPlan.blocks.map { block ->
            if (block.id == blockId) block.copy(isCompleted = !block.isCompleted) else block
        }
        val updatedPlan = currentPlan.copy(blocks = updatedBlocks)
        _uiState.update { current ->
            current.copy(scheduleState = ScheduleUiState.Success(updatedPlan))
        }
        persistCurrentState()
    }

    fun applySamplePreset(preset: SamplePreset) {
        _uiState.update { current ->
            current.copy(
                brainDump = preset.brainDump,
                profileMode = preset.profileMode,
                energyLevel = preset.energyLevel,
                wakeHour = preset.wakeHour,
                wakeMinute = preset.wakeMinute,
                sleepHour = preset.sleepHour,
                sleepMinute = preset.sleepMinute,
                disruptionInput = "",
                activePresetId = preset.id
            )
        }
        generateSchedule()
    }

    fun clearPlanAndReset() {
        activeAiJob?.cancel()
        _uiState.update { current ->
            current.copy(
                brainDump = "",
                disruptionInput = "",
                activePresetId = null,
                scheduleState = ScheduleUiState.Empty,
                mobileTab = MobileWorkspaceTab.PLAN,
                expandedReasoningIds = emptySet()
            )
        }
        persistCurrentState()
    }

    fun generateSchedule() {
        val snapshot = _uiState.value
        val trimmedInput = snapshot.brainDump.trim()

        val localValidationWarning = validateBrainDumpLocally(trimmedInput, snapshot.availableAwakeHours)
        if (localValidationWarning != null) {
            _uiState.update {
                it.copy(
                    scheduleState = ScheduleUiState.Success(localValidationWarning),
                    mobileTab = MobileWorkspaceTab.TIMELINE
                )
            }
            return
        }

        activeAiJob?.cancel()
        activeAiJob = viewModelScope.launch {
            _uiState.update {
                it.copy(
                    scheduleState = ScheduleUiState.Loading(
                        isReplan = false,
                        previousPlan = it.currentPlan
                    ),
                    mobileTab = MobileWorkspaceTab.TIMELINE
                )
            }
            try {
                val plan = aiRepository.generateSchedule(
                    brainDump = trimmedInput,
                    profileMode = snapshot.profileMode,
                    energyLevel = snapshot.energyLevel,
                    wakeHour = snapshot.wakeHour,
                    wakeMinute = snapshot.wakeMinute,
                    sleepHour = snapshot.sleepHour,
                    sleepMinute = snapshot.sleepMinute,
                    availableAwakeHours = snapshot.availableAwakeHours
                )
                _uiState.update {
                    it.copy(
                        scheduleState = ScheduleUiState.Success(plan),
                        expandedReasoningIds = plan.blocks.take(2).map { b -> b.id }.toSet()
                    )
                }
                persistCurrentState()
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Schedule generation timed out after fallback attempt", e)
                _uiState.update {
                    it.copy(
                        scheduleState = ScheduleUiState.Error(
                            message = "Schedule generation timed out. Please try again.",
                            previousPlan = it.currentPlan
                        )
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Schedule generation failed", e)
                _uiState.update {
                    it.copy(
                        scheduleState = ScheduleUiState.Error(
                            message = e.localizedMessage ?: "Couldn't generate schedule. Please check your connection and try again.",
                            previousPlan = it.currentPlan
                        )
                    )
                }
            }
        }
    }

    fun rebalanceSchedule() {
        val snapshot = _uiState.value
        val currentPlan = snapshot.currentPlan ?: return
        val disruption = snapshot.disruptionInput.trim()

        if (disruption.length < 3 || !disruption.any { it.isLetter() }) {
            _uiState.update {
                it.copy(
                    scheduleState = ScheduleUiState.Error(
                        message = "Tell FlowDay what changed (for example, \"Lost 2 hours in the morning\" or \"Errand at 3 PM\") before re-balancing.",
                        previousPlan = currentPlan
                    ),
                    mobileTab = MobileWorkspaceTab.TIMELINE
                )
            }
            return
        }

        activeAiJob?.cancel()
        activeAiJob = viewModelScope.launch {
            _uiState.update {
                it.copy(
                    scheduleState = ScheduleUiState.Loading(
                        isReplan = true,
                        previousPlan = currentPlan
                    ),
                    mobileTab = MobileWorkspaceTab.TIMELINE
                )
            }
            try {
                val updatedPlan = aiRepository.rebalanceSchedule(
                    currentPlan = currentPlan,
                    disruption = disruption,
                    brainDump = snapshot.brainDump.trim(),
                    profileMode = snapshot.profileMode,
                    energyLevel = snapshot.energyLevel,
                    wakeHour = snapshot.wakeHour,
                    wakeMinute = snapshot.wakeMinute,
                    sleepHour = snapshot.sleepHour,
                    sleepMinute = snapshot.sleepMinute,
                    availableAwakeHours = snapshot.availableAwakeHours
                )
                _uiState.update {
                    it.copy(
                        scheduleState = ScheduleUiState.Success(updatedPlan),
                        disruptionInput = "",
                        expandedReasoningIds = updatedPlan.blocks
                            .filter { b -> b.isAdjusted }
                            .take(3)
                            .map { b -> b.id }
                            .toSet()
                    )
                }
                persistCurrentState()
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Schedule rebalance timed out after fallback attempt", e)
                _uiState.update {
                    it.copy(
                        scheduleState = ScheduleUiState.Error(
                            message = "Re-balancing timed out. Your previous schedule is intact — please try again.",
                            previousPlan = currentPlan
                        )
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Schedule rebalance failed", e)
                _uiState.update {
                    it.copy(
                        scheduleState = ScheduleUiState.Error(
                            message = e.localizedMessage ?: "Couldn't re-balance right now. Please try again.",
                            previousPlan = currentPlan
                        )
                    )
                }
            }
        }
    }

    private fun validateBrainDumpLocally(input: String, awakeHours: Double): DailySchedulePlan? {
        if (input.isBlank()) {
            return DailySchedulePlan(
                status = ScheduleStatus.INVALID_INPUT,
                summaryHeadline = "No tasks entered yet.",
                warningTitle = "Input Warning: Empty Brain Dump",
                warningMessage = "Describe at least one task, goal, or appointment in plain English (or tap a 1-click sample preset above) so FlowDay AI can craft a realistic timeline."
            )
        }

        val lettersOnly = input.filter { it.isLetter() }
        val uniqueChars = lettersOnly.lowercase().toSet()
        val hasVowels = lettersOnly.lowercase().any { it in "aeiouy" }
        val looksLikeKeySmash = lettersOnly.length < 4 ||
            uniqueChars.size <= 2 ||
            (!hasVowels && lettersOnly.length >= 5)

        if (looksLikeKeySmash) {
            return DailySchedulePlan(
                status = ScheduleStatus.INVALID_INPUT,
                summaryHeadline = "Input doesn't look like recognizable tasks.",
                warningTitle = "Input Warning: Unclear Brain Dump",
                warningMessage = "FlowDay AI couldn't recognize actionable tasks in \"$input\". Try listing real activities with rough durations—for example, \"Finish essay 2 hrs, gym 45 mins, cook dinner\"."
            )
        }

        if (awakeHours < 2.0) {
            return DailySchedulePlan(
                status = ScheduleStatus.OVERLOADED,
                summaryHeadline = "Available wake-to-sleep window is too short.",
                warningTitle = "Capacity Warning: Very Short Day Window",
                warningMessage = "Your selected wake and sleep times leave less than 2 hours in your day. Adjust Wake or Sleep hours so FlowDay AI can build a healthy schedule."
            )
        }

        return null
    }

    private fun persistCurrentState() {
        val state = _uiState.value
        viewModelScope.launch {
            preferencesStore.saveState(
                brainDump = state.brainDump,
                profileMode = state.profileMode,
                energyLevel = state.energyLevel,
                wakeHour = state.wakeHour,
                wakeMinute = state.wakeMinute,
                sleepHour = state.sleepHour,
                sleepMinute = state.sleepMinute,
                plan = state.currentPlan
            )
        }
    }

    class Factory(private val appContext: Context) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return FlowDayViewModel(
                aiRepository = FlowDayAiRepository(),
                preferencesStore = FlowDayPreferencesStore(appContext.applicationContext)
            ) as T
        }
    }
}
