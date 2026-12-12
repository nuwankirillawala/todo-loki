package com.todoloki.app.ui

import android.app.Application
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.todoloki.app.data.Label
import com.todoloki.app.data.Quadrant
import com.todoloki.app.data.Repo
import com.todoloki.app.data.Task
import com.todoloki.app.settings.Settings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.time.LocalDate

class AppViewModel(app: Application) : AndroidViewModel(app) {
    val repo = Repo.get(app)

    val tasks: StateFlow<List<Task>?> = repo.db.tasks().all().map<List<Task>, List<Task>?> { it }
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)
    val labels: StateFlow<List<Label>> = repo.db.labels().all().stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())
    val settings: StateFlow<Settings?> = repo.prefs.flow.map<Settings, Settings?> { it }
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    /** Set once per process so the launch screen only shows on a cold start. */
    val splashDone = MutableStateFlow(false)

    private fun io(block: suspend () -> Unit) { viewModelScope.launch(Dispatchers.IO) { block() } }

    suspend fun save(t: Task): Long = withContext(Dispatchers.IO) { repo.save(t) }
    fun quickAdd(title: String, day: LocalDate = LocalDate.now(), q: Quadrant? = null) = io { repo.quickAdd(title, day, q) }
    fun complete(id: Long) = io { repo.complete(id) }
    fun duplicate(t: Task) = io {
        repo.save(t.copy(id = 0, status = com.todoloki.app.data.Status.OPEN, completedAt = null, snoozedUntil = null, title = t.title))
    }
    fun setStatus(id: Long, status: String) = io { repo.setStatus(id, status) }
    fun delete(t: Task) = io { repo.delete(t) }
    fun restore(t: Task) = io { repo.restore(t) }
    fun snooze(id: Long, min: Int) = io { repo.snooze(id, min) }
    fun laterToday(id: Long) = io { repo.laterToday(id) }
    fun postpone(id: Long, day: LocalDate) = io { repo.postponeTo(id, day) }
    fun move(id: Long, q: Quadrant) = io { repo.move(id, q) }
    suspend fun addLabel(name: String, color: Long): Long = withContext(Dispatchers.IO) { repo.addLabel(name, color) }
    fun updateLabel(l: Label) = io { repo.updateLabel(l) }
    fun deleteLabel(l: Label) = io { repo.deleteLabel(l) }

    fun updateSettings(reschedule: Boolean = false, block: (Settings) -> Settings) = io {
        repo.prefs.update(block)
        if (reschedule) repo.rescheduleAll()
    }

    /** Copies a picked image into app storage (downscaled) and returns its path. */
    suspend fun importImage(uri: Uri, name: String, maxSide: Int = 1600): String? = withContext(Dispatchers.IO) {
        runCatching {
            val ctx = getApplication<Application>()
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            ctx.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
            var sample = 1
            while (maxOf(bounds.outWidth, bounds.outHeight) / (sample * 2) >= maxSide) sample *= 2
            val bmp = ctx.contentResolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inSampleSize = sample })
            } ?: return@runCatching null
            val dir = File(ctx.filesDir, "images").apply { mkdirs() }
            dir.listFiles()?.filter { it.name.startsWith("$name-") }?.forEach { it.delete() }
            val f = File(dir, "$name-${System.currentTimeMillis()}.jpg")
            f.outputStream().use { bmp.compress(Bitmap.CompressFormat.JPEG, 90, it) }
            f.absolutePath
        }.getOrNull()
    }
}
