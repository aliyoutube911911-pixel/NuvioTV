package com.nuvio.tv.ui.screens.stream

import com.nuvio.tv.core.debrid.StreamTextSizeParser
import com.nuvio.tv.domain.model.Stream
import com.nuvio.tv.domain.model.StreamDebridCacheState
import com.nuvio.tv.ui.screens.player.PlayerPlaybackNetworking
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import okhttp3.Request
import java.util.Locale
import kotlin.math.roundToInt

enum class StreamFilterOption(val label: String) {
    ALL("All"),
    READY_NOW("Ready Now"),
    UHD_4K("4K"),
    FHD_1080P("1080p"),
    HD_720P("720p"),
    HDR_DV("HDR / DV"),
    SMALL_SIZE("< 5 GB")
}

enum class StreamSortOption(val label: String) {
    DEFAULT("Default"),
    BEST_READY("Best Ready"),
    QUALITY("Quality"),
    SMALLEST_SIZE("Size ↑")
}

data class BestStreamRecommendation(
    val stream: Stream,
    val streamKey: String,
    val score: Int,
    val resolutionLabel: String?,
    val sizeLabel: String?,
    val isInstantReady: Boolean,
    val isVerifiedNoBuffer: Boolean = false,
    val measuredMbps: Double? = null,
    val estimatedBitrateMbps: Double? = null,
    val isProbing: Boolean = false
) {
    fun summaryLabel(): String {
        val parts = mutableListOf<String>()
        if (isVerifiedNoBuffer) {
            parts.add("Ready • No Buffering")
        } else if (isInstantReady) {
            parts.add("Instant Ready")
        } else {
            parts.add("Best Available")
        }
        resolutionLabel?.let { parts.add(it) }
        sizeLabel?.let { parts.add(it) }
        measuredMbps?.takeIf { it > 0.5 }?.let { mbps ->
            parts.add("${mbps.roundToInt()} Mbps")
        }
        return parts.joinToString(" • ")
    }
}

object BestStreamRecommender {

    private const val PROBE_RANGE_BYTES = 512L * 1024L // 512 KB lightweight probe
    private const val PROBE_TIMEOUT_MS = 3_500L
    private const val MAX_PROBE_CANDIDATES = 3

    fun streamIdentityKey(stream: Stream): String = buildString {
        append(stream.addonName)
        append('|')
        append(stream.url.orEmpty())
        append('|')
        append(stream.infoHash.orEmpty())
        append('|')
        append(stream.ytId.orEmpty())
        append('|')
        append(stream.serverTarget?.toString().orEmpty())
        append('|')
        append(stream.name.orEmpty())
        append('|')
        append(stream.title.orEmpty())
    }

    fun matchesFilter(stream: Stream, filter: StreamFilterOption): Boolean {
        return when (filter) {
            StreamFilterOption.ALL -> true
            StreamFilterOption.READY_NOW -> isInstantReady(stream)
            StreamFilterOption.UHD_4K -> detectResolutionRank(stream) == 4
            StreamFilterOption.FHD_1080P -> detectResolutionRank(stream) == 3
            StreamFilterOption.HD_720P -> detectResolutionRank(stream) == 2
            StreamFilterOption.HDR_DV -> isHdrOrDolbyVision(stream)
            StreamFilterOption.SMALL_SIZE -> {
                val bytes = resolveSizeBytes(stream)
                bytes != null && bytes in 1L..(5L * 1024L * 1024L * 1024L)
            }
        }
    }

    fun sortStreams(
        streams: List<Stream>,
        sortOption: StreamSortOption,
        bestStreamKey: String?
    ): List<Stream> {
        return when (sortOption) {
            StreamSortOption.DEFAULT -> streams
            StreamSortOption.BEST_READY -> streams.sortedWith(
                compareByDescending<Stream> { streamIdentityKey(it) == bestStreamKey }
                    .thenByDescending { scoreStream(it) }
            )
            StreamSortOption.QUALITY -> streams.sortedWith(
                compareByDescending<Stream> { detectResolutionRank(it) }
                    .thenByDescending { isInstantReady(it) }
                    .thenByDescending { scoreStream(it) }
            )
            StreamSortOption.SMALLEST_SIZE -> streams.sortedWith(
                compareBy<Stream> { resolveSizeBytes(it) ?: Long.MAX_VALUE }
                    .thenByDescending { isInstantReady(it) }
            )
        }
    }

    fun isInstantReady(stream: Stream): Boolean {
        if (stream.isExternal()) return false
        if (stream.serverTarget != null) return true
        if (stream.debridResolved || stream.isDirectDebrid()) return true
        if (stream.debridCacheStatus?.state == StreamDebridCacheState.CACHED) return true
        if (stream.debridCacheStatus?.state == StreamDebridCacheState.NOT_CACHED) return false
        val hasDirectHttp = !stream.getStreamUrl().isNullOrBlank() && !stream.isTorrent()
        return hasDirectHttp
    }

