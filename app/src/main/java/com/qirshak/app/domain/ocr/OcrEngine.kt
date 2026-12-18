package com.qirshak.app.domain.ocr

import ai.onnxruntime.OnnxTensor
import ai.onnxruntime.OrtEnvironment
import ai.onnxruntime.OrtSession
import android.content.Context
import android.graphics.Bitmap
import java.io.Closeable
import java.nio.FloatBuffer
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * قراءة نصوص عربي/إنجليزي من صورة، على الجهاز نفسه: مفيش إنترنت ومفيش سيرفر.
 *
 * الموديلين من PaddleOCR (PP-OCR): واحد بيلقط أسطر النص، والتاني بيقرا السطر العربي.
 * الحجم: ~4.7 ميجا للكشف + ~8 ميجا للتعرف.
 */
class OcrEngine(private val context: Context) : Closeable {

    data class Line(
        val text: String,
        val confidence: Float,
        val top: Int,
        val bottom: Int,
        val left: Int,
        val right: Int,
    )

    private val env: OrtEnvironment by lazy { OrtEnvironment.getEnvironment() }
    private var detSession: OrtSession? = null
    private var recSession: OrtSession? = null

    private val vocab: List<String> by lazy {
        val raw = context.assets.open(DICT_ASSET).bufferedReader(Charsets.UTF_8).readText()
            .split("\n")
        val chars = if (raw.isNotEmpty() && raw.last().isEmpty()) raw.dropLast(1) else raw
        listOf("") + chars + listOf(" ")
    }

    fun isAvailable(): Boolean = runCatching {
        context.assets.open(DET_ASSET).close()
        context.assets.open(REC_ASSET).close()
        context.assets.open(DICT_ASSET).close()
        true
    }.getOrDefault(false)

    /** بيرجّع الأسطر اللي فيها نص، من فوق لتحت. */
    fun recognize(bitmap: Bitmap): List<Line> {
        val det = detSession ?: open(DET_ASSET).also { detSession = it }
        val rec = recSession ?: open(REC_ASSET).also { recSession = it }

        val map = detect(det, bitmap)
        val boxes = boxesFromMask(map, bitmap.width, bitmap.height)
        if (boxes.isEmpty()) return emptyList()

        return boxes.mapNotNull { box ->
            val crop = crop(bitmap, box)
            val (text, conf) = readLine(rec, crop)
            if (text.isBlank()) return@mapNotNull null
            Line(
                text = OcrTextOrder.toLogical(text),
                confidence = conf,
                top = box.top,
                bottom = box.bottom,
                left = box.left,
                right = box.right,
            )
        }
    }

    // ------------------------------------------------------- line by line

    /** سطر واحد في الصورة، من فوق لتحت. */
    data class Band(val top: Int, val bottom: Int)

    /**
     * تقسيم الصورة لسطور بالتقسيم الأفقي للحبر.
     *
     * الشاشات والفواتير المسطحة أسطرها أفقية، والتقسيم ده بيلقط السطور اللي موديل الكشف
     * بيسيبها أو بيلزقها في بعض.
     */
    fun bands(bitmap: Bitmap): List<Band> {
        val w = bitmap.width
        val h = bitmap.height
        if (w < 8 || h < 8) return emptyList()
        val pixels = IntArray(w * h)
        bitmap.getPixels(pixels, 0, w, 0, 0, w, h)
        var sum = 0L
        for (p in pixels) {
            sum += ((p shr 16 and 0xFF) + (p shr 8 and 0xFF) + (p and 0xFF)) / 3
        }
        val lightBackground = sum / (w * h) > 127
        val ink = IntArray(h)
        for (y in 0 until h) {
            var count = 0
            val rowStart = y * w
            for (x in 0 until w) {
                val p = pixels[rowStart + x]
                val luma = ((p shr 16 and 0xFF) + (p shr 8 and 0xFF) + (p and 0xFF)) / 3
                if (if (lightBackground) luma < 160 else luma > 95) count++
            }
            ink[y] = count
        }
        val threshold = max(3, (w * 0.004f).toInt())
        val raw = ArrayList<Band>()
        var start = -1
        for (y in 0 until h) {
            if (ink[y] > threshold && start < 0) start = y
            else if (ink[y] <= threshold && start >= 0) {
                if (y - start >= 10) raw.add(Band(start, y))
                start = -1
            }
        }
        if (start >= 0 && h - start >= 10) raw.add(Band(start, h))
        val merged = ArrayList<Band>()
        for (band in raw) {
            val last = merged.lastOrNull()
            if (last != null && band.top - last.bottom <= 4) {
                merged[merged.size - 1] = Band(last.top, band.bottom)
            } else {
                merged.add(band)
            }
        }
        return merged
    }

    /** قراءة سطر واحد بموديل التعرف (بعد قصّه من الصورة). */
    fun readBand(bitmap: Bitmap, band: Band): Pair<String, Float> {
        val rec = recSession ?: open(REC_ASSET).also { recSession = it }
        val top = band.top.coerceIn(0, bitmap.height - 1)
        val bottom = band.bottom.coerceIn(top + 1, bitmap.height)
        val crop = Bitmap.createBitmap(bitmap, 0, top, bitmap.width, bottom - top)
        return try {
            readLine(rec, crop)
        } finally {
            if (crop !== bitmap) crop.recycle()
        }
    }

