package com.downix.app

import android.content.ContentValues
import android.content.Context
import android.media.MediaScannerConnection
import android.net.ConnectivityManager
import android.net.Network
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.os.SystemClock
import android.provider.DocumentsContract
import android.provider.MediaStore
import android.webkit.MimeTypeMap
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Deferred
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
import java.util.concurrent.CopyOnWriteArrayList
import java.net.SocketTimeoutException
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.atomic.AtomicLong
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

/** One piece of a multi-connection download: bytes [start, end). [pos] is the next byte still to fetch. */
private class Seg(val start: Long, @Volatile var end: Long, @Volatile var pos: Long) {
    @Volatile var owned = false // true while a connection is working on it
    val done: Long get() = (minOf(pos, end) - start).coerceAtLeast(0L)
    val left: Long get() = (end - pos).coerceAtLeast(0L)
}

/** All pieces of one download. A free connection takes an unowned piece or splits the biggest running one. */
private class Plan(val total: Long, initial: List<Seg>) {
    private val segs = ArrayList<Seg>(initial)

    @Synchronized fun take(): Seg? {
        segs.firstOrNull { !it.owned && it.pos < it.end }?.let { it.owned = true; return it }
        val victim = segs.filter { it.owned }.maxByOrNull { it.left } ?: return null
        val p = victim.pos
        val e = victim.end
        if (e - p < MIN_SPLIT) return null
        val mid = p + (e - p) / 2
        val piece = Seg(mid, e, mid).also { it.owned = true }
        segs.add(piece)   // add first, then shorten: a saved snapshot never has a gap
        victim.end = mid
        return piece
    }

    @Synchronized fun release(seg: Seg) { seg.owned = false }

    /** true = a free connection would find something to download (an unowned piece or one big enough to split). */
    @Synchronized fun hasWork(): Boolean =
        segs.any { !it.owned && it.pos < it.end } || segs.any { it.owned && it.end - it.pos >= MIN_SPLIT }

    @Synchronized fun progress(): Long = segs.sumOf { it.done }.coerceAtMost(total)

    @Synchronized fun unfinished(): Seg? = segs.firstOrNull { it.pos < it.end }

    @Synchronized fun snapshot(): String = buildString {
        append("2,").append(total).append('\n')
        for (s in segs) append(s.start).append(',').append(s.end).append(',').append(minOf(s.pos, s.end)).append('\n')
    }

    companion object {
        private const val MIN_SPLIT = 2L * 1024 * 1024 // a running piece is split only when 2 MB or more is left
    }
}

/** Problem that retrying cannot fix (no space, cannot write the file). */
private class FatalDownloadException(message: String) : IOException(message)

/** HTTP error from the server. 5xx / 408 / 429 are retried, other 4xx are not. */
private class HttpStatusException(val code: Int) : IOException("Server returned HTTP $code")

/** The server answered a range request with the whole file: it cannot serve parts. */
private class RangeRefusedException : IOException("Server does not support partial downloads")

