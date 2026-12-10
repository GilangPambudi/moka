package dev.pambudi.moka.data

import android.content.Context
import java.io.File
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.updateAndGet
import kotlinx.serialization.Serializable

/** One saved file (the doc's `clips` table). */
@Serializable
data class ClipRecord(
    val id: Long,
    val videoKey: String,
    val sourceUrl: String,
    val platform: String,
    val title: String,
    /** With extension, e.g. Rapat_Akhir-75s-1080p.mp4 */
    val fileName: String,
    val mediaUri: String,
    val relativePath: String,
    val format: String,
    val height: Int? = null,
    val startMs: Long,
    val endMs: Long,
    val durationMs: Long,
    val sizeBytes: Long,
    val thumbnailPath: String? = null,
    val createdAt: Long,
    val missing: Boolean = false,
) {
    val isAudio: Boolean get() = OutputFormat.of(format).isAudio
}

@Serializable
enum class JobState {
    QUEUED, PREPARING, DOWNLOADING, CUTTING, CONVERTING, SAVING, DONE, FAILED, CANCELLED, INTERRUPTED;

    val active: Boolean get() = this == PREPARING || this == DOWNLOADING || this == CUTTING || this == CONVERTING || this == SAVING
    val waiting: Boolean get() = this == QUEUED || active
}

/** One Download request (the doc's `jobs` table). */
@Serializable
data class JobRecord(
    val id: String,
    val videoKey: String,
    val sourceUrl: String,
    val platform: String,
    val title: String,
    val startSec: Int,
    val endSec: Int,
    val durationSec: Int,
    val format: String,
    /** 0 = Best. */
    val height: Int,
    val fileBase: String,
    val estimateBytes: Long? = null,
    val state: JobState = JobState.QUEUED,
    /** 0..1 for the current stage, -1 when unknown. */
    val progress: Float = -1f,
    val speed: Long = 0,
    val etaSec: Long = -1,
    val errorCode: String? = null,
    val errorDetail: String? = null,
    val clipId: Long? = null,
    val createdAt: Long,
    val updatedAt: Long,
)

@Serializable
data class LibraryData(val clips: List<ClipRecord> = emptyList(), val jobs: List<JobRecord> = emptyList(), val nextClipId: Long = 1)

/**
 * History and download jobs, kept in one small JSON file. Writes happen on state changes only;
 * progress lives in memory.
 */
object Library {
    private lateinit var file: File
    private val _data = MutableStateFlow(LibraryData())
    val data: StateFlow<LibraryData> = _data.asStateFlow()
    private val lock = Any()
    private const val WEEK = 7L * 24 * 3600 * 1000

    fun init(context: Context) {
        synchronized(lock) {
            if (::file.isInitialized) return
            file = File(context.filesDir, "library.json")
            val loaded = runCatching { AppStore.json.decodeFromString(LibraryData.serializer(), file.readText()) }.getOrNull() ?: LibraryData()
            val now = System.currentTimeMillis()
            // A new process means no download is running: anything mid-way was interrupted (NFR-15).
            val jobs = loaded.jobs
                .map { if (it.state.active) it.copy(state = JobState.INTERRUPTED, errorCode = "E_INTERRUPTED", progress = -1f, updatedAt = now) else it }
                .filterNot { (it.state == JobState.DONE || it.state == JobState.CANCELLED) && now - it.updatedAt > WEEK }
            _data.value = loaded.copy(jobs = jobs)
            save()
        }
    }

    private fun save() {
        val text = AppStore.json.encodeToString(LibraryData.serializer(), _data.value)
        val tmp = File(file.parentFile, "library.json.tmp")
        tmp.writeText(text)
        tmp.renameTo(file)
    }

    private fun change(persist: Boolean = true, block: (LibraryData) -> LibraryData): LibraryData = synchronized(lock) {
        val next = _data.updateAndGet(block)
        if (persist) save()
        next
    }

    fun job(id: String): JobRecord? = _data.value.jobs.firstOrNull { it.id == id }
    fun clip(id: Long): ClipRecord? = _data.value.clips.firstOrNull { it.id == id }

    fun addJob(job: JobRecord) = change { it.copy(jobs = it.jobs + job) }

    /** Progress ticks stay in memory; a state change is written to disk. */
    fun updateJob(id: String, block: (JobRecord) -> JobRecord) {
        val before = job(id) ?: return
        val after = block(before).copy(updatedAt = System.currentTimeMillis())
        change(persist = after.state != before.state || after.errorCode != before.errorCode || after.clipId != before.clipId) { d ->
            d.copy(jobs = d.jobs.map { if (it.id == id) after else it })
        }
    }

    fun removeJob(id: String) = change { d -> d.copy(jobs = d.jobs.filterNot { it.id == id }) }

    fun nextQueued(): JobRecord? = _data.value.jobs.filter { it.state == JobState.QUEUED }.minByOrNull { it.createdAt }

    /** Adds the clip and returns it with its id. */
    fun addClip(make: (Long) -> ClipRecord): ClipRecord {
        var made: ClipRecord? = null
        change { d ->
            val clip = make(d.nextClipId)
            made = clip
            d.copy(clips = listOf(clip) + d.clips, nextClipId = d.nextClipId + 1)
        }
        return made!!
    }

    fun updateClip(id: Long, block: (ClipRecord) -> ClipRecord) = change { d ->
        d.copy(clips = d.clips.map { if (it.id == id) block(it) else it })
    }

    fun removeClip(id: Long) = change { d -> d.copy(clips = d.clips.filterNot { it.id == id }) }

    fun restoreClip(clip: ClipRecord) = change { d ->
        if (d.clips.any { it.id == clip.id }) d else d.copy(clips = (d.clips + clip).sortedByDescending { it.createdAt })
    }
}
