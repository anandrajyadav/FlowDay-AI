package com.example.data

import android.content.Context
import android.util.Log
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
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
import kotlinx.coroutines.flow.first
import org.json.JSONArray
import org.json.JSONObject

private const val TAG = "FlowDayPrefsStore"
private val Context.flowDayDataStore: DataStore<Preferences> by preferencesDataStore(name = "flowday_preferences")

data class RestoredFlowDayState(
    val brainDump: String,
    val profileMode: UserProfileMode,
    val energyLevel: EnergyLevel,
    val wakeHour: Int,
    val wakeMinute: Int,
    val sleepHour: Int,
    val sleepMinute: Int,
    val cachedPlan: DailySchedulePlan?
)

class FlowDayPreferencesStore(private val context: Context) {

    private object Keys {
        val BRAIN_DUMP = stringPreferencesKey("brain_dump")
        val PROFILE_MODE = stringPreferencesKey("profile_mode")
        val ENERGY_LEVEL = stringPreferencesKey("energy_level")
        val WAKE_HOUR = intPreferencesKey("wake_hour")
        val WAKE_MINUTE = intPreferencesKey("wake_minute")
        val SLEEP_HOUR = intPreferencesKey("sleep_hour")
        val SLEEP_MINUTE = intPreferencesKey("sleep_minute")
        val CACHED_PLAN_JSON = stringPreferencesKey("cached_plan_json")
    }

