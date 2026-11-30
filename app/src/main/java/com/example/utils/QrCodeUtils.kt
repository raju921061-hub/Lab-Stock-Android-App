package com.example.utils

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import com.google.zxing.BarcodeFormat
import com.google.zxing.BinaryBitmap
import com.google.zxing.MultiFormatReader
import com.google.zxing.RGBLuminanceSource
import com.google.zxing.common.HybridBinarizer
import com.google.zxing.qrcode.QRCodeWriter
import java.io.File

object QrCodeUtils {
  fun generateQrBitmap(content: String, sizePx: Int = 512): Bitmap {
    val bitMatrix = QRCodeWriter().encode(content, BarcodeFormat.QR_CODE, sizePx, sizePx)
    val width = bitMatrix.width
    val height = bitMatrix.height
    val pixels = IntArray(width * height)
    for (y in 0 until height) {
      val offset = y * width
      for (x in 0 until width) {
        pixels[offset + x] = if (bitMatrix[x, y]) Color.parseColor("#0F172A") else Color.WHITE
      }
    }
    return Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888).apply {
      setPixels(pixels, 0, width, 0, 0, width, height)
    }
  }

  fun decodeQrFromBitmap(bitmap: Bitmap): String? {
    return runCatching {
        val scaled =
          if (bitmap.width > 800 || bitmap.height > 800) {
            val factor = minOf(800f / bitmap.width, 800f / bitmap.height)
            Bitmap.createScaledBitmap(
              bitmap,
              (bitmap.width * factor).toInt().coerceAtLeast(1),
              (bitmap.height * factor).toInt().coerceAtLeast(1),
              true,
            )
          } else {
            bitmap
          }
        val intArray = IntArray(scaled.width * scaled.height)
        scaled.getPixels(intArray, 0, scaled.width, 0, 0, scaled.width, scaled.height)
        val source = RGBLuminanceSource(scaled.width, scaled.height, intArray)
        val binaryBitmap = BinaryBitmap(HybridBinarizer(source))
        MultiFormatReader().decode(binaryBitmap).text
      }
      .getOrNull()
  }

  fun saveQrPng(context: Context, issueCode: String): File {
    val dir = File(context.filesDir, "qr_codes").apply { mkdirs() }
    val safeName = issueCode.replace(Regex("[^A-Za-z0-9_-]"), "_")
    val file = File(dir, "$safeName.png")
    val bitmap = generateQrBitmap(issueCode, 640)
    file.outputStream().use { out -> bitmap.compress(Bitmap.CompressFormat.PNG, 100, out) }
    return file
  }
}
