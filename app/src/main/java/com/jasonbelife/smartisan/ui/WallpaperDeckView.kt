package com.jasonbelife.smartisan.ui

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PixelFormat
import android.graphics.PorterDuff
import android.graphics.RectF
import android.view.HapticFeedbackConstants
import android.view.MotionEvent
import android.view.SurfaceHolder
import android.view.SurfaceView
import android.view.ViewConfiguration
import androidx.compose.ui.unit.dp
import java.util.concurrent.atomic.AtomicLong
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

internal val CardRatio = 0.462f
internal val GridGap = 14.dp

private const val EntryDelay = 100L
private const val EntryStagger = 70L
private const val EntryMillis = 620L
private const val EntrySpread = 2.6f

/**
 * The four wallpapers as a flat 2×2 block drawn on its own surface and its own thread.
 *
 * The cards never touch the Compose render pipeline: no recomposition, no layout, no
 * display-list recording per frame. Entry is a one-shot fly-in; once it lands the thread
 * sleeps until the next tap, so a still page costs nothing.
 */
class WallpaperDeckView(
    context: Context,
    private val assets: List<String>,
    cardWidthPx: Float,
    private val onOpen: (Int) -> Unit,
) : SurfaceView(context), SurfaceHolder.Callback {

    private val density = resources.displayMetrics.density
    private val cardW = cardWidthPx
    private val cardH = cardW / CardRatio
    private val gap = GridGap.value * density
    private val radiusPx = 22f * density
    private val slop = ViewConfiguration.get(context).scaledTouchSlop.toFloat()
    private val lastIndex = assets.lastIndex

    private val lock = Object()
    private val paint = Paint(Paint.FILTER_BITMAP_FLAG)
    private val rimPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.WHITE
        style = Paint.Style.STROKE
        strokeWidth = 1.5f * density
    }
    private val cardRect = RectF(-cardW / 2f, -cardH / 2f, cardW / 2f, cardH / 2f)

    @Volatile private var dirty = true
    @Volatile private var running = false
    @Volatile private var bitmaps: List<Bitmap?> = List(assets.size) { null }
    private var thread: Thread? = null
    private var enteredAt = 0L
    private var entryEnd = 0L
    private var downX = 0f
    private var downY = 0f

    val renderedFrames = AtomicLong(0)
    private val drawNanos = AtomicLong(0)
    private val postNanos = AtomicLong(0)

    /** [frames, total draw ns, total post ns] — the HUD turns the per-second deltas into averages. */
    fun deckStats(): LongArray = longArrayOf(renderedFrames.get(), drawNanos.get(), postNanos.get())

    init {
        holder.addCallback(this)
        holder.setFormat(PixelFormat.TRANSLUCENT)
        setZOrderOnTop(true)
    }

    override fun surfaceCreated(holder: SurfaceHolder) {
        val now = System.nanoTime()
        enteredAt = now
        entryEnd = now + (EntryDelay + EntryStagger * lastIndex + EntryMillis) * 1_000_000L
        running = true
        dirty = true
        thread = Thread({ renderLoop() }, "wallpaper-deck").also { it.start() }
        Thread {
            val loaded = assets.map { decodeCard(it) }
            synchronized(lock) {
                bitmaps = loaded
                dirty = true
                lock.notifyAll()
            }
        }.start()
    }

    override fun surfaceChanged(holder: SurfaceHolder, format: Int, width: Int, height: Int) {
        synchronized(lock) {
            dirty = true
            lock.notifyAll()
        }
    }

    override fun surfaceDestroyed(holder: SurfaceHolder) {
        release()
    }

    fun release() {
        running = false
        synchronized(lock) { lock.notifyAll() }
        thread?.join(500)
        thread = null
        bitmaps.filterNotNull().forEach { it.recycle() }
        bitmaps = List(assets.size) { null }
    }

    private fun renderLoop() {
        // One extra frame past the entry end, so the last draw lands with every card fully in place.
        val entryStop = entryEnd + 50_000_000L
        while (running) {
            synchronized(lock) {
                while (!dirty && running && System.nanoTime() >= entryStop) {
                    try {
                        lock.wait()
                    } catch (_: InterruptedException) {
                    }
                }
            }
            if (!running) break
            val now = System.nanoTime()
            val entering = now < entryStop
            if (dirty || entering) {
                dirty = false
                val t0 = System.nanoTime()
                var canvas: Canvas? = null
                var drawCost = 0L
                try {
                    canvas = holder.lockHardwareCanvas()
                    if (canvas != null) {
                        drawFrame(canvas, now)
                        renderedFrames.incrementAndGet()
                    }
                    drawCost = System.nanoTime() - t0
                } catch (_: Throwable) {
                } finally {
                    if (canvas != null) {
                        try {
                            val tPost = System.nanoTime()
                            holder.unlockCanvasAndPost(canvas)
                            postNanos.addAndGet(System.nanoTime() - tPost)
                        } catch (_: Throwable) {
                        }
                    }
                }
                drawNanos.addAndGet(drawCost)
            }
            if (entering) {
                try {
                    Thread.sleep(2)
                } catch (_: InterruptedException) {
                }
            }
        }
    }

    private fun drawFrame(canvas: Canvas, now: Long) {
        canvas.drawColor(android.graphics.Color.TRANSPARENT, PorterDuff.Mode.CLEAR)
        val w = width.toFloat()
        val h = height.toFloat()
        if (w <= 0f || h <= 0f) return
        val cx = w / 2f
        val cy = h / 2f
        val loaded = bitmaps
        for (i in 0..lastIndex) {
            val bmp = loaded[i] ?: continue
            val enter = ((now - enteredAt - (EntryDelay + EntryStagger * i) * 1_000_000L) /
                (EntryMillis * 1_000_000f)).coerceIn(0f, 1f)
            if (enter <= 0f) continue
            val eased = 1f - (1f - enter) * (1f - enter) * (1f - enter)
            val spread = 1f + (EntrySpread - 1f) * (1f - eased)
            val slotX = (if (i % 2 == 0) -0.5f else 0.5f) * (cardW + gap)
            val slotY = (if (i < 2) -0.5f else 0.5f) * (cardH + gap)
            val alpha = min(1f, enter * 2.5f)
            val scale = 0.82f + 0.18f * eased
            canvas.save()
            canvas.translate(cx + slotX * spread, cy + slotY * spread)
            canvas.scale(scale, scale)
            paint.alpha = (alpha * 255).toInt()
            canvas.drawBitmap(bmp, -cardW / 2f, -cardH / 2f, paint)
            rimPaint.alpha = (0.1f * alpha * 255).toInt()
            canvas.drawRoundRect(cardRect, radiusPx, radiusPx, rimPaint)
            canvas.restore()
        }
    }

    private fun decodeCard(asset: String): Bitmap? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        runCatching {
            context.assets.open("wallpapers/$asset").use { BitmapFactory.decodeStream(it, null, bounds) }
        }
        var sample = 1
        while (bounds.outWidth / (sample * 2) >= cardW) sample *= 2
        val src = runCatching {
            context.assets.open("wallpapers/$asset").use { stream ->
                BitmapFactory.decodeStream(
                    stream,
                    null,
                    BitmapFactory.Options().apply { inSampleSize = sample },
                )
            }
        }.getOrNull() ?: return null
        val cw = cardW.toInt().coerceAtLeast(1)
        val ch = cardH.toInt().coerceAtLeast(1)
        val out = Bitmap.createBitmap(cw, ch, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        val path = Path().apply {
            addRoundRect(RectF(0f, 0f, cw.toFloat(), ch.toFloat()), radiusPx, radiusPx, Path.Direction.CCW)
        }
        canvas.clipPath(path)
        // Cropped and rounded once here, so a frame is a plain blit with no clip.
        val scale = max(cw / src.width.toFloat(), ch / src.height.toFloat())
        val dw = src.width * scale
        val dh = src.height * scale
        canvas.drawBitmap(
            src,
            null,
            RectF((cw - dw) / 2f, (ch - dh) / 2f, (cw + dw) / 2f, (ch + dh) / 2f),
            Paint(Paint.FILTER_BITMAP_FLAG),
        )
        src.recycle()
        return out
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                downX = event.x
                downY = event.y
                parent?.requestDisallowInterceptTouchEvent(true)
                return true
            }
            MotionEvent.ACTION_UP -> {
                if (abs(event.x - downX) < slop && abs(event.y - downY) < slop) tap(event.x, event.y)
                return true
            }
        }
        return super.onTouchEvent(event)
    }

    private fun tap(x: Float, y: Float) {
        val index = (if (y < height / 2f) 0 else 2) + if (x < width / 2f) 0 else 1
        if (index > lastIndex) return
        performHapticFeedback(HapticFeedbackConstants.CONTEXT_CLICK)
        post { onOpen(index) }
    }
}