/** A connection that got no answer at all (connect / first byte timed out): the server may not serve that many connections. */
private class HungConnectionException(cause: Throwable?) : IOException("Server did not answer", cause)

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
 * by itself when the network is back. Connection problems are retried (2s, 5s, 10s, 20s, 30s, 60s; the count starts again whenever it got further).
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
        .connectTimeout(10, TimeUnit.SECONDS)
        // A connection that gets no data for 10 s is cut and opened again (stall detection, like IDM / 1DM).
        .readTimeout(10, TimeUnit.SECONDS)
        .followRedirects(true)
        .followSslRedirects(true)
        .retryOnConnectionFailure(true)
        // HTTP/2 would squeeze every "connection" into ONE TCP connection, and servers that limit speed per
        // connection then limit the whole download. HTTP/1.1 = every piece gets its own real TCP connection.
        .protocols(listOf(Protocol.HTTP_1_1))
        .connectionPool(ConnectionPool(32, 30, TimeUnit.SECONDS))
        .build()

    /** For the first-byte probe: gives up after a few seconds so a hanging server is retried at once. */
    private val probeClient = client.newBuilder().callTimeout(10, TimeUnit.SECONDS).build()

    private val _updates = MutableSharedFlow<DownloadUpdate>(
        extraBufferCapacity = 256,
        onBufferOverflow = BufferOverflow.DROP_OLDEST
    )
    val updates: SharedFlow<DownloadUpdate> = _updates.asSharedFlow()

    private val jobs = ConcurrentHashMap<Long, Job>()
    private val sessions = ConcurrentHashMap<Long, Session>()
    private val metas = ConcurrentHashMap<Long, Meta>()
    /** How many connections a download's server was found to serve (learned while downloading). */
    private val learnedLimit = ConcurrentHashMap<Long, Int>()

    init {
        // Network lost (or Wi-Fi only switched on while on mobile data): cut the running connections.
        // The retry loop in start() sees that the network is not allowed and waits.
        scope.launch {
            allowed.collect { ok ->
                if (!ok) sessions.values.forEach { it.cancelAll() }
            }
        }
        // The phone moved to another network (Wi-Fi <-> mobile data, another Wi-Fi; this happens by itself while the
        // screen is off). The old connections are dead but would only notice after the 10 s read timeout, and some
        // never do. Cut them now: every connection reopens at once on the new network and goes on from where it was.
        runCatching {
            appContext.getSystemService(ConnectivityManager::class.java)?.registerDefaultNetworkCallback(
                object : ConnectivityManager.NetworkCallback() {
                    private var first = true // the first call only reports the network that is already in use
                    override fun onAvailable(network: Network) {
                        if (first) {
                            first = false
                            return
                        }
                        sessions.values.forEach { it.cancelAll() }
                    }
                }
            )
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
                var lastBytes = partialBytes(id)
                // Not null = every byte is already here (paused / failed while saving): no network needed.
                var finished: File? = completedFile(id)
                while (finished == null) {
                    awaitNetwork(id)
                    try {
                        finished = gate.withPermit { download(id, cleanUrl, session, nameFromServer) }
                    } catch (e: Throwable) {
                        if (e is CancellationException || session.stop != null || !isRetryable(e)) throw e
                        if (!allowed.value) continue // network problem: wait for the network, no retry is used up
                        // It got further before it broke: this is a bumpy connection, not a dead link, so the
                        // retries start counting from zero again (a long download may drop many times).
                        val now = partialBytes(id)
                        if (now > lastBytes) attempt = 0
                        lastBytes = now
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
        // multi-connection download: the progress of every piece lives in the .seg file
        if (!mpartFile(id).exists()) return 0L
        return loadPlan(segFile(id))?.progress() ?: 0L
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
        val plan = loadPlan(segFile(id)) ?: return null
        if (data.length() != plan.total || plan.unfinished() != null) return null
        meta.total = plan.total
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
     * Same method as IDM / 1DM ("dynamic segmentation"):
     *  - the file is cut into pieces (one per starting connection), every connection streams its own piece with ONE long request;
     *  - a connection that finishes takes half of the biggest piece that is still running (work stealing),
     *    so all connections stay busy to the very end and very few new requests are needed;
     *  - a connection that gets no data for a few seconds is dropped and opened again (read timeout);
     *  - the extra connections are optional: when the server refuses them (403 / 429 / 503 / timeouts) they step
     *    back quietly and the download goes on with fewer connections.
     * Progress of every piece is kept in a .seg file, so pause / resume / app restart continue where they stopped.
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
        //    A probe that hangs is dropped after a few seconds and tried again by itself (no manual pause / resume).
        var total = -1L
        var mime: String? = null
        var serverName: String? = null
        var tries = 0
        while (true) {
            val probe = probeClient.newCall(
                LinkHeaders.apply(Request.Builder().url(url), url).header("Range", "bytes=0-0").build()
            )
            session.call = probe
            try {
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
                break
            } catch (e: IOException) {
                if (session.stop != null) throw CancellationException("stopped")
                if (++tries >= PROBE_TRIES) throw e
                delay(400)
            }
        }
        if (total < MULTI_MIN_BYTES) return false

        val meta = metas.getOrPut(id) { Meta(guessFileName(url), total) }
        meta.total = total
        meta.mime = mime
        serverName?.let { meta.fileName = it }

        // 2. Pieces + saved progress.
        val data = mpartFile(id)
        val seg = segFile(id)
        val saved = if (data.exists()) loadPlan(seg, total) else null
        val plan = saved ?: run {
            data.delete()
            seg.delete()
            val first = minOf(START_CONNECTIONS, learnedLimit[id] ?: START_CONNECTIONS)
            val count = (total / MIN_PIECE).toInt().coerceIn(1, first)
            val size = (total + count - 1) / count
            Plan(total, (0 until count).map { i ->
                val start = i * size
                Seg(start, minOf(total, start + size), start)
            }.filter { it.end > it.start })
        }

        val free = data.parentFile?.usableSpace ?: Long.MAX_VALUE
        // Room for the missing bytes plus the second copy made while saving.
        if (free < (total - plan.progress()) + roomForCopy(total) + MIN_FREE_SPACE) throw FatalDownloadException("Not enough storage space")

        // 3. Run the connections.
        try {
            RandomAccessFile(data, "rw").use { raf ->
                if (raf.length() != total) raf.setLength(total)
                runWorkers(id, url, session, plan, raf.channel)
            }
            if (plan.unfinished() != null) throw IOException("Connection lost")
            saveProgress(id, plan) // so a pause while saving does not download anything again
        } catch (e: Throwable) {
            val refused = e is RangeRefusedException ||
                (e is HttpStatusException && e.code in FALLBACK_CODES)
            if (refused && plan.progress() == 0L) {
                deleteWork(id)
                return false // this server does not like extra connections: use one
            }
            saveProgress(id, plan)
            throw e
        }
        return true
    }

    private suspend fun runWorkers(
        id: Long,
        url: String,
        session: Session,
        plan: Plan,
        channel: FileChannel
    ) {
        coroutineScope {
            // How many connections this server really serves ("auto" connections, like IDM / 1DM):
            //  - starts at START_CONNECTIONS;
            //  - goes DOWN when a new connection just hangs while the others keep receiving data
            //    (the server limits connections; more would only make everything stall);
            //  - goes UP by two while more connections still make the download faster.
            val ceiling = AtomicInteger(learnedLimit[id] ?: MAX_CONNECTIONS)
            val limit = AtomicInteger(minOf(START_CONNECTIONS, ceiling.get()))
            val active = AtomicInteger(0)
            val counter = AtomicInteger(0)
            val lastMoveAt = AtomicLong(SystemClock.elapsedRealtime())
            val lastHangAt = AtomicLong(0L)
            val workers = CopyOnWriteArrayList<Deferred<Unit>>()

            fun noteHang() {
                val now = SystemClock.elapsedRealtime()
                lastHangAt.set(now)
                // Others still receive data = the server does not serve more connections than it has now.
                // Nothing arrives at all = the network (or the whole server) is the problem: keep the numbers.
                if (now - lastMoveAt.get() < MOVING_MS) {
                    val better = (active.get() - 1).coerceAtLeast(1)
                    if (better < limit.get()) limit.set(better)
                    if (better < ceiling.get()) {
                        ceiling.set(better)
                        learnedLimit[id] = better
                    }
                }
            }

            suspend fun worker(number: Int, startDelay: Long) {
                // Connection 1 never gives up; the others step back quietly when the server does not like them
                // (the progress loop below opens a new one when there is room again).
                val canRetire = number > 1
                if (startDelay > 0) delay(startDelay)
                active.incrementAndGet()
                try {
                    while (true) {
                        if (canRetire && active.get() > limit.get()) break
                        val piece = plan.take() ?: break
                        try {
                            fetchPiece(url, session, piece, channel, canRetire)
                        } catch (e: IOException) {
                            plan.release(piece)
                            if (e is HungConnectionException || (e is HttpStatusException && e.code in FALLBACK_CODES)) noteHang()
                            if (canRetire && e !is FatalDownloadException) break
                            throw e
                        }
                    }
                } finally {
                    active.decrementAndGet()
                }
            }

            fun spawn(startDelay: Long) {
                val number = counter.incrementAndGet()
                workers.add(async { worker(number, startDelay) })
            }

            // Progress, speed, saving the piece list, and the "how many connections" decisions.
            val ticker = launch {
                var lastBytes = plan.progress()
                var lastTick = SystemClock.elapsedRealtime()
                var lastSave = lastTick
                var lastAdapt = lastTick
                var speed = 0L
                var speedAtRaise = 0L
                publish(id, DownloadState.DOWNLOADING, lastBytes, 0L)
                while (true) {
                    delay(TICK_MS)
                    val now = SystemClock.elapsedRealtime()
                    val dt = now - lastTick
                    if (dt <= 0) continue
                    val bytes = plan.progress()
                    if (bytes > lastBytes) lastMoveAt.set(now)
                    val instant = (bytes - lastBytes).coerceAtLeast(0L) * 1000 / dt
                    speed = if (speed == 0L) instant else (speed * 6 + instant * 4) / 10
                    lastTick = now
                    lastBytes = bytes
                    val silent = now - lastMoveAt.get() >= STALL_NOTICE_MS
                    publish(
                        id, DownloadState.DOWNLOADING, bytes, speed,
                        error = if (silent) "No data · reconnecting" else null
                    )
                    if (now - lastSave >= SAVE_EVERY_MS) {
                        saveProgress(id, plan)
                        lastSave = now
                    }
                    if (now - lastAdapt >= ADAPT_MS) {
                        lastAdapt = now
                        if (plan.hasWork()) {
                            val free = limit.get() - active.get()
                            if (free > 0) {
                                // a connection that hung or dropped is replaced
                                repeat(free) { spawn(it * RAMP_MS) }
                            } else if (
                                limit.get() < ceiling.get() &&
                                now - lastHangAt.get() > QUIET_MS &&
                                speed > 0 &&
                                (speedAtRaise == 0L || speed >= speedAtRaise * 115 / 100)
                            ) {
                                // everything is in use and the last raise paid off: try two more
                                speedAtRaise = speed
                                val up = minOf(ceiling.get(), limit.get() + 2)
                                limit.set(up)
                                repeat(up - active.get()) { spawn(it * RAMP_MS) }
                            }
                        }
                    }
                }
            }

            repeat(limit.get()) { spawn(it * RAMP_MS) }
            try {
                // new connections can join while others run, so wait until none is left
                while (true) {
                    val running = workers.filter { it.isActive }
                    if (running.isEmpty()) break
                    running.awaitAll()
                }
                // A piece that a stepped-back connection gave back after the others had finished.
                while (true) {
                    val left = plan.take() ?: break
                    try {
                        fetchPiece(url, session, left, channel, false)
                    } catch (e: IOException) {
                        plan.release(left)
                        throw e
                    }
                }
            } finally {
                ticker.cancel()
            }
        }
    }

    /**
     * Streams one piece with a single long request and writes it at the right place in the file.
     * Stops by itself when another connection has taken the second half of the piece.
     */
    private suspend fun fetchPiece(
        url: String,
        session: Session,
        piece: Seg,
        channel: FileChannel,
        canRetire: Boolean
    ) {
        val buffer = ByteArray(BUFFER_SIZE)
        var failures = 0
        val startPos = piece.pos

        while (piece.pos < piece.end) {
            coroutineContext.ensureActive()
            if (session.stop != null) throw CancellationException("stopped")

            val before = piece.pos
            val request = LinkHeaders.apply(Request.Builder().url(url), url)
                .header("Range", "bytes=$before-${piece.end - 1}")
                .build()
            val call = client.newCall(request)
            session.calls.add(call)
            try {
                call.execute().use { resp ->
                    if (resp.code == 200) throw RangeRefusedException()
                    if (resp.code != 206) throw HttpStatusException(resp.code)
                    val input = (resp.body ?: throw IOException("Empty response from server")).byteStream()
                    while (true) {
                        coroutineContext.ensureActive()
                        val pos = piece.pos
                        val end = piece.end
                        if (pos >= end) break
                        val want = minOf(buffer.size.toLong(), end - pos).toInt()
                        val n = input.read(buffer, 0, want)
                        if (n == -1) break
                        // the piece may have been shortened while this read was waiting
                        val room = minOf(n.toLong(), piece.end - pos).toInt()
                        if (room > 0) {
                            val bytes = ByteBuffer.wrap(buffer, 0, room)
                            var at = pos
                            while (bytes.hasRemaining()) at += channel.write(bytes, at)
                            piece.pos = pos + room
                        }
                        if (room < n) break
                    }
                    if (piece.pos >= piece.end) call.cancel() // the rest of this response is not needed
                }
                if (piece.pos < piece.end && piece.pos == before) {
                    // the server closed the connection without sending anything
                    if (++failures > MAX_CHUNK_FAILURES) {
                        throw if (canRetire && piece.pos == startPos) HungConnectionException(null) else IOException("Connection lost")
                    }
                    delay(500)
                } else {
                    failures = 0
                }
            } catch (e: IOException) {
                if (e is HttpStatusException || e is RangeRefusedException || e is FatalDownloadException) throw e
                if (session.stop != null) throw CancellationException("stopped")
                // An extra connection that hangs gives up at once; the manager then decides how many the server likes.
                if (canRetire && e is SocketTimeoutException) {
                    throw if (piece.pos == startPos) HungConnectionException(e) else e
                }
                if (piece.pos > before) failures = 0 // it did make progress before it broke
                if (++failures > MAX_CHUNK_FAILURES) {
                    throw if (canRetire && piece.pos == startPos) HungConnectionException(e) else e
                }
                delay(700) // stalled / dropped connection: open a fresh one for the rest of the piece
            } finally {
                session.calls.remove(call)
            }
        }
    }

    private fun saveProgress(id: Long, plan: Plan) {
        val text = plan.snapshot()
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

    /** @return the saved pieces, or null when the file is missing / does not match this download. */
    private fun loadPlan(seg: File, expectedTotal: Long? = null): Plan? = runCatching {
        if (!seg.exists()) return@runCatching null
        val lines = seg.readLines()
        val head = lines[0].split(',')
        if (head[0] != "2") return@runCatching null
        val total = head[1].trim().toLong()
        if (expectedTotal != null && total != expectedTotal) return@runCatching null
        val pieces = lines.drop(1).filter { it.isNotBlank() }.map {
            val p = it.split(',')
            Seg(p[0].trim().toLong(), p[1].trim().toLong(), p[2].trim().toLong())
        }
        if (pieces.isEmpty()) return@runCatching null
        for (s in pieces) {
            if (s.start < 0 || s.end > total || s.start >= s.end || s.pos < s.start || s.pos > s.end) return@runCatching null
        }
        var covered = 0L
        for (s in pieces.sortedBy { it.start }) {
            if (s.start > covered) return@runCatching null
            covered = maxOf(covered, s.end)
        }
        if (covered != total) return@runCatching null
        Plan(total, pieces)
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
        private const val START_CONNECTIONS = 8             // connections a download starts with
        private const val MAX_CONNECTIONS = 16               // never more than this, even when it still gets faster
        private const val ADAPT_MS = 6_000L                  // how often the number of connections is reconsidered
        private const val QUIET_MS = 15_000L                 // no new connections for this long after one hung
        private const val MOVING_MS = 5_000L                 // data arrived within this time = others are fine
        private const val STALL_NOTICE_MS = 6_000L           // no data this long = tell the user
        private const val MULTI_MIN_BYTES = 4L * 1024 * 1024 // smaller files use one connection
        private const val MIN_PIECE = 1L * 1024 * 1024      // smallest first piece of a multi-connection download
        private const val RAMP_MS = 150L                     // pause between opening the connections
        private const val PROBE_TRIES = 3
        private const val MAX_CHUNK_FAILURES = 5
        private const val SAVE_EVERY_MS = 3_000L
        private val FALLBACK_CODES = setOf(403, 429, 503)

        private const val TICK_MS = 400L
        private const val QUEUE_HOLD_MS = 1000L
        private const val MIN_FREE_SPACE = 5L * 1024 * 1024
        private val RETRY_DELAYS_SEC = longArrayOf(2, 5, 10, 20, 30, 60)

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
