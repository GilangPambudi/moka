package dev.pambudi.moka.player

import android.content.Context
import android.net.Uri
import androidx.annotation.OptIn
import androidx.media3.common.C
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DataSource
import androidx.media3.datasource.DataSpec
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.datasource.HttpDataSource
import androidx.media3.datasource.TransferListener

@OptIn(UnstableApi::class)
class ChunkedDataSource(private val upstream: DataSource, private val chunk: Long = 1L shl 20) : DataSource {
    private var spec: DataSpec? = null
    private var position = 0L
    private var end = C.LENGTH_UNSET.toLong()
    private var chunkLength = 0L
    private var chunkRead = 0L
    private var done = false

    class Factory(private val context: Context) : DataSource.Factory {
        override fun createDataSource(): DataSource = ChunkedDataSource(DefaultDataSource.Factory(context).createDataSource())
    }

    override fun addTransferListener(transferListener: TransferListener) = upstream.addTransferListener(transferListener)

    override fun open(dataSpec: DataSpec): Long {
        val scheme = dataSpec.uri.scheme
        if (scheme != "http" && scheme != "https") {
            spec = null
            return upstream.open(dataSpec)
        }
        spec = dataSpec
        position = dataSpec.position
        end = if (dataSpec.length == C.LENGTH_UNSET.toLong()) C.LENGTH_UNSET.toLong() else dataSpec.position + dataSpec.length
        done = false
        openChunk()
        return dataSpec.length
    }

    private fun openChunk() {
        val base = spec ?: return
        chunkLength = if (end == C.LENGTH_UNSET.toLong()) chunk else minOf(chunk, end - position)
        chunkRead = 0
        if (chunkLength <= 0) {
            done = true
            return
        }
        try {
            upstream.open(base.buildUpon().setPosition(position).setLength(chunkLength).build())
        } catch (e: HttpDataSource.InvalidResponseCodeException) {
            if (e.responseCode != 416 || position == base.position) throw e
            done = true
        }
    }

    override fun read(buffer: ByteArray, offset: Int, length: Int): Int {
        if (spec == null) return upstream.read(buffer, offset, length)
        while (!done) {
            val n = upstream.read(buffer, offset, length)
            if (n != C.RESULT_END_OF_INPUT) {
                position += n
                chunkRead += n
                return n
            }
            upstream.close()
            if (chunkRead < chunkLength) {
                done = true
            } else {
                openChunk()
            }
        }
        return C.RESULT_END_OF_INPUT
    }

    override fun getUri(): Uri? = upstream.uri

    override fun getResponseHeaders(): Map<String, List<String>> = upstream.responseHeaders

    override fun close() {
        spec = null
        upstream.close()
    }
}
