package com.downix.app

import android.content.ContentValues
import android.content.Context
import android.media.MediaScannerConnection
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.os.SystemClock
import android.provider.DocumentsContract
import android.provider.MediaStore
import android.webkit.MimeTypeMap
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import okhttp3.Call
import okhttp3.ConnectionPool
import okhttp3.Protocol
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.io.OutputStream
import java.io.RandomAccessFile
import java.nio.ByteBuffer
import java.nio.channels.FileChannel
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.ConcurrentLinkedQueue
import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.atomic.AtomicLongArray
import java.util.concurrent.TimeUnit
import javax.net.ssl.SSLException
import kotlin.coroutines.coroutineContext

/* ------------------------------------------------------------------ */
/*  Public models                                                      */
/* ------------------------------------------------------------------ */

/**
 * WAITING = the download is alive but cannot run right now: no network, Wi-Fi only on mobile data,
 * or a short pause before an automatic retry. It continues by itself. [DownloadUpdate.error] holds the reason text.
 */
enum class DownloadState { QUEUED, WAITING, DOWNLOADING, PAUSED, COMPLETED, FAILED, CANCELED }

/** One progress / state event for a download. Collect from [DownloadEngine.updates]. */
data class DownloadUpdate(
    val id: Long,
    val state: DownloadState,
    val fileName: String,
    val downloadedBytes: Long,
    val totalBytes: Long,              // -1 when the server does not tell the size
    val speedBytesPerSec: Long = 0L,
    val savedUri: String? = null,      // set when COMPLETED
    val error: String? = null,         // set when FAILED
    val savingPercent: Int = -1,       // 0..100 while the finished file is being saved, else -1
    val peers: Int = 0,                // torrents only: connected peers
    val seeds: Int = 0,                // torrents only: connected seeds
    val peerTotal: Int = 0,            // torrents only: peers known in the swarm (connected + not connected)
    val folderRef: String? = null,     // torrents only, set when COMPLETED: folder of a multi-file torrent
    val resumable: Boolean? = null     // links only: can the server continue a half file? null = not known (yet)
) {
    val hasKnownSize: Boolean get() = totalBytes > 0
    val progress: Float
        get() = if (totalBytes > 0) (downloadedBytes.toFloat() / totalBytes).coerceIn(0f, 1f) else 0f
    val percent: Int get() = (progress * 100).toInt()
    val etaSeconds: Long
        get() = if (speedBytesPerSec > 0 && totalBytes > downloadedBytes)
            (totalBytes - downloadedBytes) / speedBytesPerSec else -1L
}

/* ------------------------------------------------------------------ */
/*  Helpers: resizable parallel gate, error types                      */
/* ------------------------------------------------------------------ */

/** Like a Semaphore, but the number of permits can be changed while downloads are running. */
private class Gate(initial: Int) {
    private val limit = MutableStateFlow(initial.coerceAtLeast(1))
    private val running = MutableStateFlow(0)

    fun setLimit(value: Int) {
        limit.value = value.coerceAtLeast(1)
    }

    suspend fun <T> withPermit(block: suspend () -> T): T {
        acquire()
        try {
            return block()
        } finally {
            running.update { it - 1 }
        }
    }

    private suspend fun acquire() {
        while (true) {
            val current = running.value
            if (current < limit.value) {
                if (running.compareAndSet(current, current + 1)) return
            } else {
                combine(running, limit) { r, l -> r < l }.first { it }
            }
        }
    }
}

/** Problem that retrying cannot fix (no space, cannot write the file). */
private class FatalDownloadException(message: String) : IOException(message)

/** HTTP error from the server. 5xx / 408 / 429 are retried, other 4xx are not. */
private class HttpStatusException(val code: Int) : IOException("Server returned HTTP $code")

/** The server answered a range request with the whole file: it cannot serve parts. */
private class RangeRefusedException : IOException("Server does not support partial downloads")

/* ------------------------------------------------------------------ */
/*  Engine                                                             */
/* ------------------------------------------------------------------ */

/**
 * Download engine: HTTP download with pause / resume (Range header), speed tracking,
 * parallel limit, and saving the finished file to Downloads or to the folder picked in Settings.
 *
 * Usage:
 *   val engine = DownloadEngine(context)
 *   engine.start(id = 1, url = "https://...")
 *   engine.pause(1); engine.start(1, url)   // resume continues from the .part file
 *   engine.cancel(1)
 *   engine.updates.collect { update -> ... }
 *
 * The engine does not touch the database. The repository listens to [updates] and persists them.
 *
 * Network aware (Step 6): with no network (or Wi-Fi only on mobile data) a download goes to WAITING and continues
 * by itself when the network is back. Connection problems are retried up to 3 times (2s, 5s, 10s).
 */
