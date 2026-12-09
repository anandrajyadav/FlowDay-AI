package com.example.data

import android.util.Log
import com.example.model.DailySchedulePlan
import com.example.model.DeferredTask
import com.example.model.EnergyLevel
import com.example.model.ReplanAction
import com.example.model.ReplanChange
import com.example.model.ReplanSummary
import com.example.model.ScheduleBlock
import com.example.model.ScheduleStatus
import com.example.model.TaskCategory
import com.example.model.UserProfileMode
import com.example.model.formatTime12Hour
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONArray
import org.json.JSONObject
import java.util.Locale

private const val TAG = "FlowDayAiRepository"
private const val PRIMARY_MODEL = "gemini-4-hydrogen"
private const val FALLBACK_MODEL = "gemini-3.5-flash-lite"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded",
)

class FlowDayAiRepository {

    private val scheduleResponseSchema: Schema = Schema.obj(
        properties = mapOf(
            "status" to Schema.enumeration(
                values = listOf("OPTIMAL", "OVERLOADED", "INVALID_INPUT"),
                description = "OPTIMAL if tasks fit comfortably with breaks; OVERLOADED if requested work exceeds realistic available awake hours and items had to be deferred or heavily compressed; INVALID_INPUT if input is gibberish, nonsensical, or contains no actionable tasks."
            ),
            "summaryHeadline" to Schema.string(
                description = "Concise one-sentence summary of the generated plan or diagnosis."
            ),
            "warningTitle" to Schema.string(
                description = "Short warning title if status is OVERLOADED or INVALID_INPUT, otherwise null.",
                nullable = true
            ),
            "warningMessage" to Schema.string(
                description = "Clear, empathetic explanation of capacity overload (comparing requested hours vs available hours and what was deferred) or why the input could not be scheduled. Null when OPTIMAL.",
                nullable = true
            ),
            "totalFocusHours" to Schema.double(
                description = "Total hours scheduled for DEEP_WORK blocks (rounded to 1 decimal)."
            ),
            "breakBufferHours" to Schema.double(
                description = "Total hours allocated to REST, meals, and buffer transitions (rounded to 1 decimal)."
            ),
            "feasibilityScore" to Schema.integer(
                description = "Realistic schedule feasibility percentage from 0 to 100."
            ),
            "blocks" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "startTime" to Schema.string(description = "Start time formatted like '09:00 AM'"),
                        "endTime" to Schema.string(description = "End time formatted like '10:30 AM'"),
                        "durationMinutes" to Schema.integer(description = "Duration of the block in minutes"),
                        "taskName" to Schema.string(description = "Clear, actionable title of the block"),
                        "category" to Schema.enumeration(
                            values = listOf("DEEP_WORK", "HEALTH", "ERRANDS", "REST"),
                            description = "Category of the time block"
                        ),
                        "energyTag" to Schema.enumeration(
                            values = listOf("HIGH", "MEDIUM", "LOW"),
                            description = "Energy intensity required for this block"
                        ),
                        "aiReasoning" to Schema.string(
                            description = "Specific 1-2 sentence explanation of why this block was scheduled in this exact time slot based on energy, deadlines, or recovery."
                        ),
                        "isAdjusted" to Schema.boolean(
                            description = "True if this block was newly moved, shortened, or adjusted during a re-plan; false otherwise."
                        )
                    )
                ),
                description = "Chronological, non-overlapping daily timeline blocks within Wake and Sleep hours. Empty array only if INVALID_INPUT."
            ),
            "deferredTasks" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "taskName" to Schema.string(description = "Name of the deferred task"),
                        "estimatedMinutes" to Schema.integer(description = "Estimated duration in minutes"),
                        "reason" to Schema.string(description = "Clear reason why this task was moved to tomorrow or trimmed")
                    )
                ),
                description = "Tasks that could not realistically fit today and were moved to tomorrow."
            ),
            "replanSummary" to Schema.obj(
                properties = mapOf(
                    "headline" to Schema.string(description = "Short overview of how the day was re-balanced after the disruption"),
                    "changes" to Schema.array(
                        items = Schema.obj(
                            properties = mapOf(
                                "action" to Schema.enumeration(
                                    values = listOf("COMPRESSED", "RESCHEDULED", "DEFERRED", "KEPT"),
                                    description = "Type of adjustment applied"
                                ),
                                "taskName" to Schema.string(description = "Task affected"),
                                "detail" to Schema.string(description = "Concise explanation of what changed and why")
                            )
                        )
                    )
                ),
                description = "Populated ONLY during a re-plan request; omit on initial schedule generation."
            )
        ),
        optionalProperties = listOf("warningTitle", "warningMessage", "replanSummary")
    )

    private val systemPrompt = content {
        text(
            """
            You are FlowDay AI, an empathetic, pragmatic, human-centric daily routine architect.
            Your goal is to convert plain-English brain dumps into realistic, energy-aligned daily timelines with zero overlapping time blocks.

            Core Planning Rules:
            1. Strictly stay between the user's Wake Time and Sleep Time.
            2. Match cognitive load to the user's stated Energy Level and any energy notes (e.g., "low energy in the afternoon" -> schedule DEEP_WORK earlier and ERRANDS/REST/HEALTH in the afternoon).
            3. Always include realistic transition buffers, meals, and short recovery breaks (REST) so humans don't burn out.
            4. Capacity Overload Detection (CRITICAL):
               - Calculate the total requested task duration plus essential meals/rest.
               - If requested tasks exceed ~85% of the available awake window (for example, 12-15 hours of work squeezed into a 10-12 hour window, or 14 hours in an 8-hour day), DO NOT create an impossible back-to-back schedule with zero rest.
               - Instead, set status = "OVERLOADED", fill warningTitle and warningMessage clearly stating the requested vs. available hours, schedule the highest-priority tasks realistically with breaks inside `blocks`, and place the overflow tasks into `deferredTasks` with clear reasons!
            5. Invalid / Gibberish Input Detection (CRITICAL):
               - If the brain dump is nonsensical, random letters, gibberish, or has no recognizable tasks/goals, set status = "INVALID_INPUT", leave `blocks` empty, set feasibilityScore = 0, and explain gently in warningTitle and warningMessage what the user should enter.
            6. Every scheduled block must have a crisp, tailored `aiReasoning` explaining why it sits in that exact slot.
            7. Keep `blocks` strictly sorted in chronological order without overlaps.
            """.trimIndent()
        )
    }

    private fun buildGenerationConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = scheduleResponseSchema
        maxOutputTokens = 8192
        temperature = 0.3f
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private val primaryModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = PRIMARY_MODEL,
            generationConfig = buildGenerationConfig(ThinkingLevel.LOW),
            systemInstruction = systemPrompt
        )
    }

    private val fallbackModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = FALLBACK_MODEL,
            generationConfig = buildGenerationConfig(ThinkingLevel.MINIMAL),
            systemInstruction = systemPrompt
        )
    }

    suspend fun generateSchedule(
        brainDump: String,
        profileMode: UserProfileMode,
        energyLevel: EnergyLevel,
        wakeHour: Int,
        wakeMinute: Int,
        sleepHour: Int,
        sleepMinute: Int,
        availableAwakeHours: Double
    ): DailySchedulePlan {
        val wakeStr = formatTime12Hour(wakeHour, wakeMinute)
        val sleepStr = formatTime12Hour(sleepHour, sleepMinute)
        val hoursFormatted = String.format(Locale.US, "%.1f", availableAwakeHours)

        val prompt = """
            Generate an adaptive daily routine from the following input:
            - Profile / Mode: ${profileMode.label} (${profileMode.subtitle})
            - Current Energy Level: ${energyLevel.label}
            - Wake Time: $wakeStr
            - Sleep Time: $sleepStr
            - Total Available Awake Window: $hoursFormatted hours

            User's Brain Dump:
            "$brainDump"

            Produce a clean, non-overlapping schedule in the required JSON schema.
            Omit `replanSummary` since this is an initial schedule generation.
            Set `isAdjusted = false` on all blocks.
        """.trimIndent()

        val rawJson = streamJsonWithFallback(prompt)
        return parseSchedulePlan(rawJson, preserveCompletionIds = emptySet())
    }

    suspend fun rebalanceSchedule(
        currentPlan: DailySchedulePlan,
        disruption: String,
        brainDump: String,
        profileMode: UserProfileMode,
        energyLevel: EnergyLevel,
        wakeHour: Int,
        wakeMinute: Int,
        sleepHour: Int,
        sleepMinute: Int,
        availableAwakeHours: Double
    ): DailySchedulePlan {
        val wakeStr = formatTime12Hour(wakeHour, wakeMinute)
        val sleepStr = formatTime12Hour(sleepHour, sleepMinute)
        val hoursFormatted = String.format(Locale.US, "%.1f", availableAwakeHours)

        val currentBlocksSummary = buildString {
            currentPlan.blocks.forEachIndexed { index, block ->
                val stateLabel = if (block.isCompleted) "[COMPLETED - KEEP]" else "[PENDING]"
                appendLine("${index + 1}. ${block.startTime} - ${block.endTime} (${block.durationMinutes}m) | ${block.taskName} | ${block.category.name} | $stateLabel")
            }
        }

        val deferredSummary = if (currentPlan.deferredTasks.isEmpty()) {
            "None"
        } else {
            currentPlan.deferredTasks.joinToString("; ") { "${it.taskName} (${it.estimatedMinutes}m)" }
        }

        val completedTaskNames = currentPlan.blocks
            .filter { it.isCompleted }
            .map { it.taskName.trim().lowercase(Locale.US) }
            .toSet()

        val prompt = """
            The user fell behind or experienced a schedule disruption and needs you to RE-BALANCE their remaining day!

            Context:
            - Profile / Mode: ${profileMode.label}
            - Energy Level: ${energyLevel.label}
            - Wake Time: $wakeStr | Sleep Time: $sleepStr ($hoursFormatted awake hrs)
            - Original Brain Dump: "$brainDump"

            Current Schedule:
            $currentBlocksSummary
            Previously Deferred Tasks: $deferredSummary

            Disruption / What Changed:
            "$disruption"

            Re-Planning Instructions:
            1. Keep any [COMPLETED - KEEP] blocks in the timeline as completed history.
            2. Dynamically compress, reschedule, or defer non-urgent [PENDING] tasks to tomorrow inside `deferredTasks` to accommodate the disruption realistically within the Wake–Sleep window.
            3. Mark newly moved, shortened, or added blocks with `isAdjusted = true`.
            4. Populate `replanSummary` with a clear `headline` and itemized `changes` explaining exactly WHAT changed and WHY (using COMPRESSED, RESCHEDULED, DEFERRED, or KEPT).
            5. If the disruption creates an overload where tasks must move to tomorrow, set status = "OVERLOADED" and explain clearly in `warningTitle` & `warningMessage`.
        """.trimIndent()

        val rawJson = streamJsonWithFallback(prompt)
        return parseSchedulePlan(rawJson, preserveCompletionIds = completedTaskNames)
    }

    private suspend fun streamJsonWithFallback(prompt: String): String {
        val raw = runWithFallback { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                }
            }
            buffer.toString()
        }
        if (raw.isBlank()) {
            throw IllegalStateException("FlowDay AI returned an empty response. Please try again.")
        }
        return raw
    }

    private suspend fun <T> runWithFallback(
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primaryModel) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model ($PRIMARY_MODEL) timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back to $FALLBACK_MODEL", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary model ($PRIMARY_MODEL) hit transient error; falling back to $FALLBACK_MODEL", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallbackModel) }
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase(Locale.US)
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    private fun parseSchedulePlan(
        jsonString: String,
        preserveCompletionIds: Set<String>
    ): DailySchedulePlan {
        val root = JSONObject(jsonString)

        val status = ScheduleStatus.fromKey(root.optString("status", "OPTIMAL"))
        val summaryHeadline = root.optString("summaryHeadline", "Your adaptive routine is ready.")
        val warningTitle = root.optStringOrNull("warningTitle")
        val warningMessage = root.optStringOrNull("warningMessage")
        val totalFocusHours = root.optDouble("totalFocusHours", 0.0).coerceAtLeast(0.0)
        val breakBufferHours = root.optDouble("breakBufferHours", 0.0).coerceAtLeast(0.0)
        val feasibilityScore = root.optInt("feasibilityScore", 80).coerceIn(0, 100)

        val blocksArray = root.optJSONArray("blocks") ?: JSONArray()
        val blocks = buildList {
            for (i in 0 until blocksArray.length()) {
                val obj = blocksArray.optJSONObject(i) ?: continue
                val taskName = obj.optString("taskName", "Scheduled Task").trim()
                val startTime = obj.optString("startTime", "").trim()
                val endTime = obj.optString("endTime", "").trim()
                val durationMinutes = obj.optInt("durationMinutes", 30).coerceAtLeast(5)
                val category = TaskCategory.fromKey(obj.optString("category"))
                val energyTag = EnergyLevel.fromKey(obj.optString("energyTag"))
                val aiReasoning = obj.optString("aiReasoning", "Placed to balance your focus and energy curve.").trim()
                val isAdjusted = obj.optBoolean("isAdjusted", false)
                val wasCompleted = preserveCompletionIds.contains(taskName.lowercase(Locale.US))

                add(
                    ScheduleBlock(
                        id = "block_${i}_${startTime.filter { it.isLetterOrDigit() }}_${taskName.hashCode()}",
                        startTime = startTime,
                        endTime = endTime,
                        durationMinutes = durationMinutes,
                        taskName = taskName,
                        category = category,
                        energyTag = energyTag,
                        aiReasoning = aiReasoning,
                        isCompleted = wasCompleted,
                        isAdjusted = isAdjusted
                    )
                )
            }
        }

        val deferredArray = root.optJSONArray("deferredTasks") ?: JSONArray()
        val deferredTasks = buildList {
            for (i in 0 until deferredArray.length()) {
                val obj = deferredArray.optJSONObject(i) ?: continue
                val name = obj.optString("taskName", "").trim()
                if (name.isBlank()) continue
                add(
                    DeferredTask(
                        taskName = name,
                        estimatedMinutes = obj.optInt("estimatedMinutes", 30).coerceAtLeast(5),
                        reason = obj.optString("reason", "Deferred to protect realistic daily capacity.").trim()
                    )
                )
            }
        }

        val replanSummaryObj = root.optJSONObject("replanSummary")
        val replanSummary = replanSummaryObj?.let { summaryJson ->
            val headline = summaryJson.optString("headline", "").trim()
            val changesArray = summaryJson.optJSONArray("changes") ?: JSONArray()
            val changes = buildList {
                for (i in 0 until changesArray.length()) {
                    val item = changesArray.optJSONObject(i) ?: continue
                    val taskName = item.optString("taskName", "").trim()
                    val detail = item.optString("detail", "").trim()
                    if (taskName.isBlank() && detail.isBlank()) continue
                    add(
                        ReplanChange(
                            action = ReplanAction.fromKey(item.optString("action")),
                            taskName = taskName.ifBlank { "Schedule" },
                            detail = detail
                        )
                    )
                }
            }
            if (headline.isNotBlank() || changes.isNotEmpty()) {
                ReplanSummary(
                    headline = headline.ifBlank { "Schedule re-balanced for your updated day." },
                    changes = changes
                )
            } else {
                null
            }
        }

        return DailySchedulePlan(
            status = status,
            summaryHeadline = summaryHeadline,
            warningTitle = warningTitle,
            warningMessage = warningMessage,
            totalFocusHours = totalFocusHours,
            breakBufferHours = breakBufferHours,
            feasibilityScore = feasibilityScore,
            blocks = blocks,
            deferredTasks = deferredTasks,
            replanSummary = replanSummary
        )
    }

    private fun JSONObject.optStringOrNull(key: String): String? {
        if (!has(key) || isNull(key)) return null
        val value = optString(key, "").trim()
        return value.takeIf { it.isNotEmpty() && !it.equals("null", ignoreCase = true) }
    }
}
