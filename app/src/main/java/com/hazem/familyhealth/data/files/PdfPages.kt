package com.hazem.familyhealth.data.files

import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import java.io.File

/** Small helpers around Android's built-in PdfRenderer (no external viewer needed). */
object PdfPages {

    fun pageCount(file: File): Int = open(file) { it.pageCount }

    /** Renders one page at [widthPx] wide, on a white background. */
    fun render(file: File, index: Int, widthPx: Int): Bitmap = open(file) { renderer ->
        val page = renderer.openPage(index)
        try {
            val w = widthPx.coerceIn(64, 2400)
            val h = (w.toFloat() * page.height / page.width).toInt().coerceAtLeast(1)
            val bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
            bitmap.eraseColor(Color.WHITE)
            page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
            bitmap
        } finally {
            page.close()
        }
    }

    private inline fun <T> open(file: File, block: (PdfRenderer) -> T): T =
        ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY).use { fd ->
            // Closed explicitly: PdfRenderer isn't AutoCloseable on older Android versions
            val renderer = PdfRenderer(fd)
            try { block(renderer) } finally { renderer.close() }
        }
}
