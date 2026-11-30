package com.example.utils

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import java.io.File
import kotlin.math.abs
import kotlin.math.sqrt

/**
 * 100% offline, on-device visual similarity matcher for electronic component photos.
 * Computes a compact color + spatial luminance-gradient signature so no images leave the device.
 */
object LocalPhotoMatcher {
  private const val GRID = 32
  private const val COLOR_BINS = 27 // 3x3x3 quantized RGB
  private const val SPATIAL_BINS = 16 // 4x4 grid luminance + edge contrast = 32 floats

  fun computeSignature(imagePath: String): FloatArray? {
    val file = File(imagePath)
    if (!file.exists()) return null
    val options = BitmapFactory.Options().apply { inSampleSize = 4 }
    val raw = BitmapFactory.decodeFile(file.absolutePath, options) ?: return null
    val scaled = Bitmap.createScaledBitmap(raw, GRID, GRID, true)
    if (scaled !== raw) raw.recycle()

    val descriptor = FloatArray(COLOR_BINS + SPATIAL_BINS * 2)
    val blockLum = FloatArray(SPATIAL_BINS)
    val blockEdge = FloatArray(SPATIAL_BINS)
    val blockCount = IntArray(SPATIAL_BINS)

    val pixels = IntArray(GRID * GRID)
    scaled.getPixels(pixels, 0, GRID, 0, 0, GRID, GRID)
    scaled.recycle()

    for (y in 0 until GRID) {
      for (x in 0 until GRID) {
        val c = pixels[y * GRID + x]
        val r = Color.red(c)
        val g = Color.green(c)
        val b = Color.blue(c)

        val rBin = (r * 3 / 256).coerceIn(0, 2)
        val gBin = (g * 3 / 256).coerceIn(0, 2)
        val bBin = (b * 3 / 256).coerceIn(0, 2)
        descriptor[rBin * 9 + gBin * 3 + bBin] += 1f

        val lum = (0.299f * r + 0.587f * g + 0.114f * b) / 255f
        val bx = (x * 4 / GRID).coerceIn(0, 3)
        val by = (y * 4 / GRID).coerceIn(0, 3)
        val bIdx = by * 4 + bx
        blockLum[bIdx] += lum
        blockCount[bIdx] += 1

        if (x + 1 < GRID && y + 1 < GRID) {
          val right = pixels[y * GRID + (x + 1)]
          val down = pixels[(y + 1) * GRID + x]
          val rLum = (0.299f * Color.red(right) + 0.587f * Color.green(right) + 0.114f * Color.blue(right)) / 255f
          val dLum = (0.299f * Color.red(down) + 0.587f * Color.green(down) + 0.114f * Color.blue(down)) / 255f
          blockEdge[bIdx] += abs(lum - rLum) + abs(lum - dLum)
        }
      }
    }

    val totalPx = (GRID * GRID).toFloat()
    for (i in 0 until COLOR_BINS) {
      descriptor[i] /= totalPx
    }
    for (i in 0 until SPATIAL_BINS) {
      val cnt = blockCount[i].coerceAtLeast(1).toFloat()
      descriptor[COLOR_BINS + i] = blockLum[i] / cnt
      descriptor[COLOR_BINS + SPATIAL_BINS + i] = (blockEdge[i] / cnt) * 1.5f
    }

    return normalize(descriptor)
  }

  fun cosineSimilarity(a: FloatArray, b: FloatArray): Float {
    if (a.size != b.size) return 0f
    var dot = 0f
    for (i in a.indices) {
      dot += a[i] * b[i]
    }
    return dot.coerceIn(0f, 1f)
  }

  private fun normalize(v: FloatArray): FloatArray {
    var sumSq = 0f
    for (x in v) sumSq += x * x
    val norm = sqrt(sumSq).coerceAtLeast(1e-6f)
    return FloatArray(v.size) { v[it] / norm }
  }
}