    /**
     * تجميع السطور في رسائل: السطور اللي بينها مسافة كبيرة أو اللي جواها وقت/تاريخ
     * بتفتح رسالة جديدة، والباقي بيكمّل نفس الرسالة.
     */
    fun blocks(lines: List<Line>): List<String> {
        if (lines.isEmpty()) return emptyList()
        val sorted = lines.sortedBy { it.top }
        val out = ArrayList<String>()
        val current = StringBuilder()
        var previousBottom = -1
        for (line in sorted) {
            val text = line.text.trim()
            if (text.isEmpty()) continue
            val gap = if (previousBottom < 0) Int.MAX_VALUE else line.top - previousBottom
            val lineHeight = max(1, line.bottom - line.top)
            val startsNew = current.isNotEmpty() && (gap > lineHeight || looksLikeHeader(text))
            if (startsNew) {
                out.add(current.toString().trim())
                current.setLength(0)
            }
            if (current.isNotEmpty()) current.append(' ')
            current.append(text)
            previousBottom = line.bottom
        }
        if (current.isNotEmpty()) out.add(current.toString().trim())
        return out
    }

    private fun looksLikeHeader(text: String): Boolean =
        Regex("""(?i)\b(mon|tue|wed|thu|fri|sat|sun)\b""").containsMatchIn(text) ||
            Regex("""\b\d{1,2}:\d{2}\s*(am|pm)\b""", RegexOption.IGNORE_CASE).containsMatchIn(text)

    /** عدد الحروف والأرقام المفيدة في سطر، للمقارنة بين محركين. */
    fun usefulChars(text: String): Int = text.count { it.isLetterOrDigit() }

    // ---------------------------------------------------------------- detect

    private class Box(val left: Int, val top: Int, val right: Int, val bottom: Int) {
        val height: Int get() = bottom - top
        fun vOverlap(other: Box): Float {
            val top2 = max(top, other.top)
            val bottom2 = min(bottom, other.bottom)
            val overlap = bottom2 - top2
            if (overlap <= 0) return 0f
            return overlap.toFloat() / max(1, min(height, other.height))
        }
    }

    private class DetMap(val width: Int, val height: Int, val data: FloatArray)

    private fun detect(session: OrtSession, bitmap: Bitmap): DetMap {
        val scale = min(1f, DET_MAX_SIDE.toFloat() / max(bitmap.width, bitmap.height))
        val w = max(32, ((bitmap.width * scale).roundToInt() / 32) * 32)
        val h = max(32, ((bitmap.height * scale).roundToInt() / 32) * 32)
        val small = Bitmap.createScaledBitmap(bitmap, w, h, true)
        val pixels = IntArray(w * h)
        small.getPixels(pixels, 0, w, 0, 0, w, h)
        if (small !== bitmap) small.recycle()

        val data = FloatArray(3 * w * h)
        val plane = w * h
        for (i in pixels.indices) {
            val p = pixels[i]
            // BGR زي ما الموديل اتدرب عليه
            data[i] = (((p and 0xFF) / 255f) - 0.485f) / 0.229f
            data[i + plane] = ((((p shr 8) and 0xFF) / 255f) - 0.456f) / 0.224f
            data[i + 2 * plane] = ((((p shr 16) and 0xFF) / 255f) - 0.406f) / 0.225f
        }
        val input = OnnxTensor.createTensor(
            env,
            FloatBuffer.wrap(data),
            longArrayOf(1, 3, h.toLong(), w.toLong()),
        )
        input.use {
            session.run(mapOf("x" to it)).use { result ->
                @Suppress("UNCHECKED_CAST")
                val rows = ((result[0] as OnnxTensor).value as Array<Array<Array<FloatArray>>>)[0][0]
                val mh = rows.size
                val mw = if (mh == 0) 0 else rows[0].size
                val flat = FloatArray(mh * mw)
                for (y in 0 until mh) {
                    rows[y].copyInto(flat, y * mw, 0, min(mw, rows[y].size))
                }
                return DetMap(mw, mh, flat)
            }
        }
    }

