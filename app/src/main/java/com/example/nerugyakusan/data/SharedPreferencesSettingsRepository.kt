package com.example.nerugyakusan.data

import android.content.Context
import com.example.nerugyakusan.domain.AppNotificationState
import com.example.nerugyakusan.domain.AppUsageRule
import com.example.nerugyakusan.domain.DateWakeTime
import com.example.nerugyakusan.domain.SleepSettings
import com.example.nerugyakusan.domain.UserSettings
import com.example.nerugyakusan.domain.WeeklyWakeTime
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject
import java.time.DateTimeException
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime

class SharedPreferencesSettingsRepository(context: Context) : SettingsRepository {
    private val preferences = context.applicationContext.getSharedPreferences(
        PREFERENCES_NAME,
        Context.MODE_PRIVATE,
    )

    override fun load(): SettingsLoadResult {
        if (!preferences.contains(SETTINGS_KEY)) {
            return SettingsLoadResult.Success(UserSettings.default(), fromDefaults = true)
        }

        return try {
            val raw = preferences.getString(SETTINGS_KEY, null)
                ?: return SettingsLoadResult.Corrupt("設定データが文字列ではありません。")
            SettingsLoadResult.Success(decode(raw), fromDefaults = false)
        } catch (error: JSONException) {
            SettingsLoadResult.Corrupt("設定データを読み取れません。設定を初期化してください。")
        } catch (error: DateTimeException) {
            SettingsLoadResult.Corrupt("保存された日時を読み取れません。設定を初期化してください。")
        } catch (error: IllegalArgumentException) {
            SettingsLoadResult.Corrupt(error.message ?: "保存された設定値が不正です。")
        } catch (error: ClassCastException) {
            SettingsLoadResult.Corrupt("設定データの形式が不正です。設定を初期化してください。")
        }
    }

    override fun save(settings: UserSettings) {
        val saved = preferences.edit()
            .putString(SETTINGS_KEY, encode(settings).toString())
            .commit()
        if (!saved) {
            throw SettingsPersistenceException("設定を端末へ保存できませんでした。")
        }
    }

    override fun reset(): UserSettings {
        val cleared = preferences.edit().remove(SETTINGS_KEY).commit()
        if (!cleared) {
            throw SettingsPersistenceException("設定を初期化できませんでした。")
        }
        return UserSettings.default()
    }

    private fun encode(settings: UserSettings): JSONObject = JSONObject().apply {
        put("version", FORMAT_VERSION)
        put("bedtimeReminderEnabled", settings.bedtimeReminderEnabled)
        put("sleep", JSONObject().apply {
            put("targetSleepMinutes", settings.sleep.targetSleepMinutes)
            put("weeklyWakeTimes", JSONArray().apply {
                settings.sleep.weeklyWakeTimes.forEach { schedule ->
                    put(JSONObject().apply {
                        put("dayOfWeek", schedule.dayOfWeek.name)
                        put("time", schedule.time.toString())
                        put("enabled", schedule.enabled)
                    })
                }
            })
            put("dateWakeTimes", JSONArray().apply {
                settings.sleep.dateWakeTimes.forEach { schedule ->
                    put(JSONObject().apply {
                        put("date", schedule.date.toString())
                        put("time", schedule.time.toString())
                    })
                }
            })
        })
        put("usageRules", JSONArray().apply {
            settings.usageRules.forEach { rule ->
                put(JSONObject().apply {
                    put("packageName", rule.packageName)
                    put("appLabel", rule.appLabel)
                    put("thresholdMinutes", rule.thresholdMinutes)
                    put("enabled", rule.enabled)
                })
            }
        })
        put("notificationStates", JSONArray().apply {
            settings.notificationStates.forEach { state ->
                put(JSONObject().apply {
                    put("packageName", state.packageName)
                    put("lastNotifiedDate", state.lastNotifiedDate.toString())
                })
            }
        })
    }

    private fun decode(raw: String): UserSettings {
        val root = JSONObject(raw)
        val version = root.getInt("version")
        require(version == FORMAT_VERSION) {
            "このバージョンでは設定データを読み取れません。設定を初期化してください。"
        }

        val sleepObject = root.getJSONObject("sleep")
        val weekly = sleepObject.getJSONArray("weeklyWakeTimes").mapObjects { item ->
            WeeklyWakeTime(
                dayOfWeek = DayOfWeek.valueOf(item.getString("dayOfWeek")),
                time = LocalTime.parse(item.getString("time")),
                enabled = item.getBoolean("enabled"),
            )
        }
        val dateOverrides = sleepObject.getJSONArray("dateWakeTimes").mapObjects { item ->
            DateWakeTime(
                date = LocalDate.parse(item.getString("date")),
                time = LocalTime.parse(item.getString("time")),
            )
        }
        val rules = root.getJSONArray("usageRules").mapObjects { item ->
            AppUsageRule(
                packageName = item.getString("packageName"),
                appLabel = item.getString("appLabel"),
                thresholdMinutes = item.getInt("thresholdMinutes"),
                enabled = item.getBoolean("enabled"),
            )
        }
        val notificationStates = root.getJSONArray("notificationStates").mapObjects { item ->
            AppNotificationState(
                packageName = item.getString("packageName"),
                lastNotifiedDate = LocalDate.parse(item.getString("lastNotifiedDate")),
            )
        }

        return UserSettings(
            sleep = SleepSettings(
                targetSleepMinutes = sleepObject.getInt("targetSleepMinutes"),
                weeklyWakeTimes = weekly,
                dateWakeTimes = dateOverrides,
            ),
            usageRules = rules,
            notificationStates = notificationStates,
            bedtimeReminderEnabled = root.getBoolean("bedtimeReminderEnabled"),
        )
    }

    private fun <T> JSONArray.mapObjects(transform: (JSONObject) -> T): List<T> =
        (0 until length()).map { index -> transform(getJSONObject(index)) }

    private companion object {
        const val PREFERENCES_NAME = "neru_gyakusan_settings"
        const val SETTINGS_KEY = "settings_json"
        const val FORMAT_VERSION = 1
    }
}
