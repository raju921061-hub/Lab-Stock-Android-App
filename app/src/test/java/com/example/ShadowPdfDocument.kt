package com.example

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.pdf.PdfDocument
import java.io.OutputStream
import org.robolectric.annotation.Implementation
import org.robolectric.annotation.Implements
import org.robolectric.util.ReflectionHelpers
import org.robolectric.util.ReflectionHelpers.ClassParameter

@Implements(PdfDocument::class)
class ShadowPdfDocument {
  private val recordedPages = mutableListOf<PdfDocument.PageInfo>()
  private var activePage: PdfDocument.Page? = null
  private var isClosed = false

  @Implementation
  fun __constructor__() {
    isClosed = false
  }

  @Implementation
  fun startPage(pageInfo: PdfDocument.PageInfo): PdfDocument.Page {
    check(!isClosed) { "document is closed!" }
    check(activePage == null) { "current page is not finished!" }
    val bitmap =
      Bitmap.createBitmap(
        pageInfo.pageWidth.coerceAtLeast(1),
        pageInfo.pageHeight.coerceAtLeast(1),
        Bitmap.Config.ARGB_8888,
      )
    val canvas = Canvas(bitmap)
    val page =
      ReflectionHelpers.callConstructor(
        PdfDocument.Page::class.java,
        ClassParameter.from(Canvas::class.java, canvas),
        ClassParameter.from(PdfDocument.PageInfo::class.java, pageInfo),
      )
    activePage = page
    return page
  }

  @Implementation
  fun finishPage(page: PdfDocument.Page) {
    check(!isClosed) { "document is closed!" }
    check(activePage === page) { "invalid page" }
    ReflectionHelpers.callInstanceMethod<Any?>(page, "finish")
    recordedPages += page.info
    activePage = null
  }

  @Implementation
  fun getPages(): List<PdfDocument.PageInfo> = recordedPages.toList()

  @Implementation
  fun writeTo(out: OutputStream) {
    check(!isClosed) { "document is closed!" }
    check(activePage == null) { "current page is not finished!" }
    val pageCount = recordedPages.size.coerceAtLeast(1)
    val content = buildString {
      append("%PDF-1.4\n")
      append("1 0 obj\n<< /Type /Catalog /Pages 2 0 R >>\nendobj\n")
      append("2 0 obj\n<< /Type /Pages /Kids [3 0 R] /Count $pageCount >>\nendobj\n")
      append(
        "3 0 obj\n<< /Type /Page /Parent 2 0 R /MediaBox [0 0 595 842] >>\nendobj\n"
      )
      append("trailer\n<< /Root 1 0 R >>\n%%EOF\n")
    }
    out.write(content.toByteArray(Charsets.US_ASCII))
  }

  @Implementation
  fun close() {
    isClosed = true
    activePage = null
  }
}