    fun detectResolutionRank(stream: Stream): Int {
        val text = searchableText(stream)
        return when {
            Regex("\\b(2160p|4k|uhd)\\b", RegexOption.IGNORE_CASE).containsMatchIn(text) -> 4
            Regex("\\b(1080p|fhd)\\b", RegexOption.IGNORE_CASE).containsMatchIn(text) -> 3
            Regex("\\b(720p|hd)\\b", RegexOption.IGNORE_CASE).containsMatchIn(text) -> 2
            Regex("\\b(480p|360p|sd)\\b", RegexOption.IGNORE_CASE).containsMatchIn(text) -> 1
            stream.qualityValue > 0 -> when {
                stream.qualityValue >= 2160 -> 4
                stream.qualityValue >= 1080 -> 3
                stream.qualityValue >= 720 -> 2
                else -> 1
            }
            else -> 0
        }
    }

    fun detectResolutionLabel(stream: Stream): String? = when (detectResolutionRank(stream)) {
        4 -> "4K"
        3 -> "1080p"
        2 -> "720p"
        1 -> "SD"
        else -> stream.quality?.takeIf { it.isNotBlank() }
    }

    fun isHdrOrDolbyVision(stream: Stream): Boolean {
        val text = searchableText(stream)
        return Regex("\\b(dolby\\s*vision|dovi|dv|hdr10\\+?|hdr)\\b", RegexOption.IGNORE_CASE)
            .containsMatchIn(text)
    }

    fun resolveSizeBytes(stream: Stream): Long? {
        return StreamTextSizeParser.effectiveSizeBytes(stream)?.takeIf { it > 0L }
    }

    fun formatSize(bytes: Long?): String? {
        if (bytes == null || bytes <= 0L) return null
        val gb = bytes / (1024.0 * 1024.0 * 1024.0)
        return if (gb >= 1.0) {
            String.format(Locale.US, "%.1f GB", gb)
        } else {
            val mb = bytes / (1024.0 * 1024.0)
            String.format(Locale.US, "%.0f MB", mb)
        }
    }

    fun scoreStream(stream: Stream): Int {
        if (stream.isExternal()) return -10_000
        if (stream.debridCacheStatus?.state == StreamDebridCacheState.NOT_CACHED) return -5_000

        var score = 0

        // 1. Readiness without stopping (highest weight)
        score += when {
            stream.serverTarget != null -> 520
            stream.debridResolved || stream.isDirectDebrid() -> 480
            stream.debridCacheStatus?.state == StreamDebridCacheState.CACHED -> 460
            !stream.getStreamUrl().isNullOrBlank() && !stream.isTorrent() -> 430
            stream.debridCacheStatus?.state == StreamDebridCacheState.CHECKING -> 140
            stream.isTorrent() -> 70
            else -> 100
        }

        // 2. Resolution & smooth playback balance
        val resRank = detectResolutionRank(stream)
        val sizeBytes = resolveSizeBytes(stream)
        val sizeGb = sizeBytes?.let { it / (1024.0 * 1024.0 * 1024.0) }

        score += when (resRank) {
            4 -> if (sizeGb != null && sizeGb > 28.0) 170 else 225
            3 -> 230 // 1080p is the most reliable non-buffering HD quality
            2 -> 150
            1 -> 70
            else -> 90
        }

        // 3. Reasonable file size for zero-stutter streaming
        if (sizeGb != null) {
            score += when {
                sizeGb in 0.8..14.0 -> 65
                sizeGb in 14.0..25.0 -> 25
                sizeGb > 35.0 -> -90
                else -> 10
            }
        }

        // 4. Source & codec quality
        val text = searchableText(stream)
        if (Regex("\\b(web-?dl|webrip|bluray|blu-ray|bdrip)\\b", RegexOption.IGNORE_CASE).containsMatchIn(text)) {
            score += 40
        }
        if (Regex("\\b(hevc|x265|h\\.?265|x264|h\\.?264|av1)\\b", RegexOption.IGNORE_CASE).containsMatchIn(text)) {
            score += 20
        }
        if (Regex("\\b(cam|hdcam|ts|hdts|telesync|telecine|screener)\\b", RegexOption.IGNORE_CASE).containsMatchIn(text)) {
            score -= 350
        }

        return score
    }

    fun pickInitialBest(streams: List<Stream>, runtimeMinutes: Int?): BestStreamRecommendation? {
        val candidates = streams.filter { !it.isExternal() && it.debridCacheStatus?.state != StreamDebridCacheState.NOT_CACHED }
        val best = candidates.maxByOrNull { scoreStream(it) } ?: return null
        val sizeBytes = resolveSizeBytes(best)
        return BestStreamRecommendation(
            stream = best,
            streamKey = streamIdentityKey(best),
            score = scoreStream(best),
            resolutionLabel = detectResolutionLabel(best),
            sizeLabel = formatSize(sizeBytes),
            isInstantReady = isInstantReady(best),
            estimatedBitrateMbps = estimateBitrateMbps(sizeBytes, runtimeMinutes),
            isProbing = !best.getStreamUrl().isNullOrBlank() && !best.isTorrent()
        )
    }

