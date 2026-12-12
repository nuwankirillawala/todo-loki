package com.todoloki.app.backup

import android.content.Context
import android.net.Uri
import com.todoloki.app.data.Label
import com.todoloki.app.data.Repo
import com.todoloki.app.data.Task
import org.json.JSONArray
import org.json.JSONObject

object Backup {
    private const val VERSION = 1

    private fun Task.toJson() = JSONObject().apply {
        put("id", id); put("title", title); put("description", description); put("links", links)
        put("contactName", contactName); put("contactPhone", contactPhone); put("contactEmail", contactEmail)
        put("notes", notes); put("planStart", planStart); put("planEnd", planEnd)
        put("deadline", deadline ?: JSONObject.NULL); put("scheduledMinutes", scheduledMinutes ?: JSONObject.NULL)
        put("reminderMinutes", reminderMinutes ?: JSONObject.NULL)
        put("urgent", urgent); put("important", important); put("priority", priority); put("labelIds", labelIds)
        put("status", status); put("repeatType", repeatType); put("repeatInterval", repeatInterval)
        put("repeatDays", repeatDays); put("repeatDayOfMonth", repeatDayOfMonth); put("repeatEndType", repeatEndType)
        put("repeatEndDate", repeatEndDate ?: JSONObject.NULL); put("repeatCount", repeatCount)
        put("completedAt", completedAt ?: JSONObject.NULL); put("createdAt", createdAt); put("updatedAt", updatedAt)
    }

    private fun JSONObject.optLongOrNull(k: String): Long? = if (has(k) && !isNull(k)) getLong(k) else null
    private fun JSONObject.optIntOrNull(k: String): Int? = if (has(k) && !isNull(k)) getInt(k) else null

    private fun taskFrom(o: JSONObject) = Task(
        id = o.getLong("id"), title = o.getString("title"), description = o.optString("description"),
        links = o.optString("links"), contactName = o.optString("contactName"), contactPhone = o.optString("contactPhone"),
        contactEmail = o.optString("contactEmail"), notes = o.optString("notes"),
        planStart = o.getLong("planStart"), planEnd = o.optLong("planEnd", o.getLong("planStart")),
        deadline = o.optLongOrNull("deadline"), scheduledMinutes = o.optIntOrNull("scheduledMinutes"),
        reminderMinutes = o.optIntOrNull("reminderMinutes"), urgent = o.optBoolean("urgent"),
        important = o.optBoolean("important"), priority = o.optInt("priority", 2), labelIds = o.optString("labelIds"),
        status = o.optString("status", "OPEN"), repeatType = o.optString("repeatType", "NONE"),
        repeatInterval = o.optInt("repeatInterval", 1), repeatDays = o.optInt("repeatDays"),
        repeatDayOfMonth = o.optInt("repeatDayOfMonth", 1), repeatEndType = o.optString("repeatEndType", "NEVER"),
        repeatEndDate = o.optLongOrNull("repeatEndDate"), repeatCount = o.optInt("repeatCount"),
        completedAt = o.optLongOrNull("completedAt"), createdAt = o.optLong("createdAt", System.currentTimeMillis()),
        updatedAt = o.optLong("updatedAt", System.currentTimeMillis()),
    )

    suspend fun export(ctx: Context, uri: Uri): Int {
        val repo = Repo.get(ctx)
        val tasks = repo.db.tasks().allOnce()
        val labels = repo.db.labels().allOnce()
        val s = repo.prefs.current()
        val root = JSONObject().apply {
            put("app", "todo"); put("version", VERSION); put("exportedAt", System.currentTimeMillis())
            put("tasks", JSONArray().apply { tasks.forEach { put(it.toJson()) } })
            put("labels", JSONArray().apply { labels.forEach { put(JSONObject().put("id", it.id).put("name", it.name).put("color", it.color)) } })
            put("settings", JSONObject().apply {
                put("theme", s.theme.name); put("darkMode", s.darkMode.name); put("accent", s.accent)
                put("colorQuadrants", s.colorQuadrants); put("textScale", s.textScale.toDouble())
                put("summaryMinutes", s.summaryMinutes); put("summaryEnabled", s.summaryEnabled)
                put("snoozeMinutes", s.snoozeMinutes); put("reminderMinutes", s.reminderMinutes)
                put("assistantName", s.assistantName)
            })
        }
        ctx.contentResolver.openOutputStream(uri, "wt")!!.use { it.write(root.toString(2).toByteArray()) }
        return tasks.size
    }

    /** Replaces all tasks and labels with the file's content. Returns the task count. */
    suspend fun import(ctx: Context, uri: Uri): Int {
        val text = ctx.contentResolver.openInputStream(uri)!!.use { it.readBytes().decodeToString() }
        val root = JSONObject(text)
        require(root.has("tasks")) { "Not a backup file" }
        val ta = root.getJSONArray("tasks")
        val tasks = (0 until ta.length()).map { taskFrom(ta.getJSONObject(it)) }
        val la = root.optJSONArray("labels") ?: JSONArray()
        val labels = (0 until la.length()).map { la.getJSONObject(it).let { o -> Label(o.getLong("id"), o.getString("name"), o.getLong("color")) } }
        val repo = Repo.get(ctx)
        repo.db.tasks().allOnce().forEach { com.todoloki.app.alarm.Scheduler.cancel(ctx, it.id) }
        repo.db.tasks().clear(); repo.db.labels().clear()
        repo.db.labels().insertAll(labels); repo.db.tasks().insertAll(tasks)
        root.optJSONObject("settings")?.let { o ->
            repo.prefs.update { s ->
                s.copy(
                    theme = runCatching { com.todoloki.app.settings.AppTheme.valueOf(o.optString("theme")) }.getOrDefault(s.theme),
                    darkMode = runCatching { com.todoloki.app.settings.DarkMode.valueOf(o.optString("darkMode")) }.getOrDefault(s.darkMode),
                    accent = o.optLong("accent", s.accent), colorQuadrants = o.optBoolean("colorQuadrants", s.colorQuadrants),
                    textScale = o.optDouble("textScale", s.textScale.toDouble()).toFloat(),
                    summaryMinutes = o.optInt("summaryMinutes", s.summaryMinutes), summaryEnabled = o.optBoolean("summaryEnabled", s.summaryEnabled),
                    snoozeMinutes = o.optInt("snoozeMinutes", s.snoozeMinutes), reminderMinutes = o.optInt("reminderMinutes", s.reminderMinutes),
                    assistantName = o.optString("assistantName", s.assistantName),
                )
            }
        }
        repo.rescheduleAll()
        return tasks.size
    }
}
