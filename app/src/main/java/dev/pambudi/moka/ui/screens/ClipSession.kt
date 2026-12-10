package dev.pambudi.moka.ui.screens

import android.content.Context
import dev.pambudi.moka.data.AppStore
import dev.pambudi.moka.data.OutputFormat
import dev.pambudi.moka.engine.Engine
import dev.pambudi.moka.engine.EngineException
import dev.pambudi.moka.engine.ProbeResult
import dev.pambudi.moka.player.PreviewPlayer
import dev.pambudi.moka.util.Filenames
import dev.pambudi.moka.util.LinkParser
import dev.pambudi.moka.util.ParsedLink
import dev.pambudi.moka.util.Platform
import dev.pambudi.moka.util.Quality
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

sealed interface ClipPhase {
    data object Empty : ClipPhase
    /** Text Moka cannot read; [supportedSite] when it is a known site without a video in it. */
    data class Invalid(val supportedSite: Boolean) : ClipPhase
    data class Reading(val link: ParsedLink) : ClipPhase
    data class Ready(val link: ParsedLink, val info: ProbeResult) : ClipPhase
    data class Failed(val link: ParsedLink, val code: String, val detail: String) : ClipPhase
}

/** What the user picked in the editor. Seconds; end 0 = to the end. */
data class Editor(
    val start: Int = 0,
    val end: Int = 0,
    val format: OutputFormat = OutputFormat.MP4,
    /** 0 = Best. */
    val height: Int = 0,
    val fileName: String = "",
    val nameEdited: Boolean = false,
    /** Start offered by a ?t= link, until used or dismissed. */
    val offeredStart: Int = 0,
) {
    val valid: Boolean get() = end == 0 || end > start
    fun length(duration: Int): Int = when {
        start == 0 && end == 0 -> duration
        end == 0 -> (duration - start).coerceAtLeast(0)
        else -> (end - start).coerceAtLeast(0)
    }
}

/** The Clip tab's state. It lives outside Compose so leaving the tab keeps the video loaded. */
object ClipSession {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val _text = MutableStateFlow("")
    val text: StateFlow<String> = _text.asStateFlow()
    private val _phase = MutableStateFlow<ClipPhase>(ClipPhase.Empty)
    val phase: StateFlow<ClipPhase> = _phase.asStateFlow()
    private val _editor = MutableStateFlow(Editor())
    val editor: StateFlow<Editor> = _editor.asStateFlow()
    /** The platform picked in the menu; null = automatic. */
    private val _forced = MutableStateFlow<Platform?>(null)
    val forced: StateFlow<Platform?> = _forced.asStateFlow()
    private var job: Job? = null
    /** The download started from this editor, for the progress card (K3). */
    private val _jobId = MutableStateFlow<String?>(null)
    val jobId: StateFlow<String?> = _jobId.asStateFlow()

    fun startDownload(context: Context): Boolean {
        val ready = _phase.value as? ClipPhase.Ready ?: return false
        val e = _editor.value
        if (!e.valid) return false
        val base = dev.pambudi.moka.util.Filenames.sanitize(e.fileName.ifBlank { autoName(e, ready.info) })
        val j = dev.pambudi.moka.engine.Downloads.newJob(
            url = ready.link.url,
            videoKey = ready.link.key ?: ready.link.url,
            platform = ready.link.platform,
            title = ready.info.title,
            start = e.start,
            end = e.end,
            duration = ready.info.durationSec,
            format = e.format,
            height = e.height,
            fileBase = base,
            estimate = Quality.estimateBytes(ready.info.formats, e.height, e.format.isAudio, e.length(ready.info.durationSec)),
        )
        dev.pambudi.moka.engine.Downloads.enqueue(context, j)
        _jobId.value = j.id
        return true
    }

    fun forgetJob() { _jobId.value = null }

    private var announced: String? = null

    /** True the first time a loaded video is seen, so "Video loaded" shows once per video. */
    fun announce(key: String?): Boolean {
        if (key == null || key == announced) return false
        announced = key
        return true
    }
    /** Range to apply once the next probe finishes (Cut again). */
    private var pendingRange: Pair<Int, Int>? = null