    suspend fun probeTopCandidates(
        streams: List<Stream>,
        runtimeMinutes: Int?
    ): BestStreamRecommendation? = withContext(Dispatchers.IO) {
        val httpCandidates = streams
            .asSequence()
            .filter { !it.isExternal() && !it.isTorrent() && !it.getStreamUrl().isNullOrBlank() }
            .filter { it.debridCacheStatus?.state != StreamDebridCacheState.NOT_CACHED }
            .sortedByDescending { scoreStream(it) }
            .take(MAX_PROBE_CANDIDATES)
            .toList()

        if (httpCandidates.isEmpty()) {
            return@withContext pickInitialBest(streams, runtimeMinutes)
        }

        val probed = coroutineScope {
            httpCandidates.map { stream ->
                async {
                    probeSingleStream(stream, runtimeMinutes)
                }
            }.awaitAll()
        }

        val bestProbed = probed.maxByOrNull { result ->
            val bonus = if (result.isVerifiedNoBuffer) 300 else if ((result.measuredMbps ?: 0.0) <= 0.0) -250 else 0
            result.score + bonus
        }
        bestProbed ?: pickInitialBest(streams, runtimeMinutes)
    }

    private suspend fun probeSingleStream(
        stream: Stream,
        runtimeMinutes: Int?
    ): BestStreamRecommendation {
        val baseScore = scoreStream(stream)
        val sizeBytes = resolveSizeBytes(stream)
        val estBitrate = estimateBitrateMbps(sizeBytes, runtimeMinutes)
        val url = stream.getStreamUrl()
        if (url.isNullOrBlank()) {
            return BestStreamRecommendation(
                stream = stream,
                streamKey = streamIdentityKey(stream),
                score = baseScore,
                resolutionLabel = detectResolutionLabel(stream),
                sizeLabel = formatSize(sizeBytes),
                isInstantReady = isInstantReady(stream),
                estimatedBitrateMbps = estBitrate,
                isProbing = false
            )
        }

        val measuredMbps = withTimeoutOrNull(PROBE_TIMEOUT_MS) {
            runCatching {
                val requestBuilder = Request.Builder()
                    .url(url)
                    .header("Range", "bytes=0-${PROBE_RANGE_BYTES - 1}")
                stream.behaviorHints?.proxyHeaders?.request?.forEach { (k, v) ->
                    if (!k.equals("Range", ignoreCase = true)) {
                        requestBuilder.header(k, v)
                    }
                }
                val startNs = System.nanoTime()
                PlayerPlaybackNetworking.playbackHttpClient.newCall(requestBuilder.build()).execute().use { response ->
                    if (!response.isSuccessful && response.code != 206) {
                        return@runCatching 0.0
                    }
                    val body = response.body ?: return@runCatching 0.0
                    val buffer = ByteArray(32 * 1024)
                    var readTotal = 0L
                    body.byteStream().use { input ->
                        while (readTotal < PROBE_RANGE_BYTES) {
                            val read = input.read(buffer)
                            if (read <= 0) break
                            readTotal += read
                        }
                    }
                    val elapsedMs = ((System.nanoTime() - startNs) / 1_000_000.0).coerceAtLeast(1.0)
                    if (readTotal <= 0L) 0.0 else (readTotal * 8.0) / (elapsedMs * 1000.0)
                }
            }.getOrDefault(0.0)
        } ?: 0.0

        val requiredMbps = ((estBitrate ?: 10.0) * 1.35).coerceAtLeast(6.0)
        val verifiedNoBuffer = measuredMbps >= requiredMbps

        return BestStreamRecommendation(
            stream = stream,
            streamKey = streamIdentityKey(stream),
            score = baseScore,
            resolutionLabel = detectResolutionLabel(stream),
            sizeLabel = formatSize(sizeBytes),
            isInstantReady = isInstantReady(stream),
            isVerifiedNoBuffer = verifiedNoBuffer,
            measuredMbps = measuredMbps.takeIf { it > 0.0 },
            estimatedBitrateMbps = estBitrate,
            isProbing = false
        )
    }

    private fun estimateBitrateMbps(sizeBytes: Long?, runtimeMinutes: Int?): Double? {
        if (sizeBytes == null || sizeBytes <= 0L) return null
        val mins = (runtimeMinutes ?: 110).coerceIn(15, 300)
        val seconds = mins * 60.0
        return (sizeBytes * 8.0) / (seconds * 1_000_000.0)
    }

    private fun searchableText(stream: Stream): String = buildString {
        append(stream.name.orEmpty()).append(' ')
        append(stream.title.orEmpty()).append(' ')
        append(stream.description.orEmpty()).append(' ')
        append(stream.quality.orEmpty()).append(' ')
        append(stream.behaviorHints?.filename.orEmpty())
    }
}
