package dev.pambudi.moka.ui.screens

import android.content.Context
import dev.pambudi.moka.engine.Engine
import dev.pambudi.moka.engine.EngineException
import dev.pambudi.moka.engine.ProbeResult
import dev.pambudi.moka.util.LinkParser
import dev.pambudi.moka.util.ParsedLink
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

sealed interface ClipPhase {
    data object Empty : ClipPhase
    /** Text that is not a link Moka can read; [supportedSite] when it is a known site without a video in it. */
    data class Invalid(val supportedSite: Boolean) : ClipPhase
    data class Reading(val link: ParsedLink) : ClipPhase
    data class Ready(val link: ParsedLink, val info: ProbeResult) : ClipPhase
    data class Failed(val link: ParsedLink, val code: String, val detail: String) : ClipPhase
}

/** The Clip tab's state. It lives outside Compose so that leaving the tab keeps the video loaded. */
object ClipSession {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val _text = MutableStateFlow("")
    val text: StateFlow<String> = _text.asStateFlow()
    private val _phase = MutableStateFlow<ClipPhase>(ClipPhase.Empty)
    val phase: StateFlow<ClipPhase> = _phase.asStateFlow()
    private var job: Job? = null

    fun setText(context: Context, value: String) {
        _text.value = value
        val trimmed = value.trim()
        if (trimmed.isEmpty()) {
            job?.cancel()
            _phase.value = ClipPhase.Empty
            return
        }
        val parsed = LinkParser.parse(trimmed) ?: LinkParser.firstUrl(trimmed)?.let { LinkParser.parse(it) }
        if (parsed?.platform == null || parsed.key == null) {
            job?.cancel()
            _phase.value = ClipPhase.Invalid(supportedSite = parsed?.platform != null)
            return
        }
        val current = _phase.value
        val sameVideo = when (current) {
            is ClipPhase.Reading -> current.link.key == parsed.key
            is ClipPhase.Ready -> current.link.key == parsed.key
            else -> false
        }
        if (!sameVideo) probe(context, parsed)
    }

    fun retry(context: Context) {
        val current = _phase.value
        if (current is ClipPhase.Failed) probe(context, current.link)
    }

    fun clear() {
        job?.cancel()
        _text.value = ""
        _phase.value = ClipPhase.Empty
    }

    private fun probe(context: Context, link: ParsedLink) {
        job?.cancel()
        _phase.value = ClipPhase.Reading(link)
        val app = context.applicationContext
        job = scope.launch {
            _phase.value = try {
                ClipPhase.Ready(link, Engine.probe(app, link.url, link.platform))
            } catch (e: EngineException) {
                ClipPhase.Failed(link, e.code, e.message.orEmpty())
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Throwable) {
                ClipPhase.Failed(link, "E_ENGINE", e.message.orEmpty())
            }
        }
    }
}
