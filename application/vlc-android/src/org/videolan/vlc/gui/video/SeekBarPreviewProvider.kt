/*
 * ************************************************************************
 *  SeekBarPreviewProvider.kt
 * *************************************************************************
 * Copyright © 2026 Aurora Player authors
 * This program is free software; you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation; either version 2 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program; if not, write to the Free Software
 * Foundation, Inc., 51 Franklin Street, Fifth Floor, Boston MA 02110-1301, USA.
 * **************************************************************************
 *
 *
 */

package org.videolan.vlc.gui.video

import android.content.Context
import android.graphics.Bitmap
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.util.Log
import android.util.LruCache
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicInteger

/**
 * Pure helpers behind the seek bar preview (PRD FR-UX-02).
 *
 * Kept free of Android types so that the arithmetic can be unit-tested on the JVM.
 */
object SeekPreviewTimeline {

    /** A preview frame is cached and requested per second of media. */
    const val BUCKET_MS = 1000L

    /** Index of the cached frame covering [timeMs]. */
    fun bucketFor(timeMs: Long): Long = timeMs.coerceAtLeast(0L) / BUCKET_MS

    /** Position of the thumb on the seek bar, 0..1. */
    fun fractionFor(progress: Int, max: Int): Float =
            if (max <= 0) 0f else (progress.toFloat() / max).coerceIn(0f, 1f)

    /**
     * Horizontal translation that centres a [previewWidth] wide card on [centerX], keeping the card
     * inside a [containerWidth] wide parent.
     */
    fun translationXFor(centerX: Float, previewWidth: Int, containerWidth: Int): Float {
        val maxTranslation = (containerWidth - previewWidth).coerceAtLeast(0).toFloat()
        return (centerX - previewWidth / 2f).coerceIn(0f, maxTranslation)
    }
}

/**
 * Supplies the small preview frames shown above the seek bar while the user scrubs the timeline.
 *
 * Frames are extracted with [MediaMetadataRetriever] on a single background thread, one request at a
 * time, and cached per second of media so that scrubbing back and forth stays cheap. Requests made
 * obsolete by a newer one (or by a media change) are dropped instead of decoded.
 *
 * Call [setMedia] when playback starts, [request] on every scrub step, and [release] with the
 * activity. All callbacks are delivered on the main thread.
 */
class SeekBarPreviewProvider(private val context: Context) {

    private companion object {
        const val TAG = "VLC/SeekBarPreview"
        const val CACHE_ENTRIES = 32
        const val FRAME_WIDTH = 320
    }

    private val cache = object : LruCache<Long, Bitmap>(CACHE_ENTRIES) {
        override fun sizeOf(key: Long, value: Bitmap) = 1
    }
    private val executor = Executors.newSingleThreadExecutor { runnable ->
        Thread(runnable, "aurora-seek-preview").apply { isDaemon = true }
    }
    private val generation = AtomicInteger(0)
    private val mainHandler = Handler(Looper.getMainLooper())

    private var retriever: MediaMetadataRetriever? = null
    private var media: Uri? = null

    @Volatile
    private var released = false

    /**
     * Points the provider at [uri]. The retriever is only rebuilt when the media actually changes,
     * so this is cheap to call on every overlay refresh.
     */
    fun setMedia(uri: Uri) {
        if (released || media == uri) return
        media = uri
        cache.evictAll()
        val token = generation.incrementAndGet()
        executor.execute {
            if (released || token != generation.get()) return@execute
            releaseRetriever()
            retriever = try {
                MediaMetadataRetriever().apply { setDataSource(context, uri) }
            } catch (e: Exception) {
                // Unsupported container, revoked permission or a stream that cannot be indexed:
                // previews are simply not offered for this media.
                Log.w(TAG, "No seek previews for $uri", e)
                null
            }
        }
    }

    /**
     * Asks for the frame covering [timeMs]. [onFrame] runs on the main thread and is not called when
     * the request was superseded or when no frame could be extracted.
     */
    fun request(timeMs: Long, onFrame: (Bitmap) -> Unit) {
        if (released) return
        val bucket = SeekPreviewTimeline.bucketFor(timeMs)
        cache.get(bucket)?.let {
            onFrame(it)
            return
        }
        val token = generation.get()
        executor.execute {
            if (released || token != generation.get()) return@execute
            cache.get(bucket)?.let {
                deliver(it, onFrame)
                return@execute
            }
            val frame = try {
                retriever?.getFrameAtTime(bucket * SeekPreviewTimeline.BUCKET_MS * 1000L,
                        MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
            } catch (e: Exception) {
                Log.w(TAG, "Cannot extract frame at $timeMs", e)
                null
            } ?: return@execute
            val preview = scaleToPreviewWidth(frame)
            cache.put(bucket, preview)
            deliver(preview, onFrame)
        }
    }

    /** Drops cached frames for the current media without closing it. */
    fun clear() {
        cache.evictAll()
    }

    /** Stops the worker and frees the retriever. The provider must not be used afterwards. */
    fun release() {
        if (released) return
        released = true
        generation.incrementAndGet()
        cache.evictAll()
        executor.execute { releaseRetriever() }
        executor.shutdown()
    }

    private fun releaseRetriever() {
        try {
            retriever?.release()
        } catch (e: Exception) {
            Log.w(TAG, "Cannot release retriever", e)
        }
        retriever = null
    }

    private fun scaleToPreviewWidth(frame: Bitmap): Bitmap {
        if (frame.width <= FRAME_WIDTH) return frame
        val height = (frame.height * (FRAME_WIDTH.toFloat() / frame.width)).toInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(frame, FRAME_WIDTH, height, true)
    }

    private fun deliver(bitmap: Bitmap, onFrame: (Bitmap) -> Unit) {
        if (released) return
        mainHandler.post { if (!released) onFrame(bitmap) }
    }
}
