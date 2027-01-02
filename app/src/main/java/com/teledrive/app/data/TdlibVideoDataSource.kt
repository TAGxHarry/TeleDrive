package com.teledrive.app.data

import android.net.Uri
import androidx.media3.common.C
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.BaseDataSource
import androidx.media3.datasource.DataSource
import androidx.media3.datasource.DataSpec
import org.drinkless.tdlib.Client
import org.drinkless.tdlib.TdApi
import java.io.IOException
import java.io.RandomAccessFile
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit

@UnstableApi
class TdlibVideoDataSource(
    private val client: Client,
    private val fileId: Int,
    private val totalSize: Long
) : BaseDataSource(/* isNetwork = */ true) {

    class Factory(
        private val client: Client,
        private val fileId: Int,
        private val totalSize: Long
    ) : DataSource.Factory {
        override fun createDataSource(): DataSource = TdlibVideoDataSource(client, fileId, totalSize)
    }

    private val rafLock = Any()
    private var uri: Uri? = null
    private var raf: RandomAccessFile? = null
    private var currentPosition: Long = 0L
    private var bytesRemaining: Long = 0L
    @Volatile private var opened = false
    @Volatile private var activeLatch: CountDownLatch? = null
    private var lastRequestedOffset: Long = -1L

    override fun open(dataSpec: DataSpec): Long {
        closeRaf()
        uri = dataSpec.uri
        transferInitializing(dataSpec)
        currentPosition = dataSpec.position
        val available = if (totalSize > 0) (totalSize - currentPosition).coerceAtLeast(0L) else C.LENGTH_UNSET.toLong()
        bytesRemaining = if (dataSpec.length != C.LENGTH_UNSET.toLong()) dataSpec.length else available
        requestChunk(currentPosition)
        opened = true
        transferStarted(dataSpec)
        return bytesRemaining
    }

    override fun read(buffer: ByteArray, offset: Int, length: Int): Int {
        if (length == 0) return 0
        if (bytesRemaining == 0L) return C.RESULT_END_OF_INPUT
        if (!opened) throw IOException("DataSource not opened")

        val toRead = if (bytesRemaining == C.LENGTH_UNSET.toLong()) length else minOf(length.toLong(), bytesRemaining).toInt()
        var read = -1
        for (attempt in 0..1) {
            if (!opened) return C.RESULT_END_OF_INPUT
            val file = waitForBytes(currentPosition)
            if (file == null) {
                if (!opened || (totalSize > 0 && currentPosition >= totalSize)) return C.RESULT_END_OF_INPUT
                throw IOException("Timed out waiting for stream bytes at offset $currentPosition")
            }
            read = synchronized(rafLock) {
                if (!opened || raf !== file) return@synchronized -1
                file.seek(currentPosition)
                file.read(buffer, offset, toRead)
            }
            if (read > 0) break
            if (totalSize > 0 && currentPosition >= totalSize) return C.RESULT_END_OF_INPUT
        }
        if (read <= 0) return C.RESULT_END_OF_INPUT

        currentPosition += read
        if (bytesRemaining != C.LENGTH_UNSET.toLong()) {
            bytesRemaining -= read
        }
        bytesTransferred(read)
        return read
    }

    private fun requestChunk(offset: Long) {
        lastRequestedOffset = offset
        // limit = 0 instructs TDLib to stream continuously from offset to end at full speed
        client.send(TdApi.DownloadFile(fileId, 32, offset, 0L, false)) {}
    }

    private fun waitForBytes(offset: Long): RandomAccessFile? {
        val deadline = System.currentTimeMillis() + 25_000L
        var lastEnsureMs = System.currentTimeMillis()
        while (opened && System.currentTimeMillis() < deadline) {
            val tdFile = fetchFileSync() ?: break
            if (!opened) return null
            val localPath = tdFile.local.path
            val downloaded = isOffsetAvailable(tdFile, offset)
            if ((downloaded || tdFile.local.isDownloadingCompleted) && localPath.isNotBlank()) {
                val readyRaf = synchronized(rafLock) {
                    if (!opened) return@synchronized null
                    try {
                        val currentRaf = raf ?: RandomAccessFile(localPath, "r").also { raf = it }
                        if (currentRaf.length() > offset) currentRaf else null
                    } catch (_: java.io.FileNotFoundException) {
                        null
                    }
                }
                if (readyRaf != null) return readyRaf
                if (tdFile.local.isDownloadingCompleted) return null
            }
            val now = System.currentTimeMillis()
            if (!tdFile.local.isDownloadingActive && !tdFile.local.isDownloadingCompleted && now - lastEnsureMs >= 1_500L) {
                lastEnsureMs = now
                requestChunk(offset)
            }
            try {
                Thread.sleep(60L)
            } catch (_: InterruptedException) {
                return null
            }
        }
        return null
    }

    private fun isOffsetAvailable(f: TdApi.File, offset: Long): Boolean {
        if (f.local.isDownloadingCompleted) return true
        val start = f.local.downloadOffset
        val prefix = f.local.downloadedPrefixSize
        return offset >= start && offset < (start + prefix)
    }

    private fun fetchFileSync(): TdApi.File? {
        if (!opened) return null
        var result: TdApi.File? = null
        val latch = CountDownLatch(1)
        activeLatch = latch
        client.send(TdApi.GetFile(fileId)) { obj ->
            if (obj is TdApi.File) result = obj
            latch.countDown()
        }
        try {
            latch.await(3, TimeUnit.SECONDS)
        } catch (_: InterruptedException) {
            return null
        } finally {
            if (activeLatch === latch) activeLatch = null
        }
        return if (opened) result else null
    }

    private fun closeRaf() {
        synchronized(rafLock) {
            try {
                raf?.close()
            } catch (_: Throwable) {}
            raf = null
        }
    }

    override fun getUri(): Uri? = uri

    override fun close() {
        val wasOpened = opened
        opened = false
        activeLatch?.countDown()
        closeRaf()
        uri = null
        if (wasOpened) {
            transferEnded()
        }
    }
}
