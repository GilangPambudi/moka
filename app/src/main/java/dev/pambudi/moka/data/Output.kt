package dev.pambudi.moka.data

import kotlinx.serialization.Serializable

/** Klip-Klop's formats: MP4 video, or audio extracted from the m4a stream. */
@Serializable
enum class OutputFormat(val ext: String, val audioCodec: String?) {
    MP4("mp4", null),
    MP3("mp3", "mp3"),
    M4A("m4a", "m4a"),
    OGG("ogg", "vorbis"),
    OPUS("opus", "opus");

    val isAudio: Boolean get() = audioCodec != null

    companion object {
        fun of(ext: String): OutputFormat = entries.firstOrNull { it.ext == ext } ?: MP4
    }
}