    fun setText(context: Context, value: String) {
        _text.value = value
        evaluate(context)
    }

    fun setPlatform(context: Context, platform: Platform?) {
        _forced.value = platform
        evaluate(context, force = true)
    }

    /** Open a link with a range already chosen (History → Cut again). */
    fun openWithRange(context: Context, url: String, start: Int, end: Int) {
        pendingRange = start to end
        _text.value = url
        evaluate(context, force = true)
    }

    private fun evaluate(context: Context, force: Boolean = false) {
        val trimmed = _text.value.trim()
        if (trimmed.isEmpty()) {
            clearLoaded()
            _phase.value = ClipPhase.Empty
            return
        }
        val raw = LinkParser.parse(trimmed) ?: LinkParser.firstUrl(trimmed)?.let { LinkParser.parse(it) }
        // A link that clearly belongs to another site sets the menu back to that site (Klip-Klop).
        if (raw?.platform != null && _forced.value != null && _forced.value != raw.platform) _forced.value = null
        val parsed = when {
            raw == null -> null
            raw.platform == null && _forced.value != null && raw.hasPath ->
                raw.copy(platform = _forced.value, key = "${_forced.value!!.name.lowercase()}:${raw.url}")
            else -> raw
        }
        if (parsed?.platform == null || parsed.key == null) {
            clearLoaded()
            _phase.value = ClipPhase.Invalid(supportedSite = parsed?.platform != null)
            return
        }
        val current = _phase.value
        val sameVideo = when (current) {
            is ClipPhase.Reading -> current.link.key == parsed.key
            is ClipPhase.Ready -> current.link.key == parsed.key
            else -> false
        }
        if (!sameVideo || force) probe(context, parsed)
    }

    fun retry(context: Context) {
        val current = _phase.value
        if (current is ClipPhase.Failed) probe(context, current.link)
    }

    fun clear() {
        _text.value = ""
        _forced.value = null
        clearLoaded()
        _phase.value = ClipPhase.Empty
    }

    private fun clearLoaded() {
        job?.cancel()
        PreviewPlayer.clear()
        _editor.value = Editor()
    }

    private fun probe(context: Context, link: ParsedLink) {
        job?.cancel()
        PreviewPlayer.clear()
        _phase.value = ClipPhase.Reading(link)
        val app = context.applicationContext
        job = scope.launch {
            _phase.value = try {
                val info = Engine.probe(app, link.url, link.platform)
                startEditor(link, info)
                if (info.preview.isNotBlank()) PreviewPlayer.load(app, info.preview)
                ClipPhase.Ready(link, info)
            } catch (e: EngineException) {
                ClipPhase.Failed(link, e.code, e.message.orEmpty())
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Throwable) {
                ClipPhase.Failed(link, "E_ENGINE", e.message.orEmpty())
            }
        }
    }

    private fun startEditor(link: ParsedLink, info: ProbeResult) {
        val settings = AppStore.settings.value
        val format = OutputFormat.of(settings.defaultFormat)
        val range = pendingRange
        pendingRange = null
        val base = Editor(
            start = range?.first ?: 0,
            end = range?.second ?: 0,
            format = format,
            height = Quality.pick(info.heights, settings.defaultHeight),
            offeredStart = if (range == null && link.startSeconds in 1 until info.durationSec.coerceAtLeast(1)) link.startSeconds else 0,
        )
        _editor.value = base.copy(fileName = autoName(base, info))
    }

    /** Change the editor; the file name follows until the user types their own. */
    fun edit(change: (Editor) -> Editor) {
        val info = (_phase.value as? ClipPhase.Ready)?.info
        _editor.update { old ->
            val next = change(old)
            if (info != null && !next.nameEdited) next.copy(fileName = autoName(next, info)) else next
        }
    }

    fun autoName(e: Editor, info: ProbeResult): String = Filenames.build(
        info.title, e.start, e.end, info.durationSec, e.format.isAudio, if (e.format.isAudio) 0 else e.height,
    )
}