    /** الماسك → مكوّنات متصلة → أسطر. */
    private fun boxesFromMask(map: DetMap, imageWidth: Int, imageHeight: Int): List<Box> {
        val mw = map.width
        val mh = map.height
        if (mw <= 0 || mh <= 0) return emptyList()
        val prob = map.data
        if (prob.size < mw * mh) return emptyList()

        val seen = BooleanArray(mw * mh)
        val comps = ArrayList<Box>()
        val stack = IntArray(mw * mh)
        for (start in 0 until mw * mh) {
            if (seen[start] || prob[start] <= DET_THRESHOLD) continue
            var sp = 0
            stack[sp++] = start
            seen[start] = true
            var minX = mw
            var maxX = 0
            var minY = mh
            var maxY = 0
            var count = 0
            while (sp > 0) {
                val idx = stack[--sp]
                val x = idx % mw
                val y = idx / mw
                count++
                if (x < minX) minX = x
                if (x > maxX) maxX = x
                if (y < minY) minY = y
                if (y > maxY) maxY = y
                for (dy in -1..1) {
                    for (dx in -1..1) {
                        val nx = x + dx
                        val ny = y + dy
                        if (nx < 0 || ny < 0 || nx >= mw || ny >= mh) continue
                        val n = ny * mw + nx
                        if (!seen[n] && prob[n] > DET_THRESHOLD) {
                            seen[n] = true
                            if (sp < stack.size) stack[sp++] = n
                        }
                    }
                }
            }
            if (count < 12) continue
            if (maxY - minY < 4) continue
            comps.add(Box(minX, minY, maxX, maxY))
        }
        if (comps.isEmpty()) return emptyList()

        // دمج المكوّنات اللي على نفس السطر
        comps.sortBy { it.top }
        val lines = ArrayList<Box>()
        for (box in comps) {
            val host = lines.firstOrNull { line ->
                line.vOverlap(box) > 0.5f &&
                    box.left - line.right < max(8, line.height) &&
                    line.left - box.right < max(8, line.height)
            }
            if (host == null) {
                lines.add(box)
            } else {
                lines[lines.indexOf(host)] = Box(
                    min(host.left, box.left),
                    min(host.top, box.top),
                    max(host.right, box.right),
                    max(host.bottom, box.bottom),
                )
            }
        }

        val sx = imageWidth.toFloat() / mw
        val sy = imageHeight.toFloat() / mh
        return lines.mapNotNull { b ->
            val left = max(0, (b.left * sx).toInt() - 2)
            val top = max(0, (b.top * sy).toInt() - 2)
            val right = min(imageWidth, ((b.right + 1) * sx).toInt() + 2)
            val bottom = min(imageHeight, ((b.bottom + 1) * sy).toInt() + 2)
            if (right - left < 8 || bottom - top < 6) null else Box(left, top, right, bottom)
        }.sortedBy { it.top }
    }

    // ------------------------------------------------------------------- rec

    private fun crop(bitmap: Bitmap, box: Box): Bitmap =
        Bitmap.createBitmap(bitmap, box.left, box.top, box.right - box.left, box.bottom - box.top)

    private fun readLine(session: OrtSession, crop: Bitmap): Pair<String, Float> {
        val height = REC_HEIGHT
        val width = min(REC_MAX_WIDTH, max(16, (crop.width * height.toFloat() / crop.height).roundToInt()))
        val scaled = Bitmap.createScaledBitmap(crop, width, height, true)
        val pixels = IntArray(width * height)
        scaled.getPixels(pixels, 0, width, 0, 0, width, height)
        if (scaled !== crop) scaled.recycle()

        val plane = width * height
        val data = FloatArray(3 * plane)
        for (i in pixels.indices) {
            val p = pixels[i]
            data[i] = ((((p shr 16) and 0xFF) / 255f) - 0.5f) / 0.5f
            data[i + plane] = ((((p shr 8) and 0xFF) / 255f) - 0.5f) / 0.5f
            data[i + 2 * plane] = (((p and 0xFF) / 255f) - 0.5f) / 0.5f
        }
        val input = OnnxTensor.createTensor(
            env,
            FloatBuffer.wrap(data),
            longArrayOf(1, 3, height.toLong(), width.toLong()),
        )
        input.use {
            session.run(mapOf("x" to it)).use { result ->
                @Suppress("UNCHECKED_CAST")
                val probs = (result[0] as OnnxTensor).value as Array<Array<FloatArray>>
                return decode(probs[0])
            }
        }
        return "" to 0f
    }

    private fun decode(steps: Array<FloatArray>): Pair<String, Float> {
        val sb = StringBuilder()
        var prev = -1
        var sum = 0f
        var count = 0
        for (step in steps) {
            var best = 0
            var bestP = step[0]
            for (k in 1 until step.size) {
                if (step[k] > bestP) {
                    bestP = step[k]
                    best = k
                }
            }
            if (best != 0 && best != prev) {
                if (best < vocab.size) sb.append(vocab[best])
                sum += bestP
                count++
            }
            prev = best
        }
        return sb.toString() to if (count == 0) 0f else sum / count
    }

    private fun open(asset: String): OrtSession {
        val bytes = context.assets.open(asset).use { it.readBytes() }
        return env.createSession(bytes, OrtSession.SessionOptions())
    }

    override fun close() {
        runCatching { detSession?.close() }
        runCatching { recSession?.close() }
        detSession = null
        recSession = null
    }

    companion object {
        private const val DET_ASSET = "ocr/det.onnx"
        private const val REC_ASSET = "ocr/rec.onnx"
        private const val DICT_ASSET = "ocr/dict.txt"
        private const val DET_MAX_SIDE = 960
        private const val DET_THRESHOLD = 0.3f
        private const val REC_HEIGHT = 48
        private const val REC_MAX_WIDTH = 1600
    }
}