    suspend fun loadState(): RestoredFlowDayState? {
        return try {
            val prefs = context.flowDayDataStore.data.first()
            val brainDump = prefs[Keys.BRAIN_DUMP] ?: ""
            val cachedJson = prefs[Keys.CACHED_PLAN_JSON]
            val plan = cachedJson?.let { decodePlan(it) }
            if (brainDump.isEmpty() && plan == null && prefs[Keys.PROFILE_MODE] == null) {
                null
            } else {
                RestoredFlowDayState(
                    brainDump = brainDump,
                    profileMode = UserProfileMode.fromKey(prefs[Keys.PROFILE_MODE]),
                    energyLevel = EnergyLevel.fromKey(prefs[Keys.ENERGY_LEVEL]),
                    wakeHour = prefs[Keys.WAKE_HOUR] ?: 7,
                    wakeMinute = prefs[Keys.WAKE_MINUTE] ?: 30,
                    sleepHour = prefs[Keys.SLEEP_HOUR] ?: 23,
                    sleepMinute = prefs[Keys.SLEEP_MINUTE] ?: 0,
                    cachedPlan = plan
                )
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to restore local FlowDay state", e)
            null
        }
    }

    suspend fun saveState(
        brainDump: String,
        profileMode: UserProfileMode,
        energyLevel: EnergyLevel,
        wakeHour: Int,
        wakeMinute: Int,
        sleepHour: Int,
        sleepMinute: Int,
        plan: DailySchedulePlan?
    ) {
        try {
            context.flowDayDataStore.edit { prefs ->
                prefs[Keys.BRAIN_DUMP] = brainDump
                prefs[Keys.PROFILE_MODE] = profileMode.name
                prefs[Keys.ENERGY_LEVEL] = energyLevel.name
                prefs[Keys.WAKE_HOUR] = wakeHour
                prefs[Keys.WAKE_MINUTE] = wakeMinute
                prefs[Keys.SLEEP_HOUR] = sleepHour
                prefs[Keys.SLEEP_MINUTE] = sleepMinute
                if (plan != null) {
                    prefs[Keys.CACHED_PLAN_JSON] = encodePlan(plan)
                } else {
                    prefs.remove(Keys.CACHED_PLAN_JSON)
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to persist local FlowDay state", e)
        }
    }

    private fun encodePlan(plan: DailySchedulePlan): String {
        val root = JSONObject().apply {
            put("status", plan.status.name)
            put("summaryHeadline", plan.summaryHeadline)
            put("warningTitle", plan.warningTitle ?: JSONObject.NULL)
            put("warningMessage", plan.warningMessage ?: JSONObject.NULL)
            put("totalFocusHours", plan.totalFocusHours)
            put("breakBufferHours", plan.breakBufferHours)
            put("feasibilityScore", plan.feasibilityScore)

            val blocksArr = JSONArray()
            plan.blocks.forEach { block ->
                blocksArr.put(
                    JSONObject().apply {
                        put("id", block.id)
                        put("startTime", block.startTime)
                        put("endTime", block.endTime)
                        put("durationMinutes", block.durationMinutes)
                        put("taskName", block.taskName)
                        put("category", block.category.name)
                        put("energyTag", block.energyTag.name)
                        put("aiReasoning", block.aiReasoning)
                        put("isCompleted", block.isCompleted)
                        put("isAdjusted", block.isAdjusted)
                    }
                )
            }
            put("blocks", blocksArr)

            val deferredArr = JSONArray()
            plan.deferredTasks.forEach { deferred ->
                deferredArr.put(
                    JSONObject().apply {
                        put("taskName", deferred.taskName)
                        put("estimatedMinutes", deferred.estimatedMinutes)
                        put("reason", deferred.reason)
                    }
                )
            }
            put("deferredTasks", deferredArr)

            plan.replanSummary?.let { summary ->
                val changesArr = JSONArray()
                summary.changes.forEach { change ->
                    changesArr.put(
                        JSONObject().apply {
                            put("action", change.action.name)
                            put("taskName", change.taskName)
                            put("detail", change.detail)
                        }
                    )
                }
                put(
                    "replanSummary",
                    JSONObject().apply {
                        put("headline", summary.headline)
                        put("changes", changesArr)
                    }
                )
            }
        }
        return root.toString()
    }

    private fun decodePlan(raw: String): DailySchedulePlan? {
        return try {
            val root = JSONObject(raw)
            val blocksArr = root.optJSONArray("blocks") ?: JSONArray()
            val blocks = buildList {
                for (i in 0 until blocksArr.length()) {
                    val o = blocksArr.optJSONObject(i) ?: continue
                    add(
                        ScheduleBlock(
                            id = o.optString("id", "b_$i"),
                            startTime = o.optString("startTime", ""),
                            endTime = o.optString("endTime", ""),
                            durationMinutes = o.optInt("durationMinutes", 30),
                            taskName = o.optString("taskName", ""),
                            category = TaskCategory.fromKey(o.optString("category")),
                            energyTag = EnergyLevel.fromKey(o.optString("energyTag")),
                            aiReasoning = o.optString("aiReasoning", ""),
                            isCompleted = o.optBoolean("isCompleted", false),
                            isAdjusted = o.optBoolean("isAdjusted", false)
                        )
                    )
                }
            }
            val deferredArr = root.optJSONArray("deferredTasks") ?: JSONArray()
            val deferred = buildList {
                for (i in 0 until deferredArr.length()) {
                    val o = deferredArr.optJSONObject(i) ?: continue
                    add(
                        DeferredTask(
                            taskName = o.optString("taskName", ""),
                            estimatedMinutes = o.optInt("estimatedMinutes", 30),
                            reason = o.optString("reason", "")
                        )
                    )
                }
            }
            val replanObj = root.optJSONObject("replanSummary")
            val replan = replanObj?.let { s ->
                val cArr = s.optJSONArray("changes") ?: JSONArray()
                val changes = buildList {
                    for (i in 0 until cArr.length()) {
                        val c = cArr.optJSONObject(i) ?: continue
                        add(
                            ReplanChange(
                                action = ReplanAction.fromKey(c.optString("action")),
                                taskName = c.optString("taskName", ""),
                                detail = c.optString("detail", "")
                            )
                        )
                    }
                }
                ReplanSummary(headline = s.optString("headline", ""), changes = changes)
            }
            val warningTitle = root.optString("warningTitle", "").takeIf { it.isNotBlank() && it != "null" }
            val warningMessage = root.optString("warningMessage", "").takeIf { it.isNotBlank() && it != "null" }
            DailySchedulePlan(
                status = ScheduleStatus.fromKey(root.optString("status")),
                summaryHeadline = root.optString("summaryHeadline", ""),
                warningTitle = warningTitle,
                warningMessage = warningMessage,
                totalFocusHours = root.optDouble("totalFocusHours", 0.0),
                breakBufferHours = root.optDouble("breakBufferHours", 0.0),
                feasibilityScore = root.optInt("feasibilityScore", 0),
                blocks = blocks,
                deferredTasks = deferred,
                replanSummary = replan
            )
        } catch (e: Exception) {
            Log.e(TAG, "Failed to decode cached plan", e)
            null
        }
    }
}