class DownloadEngine(
    context: Context,
    private val network: StateFlow<NetworkState> = MutableStateFlow(NetworkState.UNMETERED),
    maxParallel: Int = 3
) {
    private enum class Stop { PAUSE, CANCEL }

    /** State of a single start() call. A new one is created on every start / resume. */
    private class Session {
        @Volatile var stop: Stop? = null
        @Volatile var call: Call? = null
        val calls = CopyOnWriteArrayList<Call>() // the parallel connections of a multi-connection download

        fun cancelAll() {
            call?.cancel()
            calls.forEach { it.cancel() }
        }
    }

    private class Meta(
        @Volatile var fileName: String,
        @Volatile var total: Long,
        @Volatile var mime: String? = null,
        @Volatile var resumable: Boolean? = null
    )

    private val appContext = context.applicationContext
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val gate = Gate(maxParallel)
    private val wifiOnly = MutableStateFlow(false)
    @Volatile private var saveFolder = "" // picked folder (tree URI), blank = Downloads

    /** true = a download may use the network right now. */
    private val allowed: StateFlow<Boolean> = combine(network, wifiOnly) { n, w -> isAllowed(n, w) }
        .stateIn(scope, SharingStarted.Eagerly, isAllowed(network.value, false))

    private val client = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .followRedirects(true)
        .followSslRedirects(true)
        .retryOnConnectionFailure(true)
        // HTTP/2 would squeeze every "connection" into ONE TCP connection, and servers that limit speed per
        // connection then limit the whole download. HTTP/1.1 = every chunk gets its own real TCP connection.
        .protocols(listOf(Protocol.HTTP_1_1))
        .connectionPool(ConnectionPool(16, 5, TimeUnit.MINUTES))
        .build()

    private val _updates = MutableSharedFlow<DownloadUpdate>(
        extraBufferCapacity = 256,
        onBufferOverflow = BufferOverflow.DROP_OLDEST
    )
    val updates: SharedFlow<DownloadUpdate> = _updates.asSharedFlow()

    private val jobs = ConcurrentHashMap<Long, Job>()
    private val sessions = ConcurrentHashMap<Long, Session>()
    private val metas = ConcurrentHashMap<Long, Meta>()

    init {
        // Network lost (or Wi-Fi only switched on while on mobile data): cut the running connections.
        // The retry loop in start() sees that the network is not allowed and waits.
        scope.launch {
            allowed.collect { ok ->
                if (!ok) sessions.values.forEach { it.cancelAll() }
            }
        }
    }

    /* -------------------------- public API -------------------------- */

    /**
     * Start or resume a download. If a .part file for [id] exists, it continues from there.
     * [fileName] null/blank = take the name from the server / URL.
     */
    fun start(id: Long, url: String, fileName: String? = null, knownTotal: Long = -1L) {
        val prev = jobs[id]
        val prevSession = sessions[id]
        if (prev != null && prev.isActive && prevSession?.stop == null) return // already running

        val cleanUrl = normalizeUrl(url)
        val nameFromServer = fileName.isNullOrBlank()
        metas[id] = Meta(
            fileName = if (nameFromServer) guessFileName(cleanUrl) else sanitize(fileName!!),
            total = knownTotal
        )
        val session = Session()
        sessions[id] = session
        publish(id, DownloadState.QUEUED, partialBytes(id))

        val job = scope.launch {
            try {
                prev?.join() // wait until the previous run (if it was just paused) fully stops
                // Real queue time: the download stays "Waiting in queue" and does NOT start until this is over.
                delay(QUEUE_HOLD_MS)
                var attempt = 0
                // Not null = every byte is already here (paused / failed while saving): no network needed.
                var finished: File? = completedFile(id)
                while (finished == null) {
                    awaitNetwork(id)
                    try {
                        finished = gate.withPermit { download(id, cleanUrl, session, nameFromServer) }
                    } catch (e: Throwable) {
                        if (e is CancellationException || session.stop != null || !isRetryable(e)) throw e
                        if (!allowed.value) continue // network problem: wait for the network, no retry is used up
                        if (attempt >= RETRY_DELAYS_SEC.size) throw e
                        val wait = RETRY_DELAYS_SEC[attempt]
                        attempt++
                        publish(
                            id, DownloadState.WAITING, partialBytes(id),
                            error = "Connection problem, retrying ($attempt of ${RETRY_DELAYS_SEC.size})"
                        )
                        delay(wait * 1000L)
                    }
                }
                // Outside the gate: saving does not use the network, so the next download can start now.
                finishDownload(id, session, checkNotNull(finished))
            } catch (t: Throwable) {
                val stop = session.stop
                when {
                    stop != null -> onStopped(id, stop)
                    t is CancellationException -> onStopped(id, Stop.PAUSE)
                    else -> onFailed(id, t)
                }
                if (t is CancellationException) throw t
            } finally {
                jobs.remove(id, coroutineContext[Job])
                if (sessions[id] === session) sessions.remove(id)
            }
        }
        jobs[id] = job
    }

    /** Pause: connection is closed, the .part file is kept so [start] can resume. */
    fun pause(id: Long) {
        val session = sessions[id] ?: return
        session.stop = Stop.PAUSE
        session.cancelAll()
        jobs[id]?.cancel()
    }

    /** Cancel: stops the download and deletes the .part file. */
    fun cancel(id: Long) {
        val job = jobs[id]
        val session = sessions[id]
        if (session != null && job != null && job.isActive) {
            session.stop = Stop.CANCEL
            session.cancelAll()
            job.cancel()
        } else {
            deleteWork(id)
            publish(id, DownloadState.CANCELED, 0L)
        }
    }

    fun isRunning(id: Long): Boolean = jobs[id]?.isActive == true && sessions[id]?.stop == null

    /** Bytes already stored in the .part file (what resume will continue from). */
    fun partialBytes(id: Long): Long {
        val single = partFile(id)
        if (single.exists()) return single.length()
        // multi-connection download: the progress list lives in the .seg file
        val seg = segFile(id)
        if (!mpartFile(id).exists() || !seg.exists()) return 0L
        return runCatching { seg.readLines()[1].split(',').sumOf { it.trim().toLong() } }.getOrDefault(0L)
    }

    /** Remove leftover .part file (use when a download item is deleted from the list). */
    fun deletePartial(id: Long) {
        deleteWork(id)
    }

    /** true = downloads run only on Wi-Fi / unmetered networks. */
    fun setWifiOnly(enabled: Boolean) {
        wifiOnly.value = enabled
    }

    /** Where finished files go, see [SaveLocation]. Used by every download that finishes from now on. */
    fun setSaveFolder(folderUri: String) {
        saveFolder = folderUri
    }

    /** Max downloads running at the same time (at least 1). Can be changed any time. */
    fun setMaxParallel(count: Int) {
        gate.setLimit(count)
    }

    fun shutdown() {
        scope.cancel()
    }

    /* ----------------------- network / retry ----------------------- */

    private suspend fun awaitNetwork(id: Long) {
        if (allowed.value) return
        val reason = if (network.value == NetworkState.METERED && wifiOnly.value) "Waiting for Wi-Fi" else "Waiting for network"
        publish(id, DownloadState.WAITING, partialBytes(id), error = reason)
        allowed.first { it }
        publish(id, DownloadState.QUEUED, partialBytes(id))
    }

    private fun isRetryable(t: Throwable): Boolean = when (t) {
        is FatalDownloadException -> false
        is HttpStatusException -> t.code >= 500 || t.code == 429 || t.code == 408
        is IllegalArgumentException -> false
        is IOException -> true
        else -> false
    }

    /* -------------------------- core work -------------------------- */

    /** @return the work file that now holds the whole download. */
    private suspend fun download(id: Long, url: String, session: Session, nameFromServer: Boolean): File {
        val part = partFile(id)
        publish(id, DownloadState.DOWNLOADING, partialBytes(id))

        // Fast path: several connections at once. Falls back to one connection when the link can't do it.
        if (downloadSegmented(id, url, session, nameFromServer)) return mpartFile(id)

        var restarted = false
        while (true) {
            val existing = if (part.exists()) part.length() else 0L
            val builder = LinkHeaders.apply(Request.Builder().url(url), url)
            if (existing > 0) builder.header("Range", "bytes=$existing-")

            val call = client.newCall(builder.build())
            session.call = call
            if (session.stop != null) throw CancellationException("stopped")

            val done = call.execute().use { resp ->
                transfer(id, session, resp, part, existing, nameFromServer)
            }
            if (done) break
            if (restarted) throw IOException("Server rejected the resume request")
            restarted = true // part file was invalid, loop again from 0
        }

        return part
    }

    /** A work file that is already complete, or null when something still has to be downloaded. */
    private fun completedFile(id: Long): File? {
        val meta = metas[id] ?: return null
        val part = partFile(id)
        if (part.exists()) return part.takeIf { meta.total > 0 && it.length() == meta.total }

        val data = mpartFile(id)
        if (!data.exists()) return null
        val total = runCatching { segFile(id).readLines()[0].split(',')[1].toLong() }.getOrDefault(-1L)
        if (total <= 0 || data.length() != total || partialBytes(id) != total) return null
        meta.total = total
        return data
    }

    /** Copies the finished file to its final folder and cleans up the work files. */
    private suspend fun finishDownload(id: Long, session: Session, file: File) {
        val meta = metas[id]!!
        val size = file.length()
        meta.total = size
        publishSaving(id, size, 0)

        val folder = saveFolder
        val free = file.parentFile?.usableSpace ?: Long.MAX_VALUE
        if (SaveLocation.isOnPhoneStorage(folder) && free < size + MIN_FREE_SPACE) {
            throw FatalDownloadException("Not enough storage space to save the file")
        }

        val uri = try {
            saveFile(id, session, file, meta.fileName, meta.mime, folder)
        } catch (e: CancellationException) {
            throw e // paused / canceled while saving
        } catch (e: Exception) {
            throw FatalDownloadException(e.message ?: "Could not save the file")
        }
        deleteWork(id)
        publish(id, DownloadState.COMPLETED, size, 0L, savedUri = uri)
    }

    /* ------------------ multi-connection download ------------------ */

    /**
     * Like IDM / 1DM: the file is cut into chunks and [CONNECTIONS] connections fetch different chunks at
     * the same time, which is much faster on servers that limit the speed of each single connection.
     * Progress per chunk is kept in a .seg file, so pause / resume / app restart continue where they stopped.
     *
     * @return true = the whole file is in the .mpart file. false = this link can't be done this way
     * (no range support, small file, started with one connection earlier, server refuses extra connections);
     * the caller then downloads with a single connection.
     */
    private suspend fun downloadSegmented(
        id: Long,
        url: String,
        session: Session,
        nameFromServer: Boolean
    ): Boolean {
        // A download that already started with one connection keeps going that way.
        if (partFile(id).let { it.exists() && it.length() > 0 }) return false
        if (session.stop != null) throw CancellationException("stopped")

        // 1. Ask for the first byte: tells the size, whether ranges work, and the file name.
        val probe = client.newCall(
            LinkHeaders.apply(Request.Builder().url(url), url).header("Range", "bytes=0-0").build()
        )
        session.call = probe
        var total = -1L
        var mime: String? = null
        var serverName: String? = null
        probe.execute().use { resp ->
            // 206 = the server serves parts; 200 = it ignored the Range header and sends the whole file
            if (resp.code == 206) metas[id]?.resumable = true
            else if (resp.code == 200) metas[id]?.resumable = false
            if (resp.code == 206) {
                total = parseContentRangeTotal(resp.header("Content-Range")) ?: -1L
                mime = resp.header("Content-Type")?.substringBefore(';')?.trim()
                if (nameFromServer) serverName = fileNameFromHeaders(resp, mime)
            }
        }
        if (total < MULTI_MIN_BYTES) return false

        val meta = metas.getOrPut(id) { Meta(guessFileName(url), total) }
        meta.total = total
        meta.mime = mime
        serverName?.let { meta.fileName = it }

        // 2. Chunks + saved progress.
        val chunk = (total / (CONNECTIONS * 4)).coerceIn(MIN_CHUNK, MAX_CHUNK)
        val count = ((total + chunk - 1) / chunk).toInt()
        val done = AtomicLongArray(count)
        val data = mpartFile(id)
        val seg = segFile(id)
        val saved = if (data.exists()) loadProgress(seg, total, chunk, count) else null
        if (saved != null) {
            for (i in 0 until count) done.set(i, saved[i])
        } else {
            data.delete()
            seg.delete()
        }

        val free = data.parentFile?.usableSpace ?: Long.MAX_VALUE
        // Room for the missing bytes plus the second copy made while saving.
        if (free < (total - sumDone(done)) + roomForCopy(total) + MIN_FREE_SPACE) throw FatalDownloadException("Not enough storage space")

        // 3. Run the connections.
        try {
            RandomAccessFile(data, "rw").use { raf ->
                if (raf.length() != total) raf.setLength(total)
                runWorkers(id, url, session, total, chunk, done, raf.channel)
            }
            if (sumDone(done) != total) throw IOException("Connection lost")
            saveProgress(id, total, chunk, done) // so a pause while saving does not download anything again
        } catch (e: Throwable) {
            val refused = e is RangeRefusedException ||
                (e is HttpStatusException && e.code in FALLBACK_CODES)
            if (refused && sumDone(done) == 0L) {
                deleteWork(id)
                return false // this server does not like extra connections: use one
            }
            saveProgress(id, total, chunk, done)
            throw e
        }
        return true
    }

    private suspend fun runWorkers(
        id: Long,
        url: String,
        session: Session,
        total: Long,
        chunk: Long,
        done: AtomicLongArray,
        channel: FileChannel
    ) {
        coroutineScope {
            val count = done.length()
            val next = AtomicInteger(0)

            // Progress, speed and saving the chunk list every few seconds.
            val ticker = launch {
                var lastBytes = sumDone(done)
                var lastTick = SystemClock.elapsedRealtime()
                var lastSave = lastTick
                var speed = 0L
                publish(id, DownloadState.DOWNLOADING, lastBytes, 0L)
                while (true) {
                    delay(TICK_MS)
                    val now = SystemClock.elapsedRealtime()
                    val dt = now - lastTick
                    if (dt <= 0) continue
                    val bytes = sumDone(done)
                    val instant = (bytes - lastBytes) * 1000 / dt
                    speed = if (speed == 0L) instant else (speed * 6 + instant * 4) / 10
                    lastTick = now
                    lastBytes = bytes
                    publish(id, DownloadState.DOWNLOADING, bytes, speed)
                    if (now - lastSave >= SAVE_EVERY_MS) {
                        saveProgress(id, total, chunk, done)
                        lastSave = now
                    }
                }
            }

            // Chunks given back by a connection the server refused (too many connections for this server).
            val retry = ConcurrentLinkedQueue<Int>()
            val workers = (1..CONNECTIONS).map { number ->
                async {
                    // Connection 1 never gives up; the others quietly step back when the server says "too many".
                    val canRetire = number > 1
                    while (true) {
                        val index = retry.poll() ?: next.getAndIncrement()
                        if (index >= count) break
                        if (done.get(index) < chunkLength(total, chunk, index)) {
                            try {
                                fetchChunk(url, session, total, chunk, index, done, channel)
                            } catch (e: HttpStatusException) {
                                if (canRetire && e.code in FALLBACK_CODES) {
                                    retry.add(index)
                                    break
                                }
                                throw e
                            }
                        }
                    }
                }
            }
            try {
                workers.awaitAll()
                // Anything a stepped-back connection left behind is finished here.
                for (i in 0 until count) {
                    if (done.get(i) < chunkLength(total, chunk, i)) {
                        fetchChunk(url, session, total, chunk, i, done, channel)
                    }
                }
            } finally {
                ticker.cancel()
            }
        }
    }

    /** Downloads one chunk with its own connection and writes it at the right place in the file. */
    private suspend fun fetchChunk(
        url: String,
        session: Session,
        total: Long,
        chunk: Long,
        index: Int,
        done: AtomicLongArray,
        channel: FileChannel
    ) {
        val start = index * chunk
        val length = chunkLength(total, chunk, index)
        val buffer = ByteArray(BUFFER_SIZE)
        var failures = 0

        while (done.get(index) < length) {
            coroutineContext.ensureActive()
            if (session.stop != null) throw CancellationException("stopped")

            val before = done.get(index)
            val request = LinkHeaders.apply(Request.Builder().url(url), url)
                .header("Range", "bytes=${start + before}-${start + length - 1}")
                .build()
            val call = client.newCall(request)
            session.calls.add(call)
            try {
                call.execute().use { resp ->
                    if (resp.code == 200) throw RangeRefusedException()
                    if (resp.code != 206) throw HttpStatusException(resp.code)
                    val input = (resp.body ?: throw IOException("Empty response from server")).byteStream()
                    while (done.get(index) < length) {
                        coroutineContext.ensureActive()
                        val want = minOf(buffer.size.toLong(), length - done.get(index)).toInt()
                        val n = input.read(buffer, 0, want)
                        if (n == -1) break
                        val bytes = ByteBuffer.wrap(buffer, 0, n)
                        var position = start + done.get(index)
                        while (bytes.hasRemaining()) position += channel.write(bytes, position)
                        done.addAndGet(index, n.toLong())
                    }
                }
                if (done.get(index) == before) {
                    // the server closed the connection without sending anything
                    if (++failures > MAX_CHUNK_FAILURES) throw IOException("Connection lost")
                    delay(500)
                } else {
                    failures = 0
                }
            } catch (e: IOException) {
                if (e is HttpStatusException || e is RangeRefusedException || e is FatalDownloadException) throw e
                if (session.stop != null) throw CancellationException("stopped")
                if (++failures > MAX_CHUNK_FAILURES) throw e
                delay(1000)
            } finally {
                session.calls.remove(call)
            }
        }
    }

    private fun saveProgress(id: Long, total: Long, chunk: Long, done: AtomicLongArray) {
        val text = buildString {
            append("1,").append(total).append(',').append(chunk).append('\n')
            for (i in 0 until done.length()) {
                if (i > 0) append(',')
                append(done.get(i))
            }
        }
        runCatching {
            val seg = segFile(id)
            val tmp = File(seg.parentFile, seg.name + ".tmp")
            tmp.writeText(text)
            if (!tmp.renameTo(seg)) {
                seg.delete()
                tmp.renameTo(seg)
            }
        }
    }

    /** @return bytes done per chunk, or null when the file is missing / does not match this download. */
    private fun loadProgress(seg: File, total: Long, chunk: Long, count: Int): LongArray? = runCatching {
        if (!seg.exists()) return@runCatching null
        val lines = seg.readLines()
        val head = lines[0].split(',')
        if (head[0] != "1" || head[1].toLong() != total || head[2].toLong() != chunk) return@runCatching null
        val values = lines[1].split(',').map { it.trim().toLong() }
        if (values.size != count) return@runCatching null
        for (i in 0 until count) {
            if (values[i] < 0 || values[i] > chunkLength(total, chunk, i)) return@runCatching null
        }
        values.toLongArray()
    }.getOrNull()

    /** @return true = finished, false = part file was invalid and has been deleted (restart). */
    private suspend fun transfer(
        id: Long,
        session: Session,
        resp: Response,
        part: File,
        existing: Long,
        nameFromServer: Boolean
    ): Boolean {
        if (resp.code == 416 && existing > 0) {
            part.delete()
            return false
        }
        if (!resp.isSuccessful) throw HttpStatusException(resp.code)
        val body = resp.body ?: throw IOException("Empty response from server")

        val resuming = resp.code == 206 && existing > 0
        val startAt = if (resuming) existing else 0L
        val length = body.contentLength()
        val total = when {
            resp.code == 206 ->
                parseContentRangeTotal(resp.header("Content-Range"))
                    ?: if (length > 0) startAt + length else -1L
            length > 0 -> length
            else -> -1L
        }

        val meta = metas.getOrPut(id) { Meta(guessFileName(resp.request.url.toString()), total) }
        meta.total = total
        meta.mime = resp.header("Content-Type")?.substringBefore(';')?.trim()
        if (nameFromServer) meta.fileName = fileNameFromHeaders(resp, meta.mime)
        val ranges = resp.header("Accept-Ranges")
        meta.resumable = when {
            resp.code == 206 -> true
            existing > 0 -> false // asked for the rest of the file, got the whole file
            ranges?.contains("none", true) == true -> false
            ranges?.contains("bytes", true) == true -> true
            else -> meta.resumable // not told: keep what the first probe found (or unknown)
        }

        if (total > 0) {
            val free = part.parentFile?.usableSpace ?: Long.MAX_VALUE
            if (free < (total - startAt) + roomForCopy(total) + MIN_FREE_SPACE) throw FatalDownloadException("Not enough storage space")
        }

        var downloaded = startAt
        FileOutputStream(part, resuming).use { out ->
            val input = body.byteStream()
            val buffer = ByteArray(BUFFER_SIZE)
            var lastTick = SystemClock.elapsedRealtime()
            var lastBytes = downloaded
            var speed = 0L

            publish(id, DownloadState.DOWNLOADING, downloaded, 0L)

            while (true) {
                coroutineContext.ensureActive()
                val n = input.read(buffer)
                if (n == -1) break
                out.write(buffer, 0, n)
                downloaded += n

                val now = SystemClock.elapsedRealtime()
                val dt = now - lastTick
                if (dt >= TICK_MS) {
                    val instant = (downloaded - lastBytes) * 1000 / dt
                    speed = if (speed == 0L) instant else (speed * 6 + instant * 4) / 10
                    lastTick = now
                    lastBytes = downloaded
                    publish(id, DownloadState.DOWNLOADING, downloaded, speed)
                }
            }
        }

        if (total > 0 && downloaded < total) {
            throw IOException("Connection lost")
        }
        return true
    }

    private fun onStopped(id: Long, stop: Stop) {
        if (stop == Stop.CANCEL) {
            deleteWork(id)
            publish(id, DownloadState.CANCELED, 0L)
        } else {
            publish(id, DownloadState.PAUSED, partialBytes(id))
        }
    }

    private fun onFailed(id: Long, t: Throwable) {
        val message = when (t) {
            is UnknownHostException -> "No internet connection or server not found"
            is SocketTimeoutException -> "Connection timed out"
            is SSLException -> "Secure connection failed"
            is IllegalArgumentException -> "Invalid link"
            else -> t.message?.takeIf { it.isNotBlank() } ?: "Download failed"
        }
        publish(id, DownloadState.FAILED, partialBytes(id), 0L, error = message)
    }

    private fun publish(
        id: Long,
        state: DownloadState,
        downloaded: Long,
        speed: Long = 0L,
        savedUri: String? = null,
        error: String? = null,
        savingPercent: Int = -1
    ) {
        val meta = metas[id]
        _updates.tryEmit(
            DownloadUpdate(
                id = id,
                state = state,
                fileName = meta?.fileName.orEmpty(),
                downloadedBytes = downloaded,
                totalBytes = meta?.total ?: -1L,
                speedBytesPerSec = speed,
                savedUri = savedUri,
                error = error,
                savingPercent = savingPercent,
                resumable = meta?.resumable
            )
        )
    }

    /** Space the finished copy will need on the phone (none when it goes to an SD card). */
    private fun roomForCopy(total: Long): Long = if (SaveLocation.isOnPhoneStorage(saveFolder)) total else 0L

    private fun publishSaving(id: Long, size: Long, percent: Int) {
        publish(id, DownloadState.DOWNLOADING, size, savingPercent = percent)
    }

    /* -------------------------- files -------------------------- */

    private fun partFile(id: Long): File = workFile(id, "part")

    /** Data file of a multi-connection download (full size from the start, filled chunk by chunk). */
    private fun mpartFile(id: Long): File = workFile(id, "mpart")

    /** Chunk progress of a multi-connection download. */
    private fun segFile(id: Long): File = workFile(id, "seg")

    private fun workFile(id: Long, extension: String): File {
        val base = appContext.getExternalFilesDir(null) ?: appContext.filesDir
        val dir = File(base, "partial")
        if (!dir.exists()) dir.mkdirs()
        return File(dir, "$id.$extension")
    }

    /** Deletes every work file of a download. */
    private fun deleteWork(id: Long) {
        partFile(id).delete()
        mpartFile(id).delete()
        segFile(id).delete()
        File(segFile(id).parentFile, segFile(id).name + ".tmp").delete()
    }

    /**
     * Saves to the picked [folder]. If that is not possible any more (folder deleted, SD card removed,
     * access lost) the file goes to Downloads instead, so a finished download is not lost.
     */
    private suspend fun saveFile(
        id: Long,
        session: Session,
        file: File,
        name: String,
        mime: String?,
        folder: String
    ): String {
        if (folder.isNotBlank()) {
            try {
                return saveToFolder(id, session, file, name, folder)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                publishSaving(id, file.length(), 0) // start over, in Downloads
            }
        }
        return saveToPublicDownloads(id, session, file, name, mime)
    }

    private suspend fun saveToFolder(id: Long, session: Session, file: File, name: String, folder: String): String {
        val resolver = appContext.contentResolver
        // The type must match the name, otherwise Android adds a second extension.
        val target = SaveLocation.createFile(resolver, folder, name, mimeFromName(name))
        try {
            val os = resolver.openOutputStream(target) ?: throw IOException("Could not open the file for writing")
            os.use { out -> copyWithProgress(id, session, file, out) }
        } catch (e: Exception) {
            runCatching { DocumentsContract.deleteDocument(resolver, target) }
            throw e
        }
        return target.toString()
    }

    /**
     * Copies the finished file to the public Downloads folder.
     * Android 10+: MediaStore (no permission needed).
     * Android 9 and below: direct write (needs WRITE_EXTERNAL_STORAGE, falls back to the app folder).
     */
    private suspend fun saveToPublicDownloads(
        id: Long,
        session: Session,
        part: File,
        name: String,
        mime: String?
    ): String {
        val type = mime?.takeIf { it.isNotBlank() && it != "application/octet-stream" } ?: mimeFromName(name)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val resolver = appContext.contentResolver
            val values = ContentValues().apply {
                put(MediaStore.Downloads.DISPLAY_NAME, name)
                put(MediaStore.Downloads.MIME_TYPE, type)
                put(MediaStore.Downloads.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS)
                put(MediaStore.Downloads.IS_PENDING, 1)
            }
            val uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
                ?: throw IOException("Could not create the file in Downloads")
            try {
                val os = resolver.openOutputStream(uri) ?: throw IOException("Could not open the file for writing")
                os.use { out -> copyWithProgress(id, session, part, out) }
                val done = ContentValues().apply { put(MediaStore.Downloads.IS_PENDING, 0) }
                resolver.update(uri, done, null, null)
            } catch (e: Exception) {
                resolver.delete(uri, null, null)
                throw e
            }
            return uri.toString()
        }

        var dir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)
        if ((!dir.exists() && !dir.mkdirs()) || !dir.canWrite()) {
            dir = appContext.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS) ?: appContext.filesDir
            if (!dir.exists()) dir.mkdirs()
        }
        val target = uniqueFile(dir, name)
        try {
            target.outputStream().use { out -> copyWithProgress(id, session, part, out) }
        } catch (e: Exception) {
            target.delete()
            throw e
        }
        MediaScannerConnection.scanFile(appContext, arrayOf(target.absolutePath), arrayOf(type), null)
        return Uri.fromFile(target).toString()
    }

    /** Copies [file] into [out] piece by piece, reports the percent and stops on pause / cancel. */
    private suspend fun copyWithProgress(id: Long, session: Session, file: File, out: OutputStream) {
        val size = file.length()
        val buffer = ByteArray(SAVE_BUFFER_SIZE)
        var copied = 0L
        var lastTick = SystemClock.elapsedRealtime()
        file.inputStream().use { input ->
            while (true) {
                coroutineContext.ensureActive()
                if (session.stop != null) throw CancellationException("stopped")
                val n = input.read(buffer)
                if (n == -1) break
                out.write(buffer, 0, n)
                copied += n
                val now = SystemClock.elapsedRealtime()
                if (now - lastTick >= TICK_MS && size > 0) {
                    lastTick = now
                    publishSaving(id, size, (copied * 100 / size).toInt().coerceIn(0, 100))
                }
            }
        }
        out.flush()
    }

    private fun uniqueFile(dir: File, name: String): File {
        var file = File(dir, name)
        if (!file.exists()) return file
        val base = name.substringBeforeLast('.', name)
        val ext = name.substringAfterLast('.', "").let { if (it.isEmpty()) "" else ".$it" }
        var i = 1
        while (file.exists()) {
            file = File(dir, "$base ($i)$ext")
            i++
        }
        return file
    }

    /* -------------------------- helpers -------------------------- */

    companion object {
        private const val BUFFER_SIZE = 128 * 1024
        private const val SAVE_BUFFER_SIZE = 1024 * 1024      // bigger pieces = faster saving
        private const val CONNECTIONS = 16                   // parallel connections per download
        private const val MULTI_MIN_BYTES = 4L * 1024 * 1024 // smaller files use one connection
        private const val MIN_CHUNK = 1L * 1024 * 1024
        private const val MAX_CHUNK = 8L * 1024 * 1024
        private const val MAX_CHUNK_FAILURES = 5
        private const val SAVE_EVERY_MS = 3_000L
        private val FALLBACK_CODES = setOf(403, 429, 503)

        private fun chunkLength(total: Long, chunk: Long, index: Int): Long = minOf(chunk, total - index * chunk)

        private fun sumDone(done: AtomicLongArray): Long {
            var sum = 0L
            for (i in 0 until done.length()) sum += done.get(i)
            return sum
        }
        private const val TICK_MS = 400L
        private const val QUEUE_HOLD_MS = 1000L
        private const val MIN_FREE_SPACE = 5L * 1024 * 1024
        private val RETRY_DELAYS_SEC = longArrayOf(2, 5, 10)

        private fun isAllowed(state: NetworkState, wifiOnly: Boolean): Boolean =
            state != NetworkState.NONE && (!wifiOnly || state == NetworkState.UNMETERED)

        /** Trim and add https:// when the user pasted a link without a scheme. */
        fun normalizeUrl(input: String): String {
            val t = input.trim()
            return if (t.startsWith("http://", true) || t.startsWith("https://", true)) t else "https://$t"
        }

        fun isValidUrl(input: String): Boolean {
            if (input.isBlank()) return false
            val url = normalizeUrl(input).toHttpUrlOrNull() ?: return false
            return url.host.contains('.') || url.host == "localhost"
        }

        private fun parseContentRangeTotal(header: String?): Long? =
            header?.substringAfterLast('/')?.trim()?.toLongOrNull()

        private fun sanitize(name: String): String {
            val cleaned = name
                .replace(Regex("[\\\\/:*?\"<>|\\u0000-\\u001f]"), "_")
                .trim()
                .trimStart('.')
            return cleaned.ifBlank { "download_${System.currentTimeMillis()}" }
        }

        private fun guessFileName(url: String): String {
            val segment = runCatching { Uri.parse(url).lastPathSegment }.getOrNull()
            return sanitize(segment?.let { Uri.decode(it) } ?: "")
        }

        private fun fileNameFromHeaders(resp: Response, mime: String?): String {
            val cd = resp.header("Content-Disposition")
            val fromStar = cd?.let {
                Regex("filename\\*\\s*=\\s*[^']*''([^;]+)", RegexOption.IGNORE_CASE)
                    .find(it)?.groupValues?.get(1)
            }
            val fromPlain = cd?.let {
                Regex("filename\\s*=\\s*\"?([^\";]+)\"?", RegexOption.IGNORE_CASE)
                    .find(it)?.groupValues?.get(1)
            }
            val raw = fromStar?.let { Uri.decode(it.trim().trim('"')) }
                ?: fromPlain?.trim()
                ?: Uri.decode(resp.request.url.pathSegments.lastOrNull().orEmpty())
            var name = sanitize(raw)

            if (!name.contains('.') && !mime.isNullOrBlank()) {
                val ext = MimeTypeMap.getSingleton().getExtensionFromMimeType(mime)
                if (!ext.isNullOrBlank()) name = "$name.$ext"
            }
            return name
        }

        private fun mimeFromName(name: String): String {
            val ext = name.substringAfterLast('.', "").lowercase(Locale.US)
            return MimeTypeMap.getSingleton().getMimeTypeFromExtension(ext) ?: "application/octet-stream"
        }
    }
}

/* ------------------------------------------------------------------ */
/*  Formatting helpers (used by UI and notifications)                  */
/* ------------------------------------------------------------------ */

fun formatBytes(bytes: Long): String {
    if (bytes < 0) return "--"
    if (bytes < 1024) return "$bytes B"
    val units = arrayOf("KB", "MB", "GB", "TB")
    var value = bytes.toDouble()
    var i = -1
    while (value >= 1024 && i < units.lastIndex) {
        value /= 1024
        i++
    }
    return String.format(Locale.US, "%.1f %s", value, units[i])
}

fun formatSpeed(bytesPerSec: Long): String =
    if (bytesPerSec <= 0) "-- /s" else "${formatBytes(bytesPerSec)}/s"

fun formatEta(seconds: Long): String = when {
    seconds < 0 -> "--"
    seconds < 60 -> "${seconds}s"
    seconds < 3600 -> "${seconds / 60}m ${seconds % 60}s"
    else -> "${seconds / 3600}h ${(seconds % 3600) / 60}m"
}
