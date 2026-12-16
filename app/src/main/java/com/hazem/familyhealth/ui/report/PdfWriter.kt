package com.hazem.familyhealth.ui.report

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.text.Layout
import android.text.SpannableStringBuilder
import android.text.Spanned
import android.text.StaticLayout
import android.text.TextDirectionHeuristics
import android.text.TextPaint
import android.text.style.ForegroundColorSpan
import android.text.style.MetricAffectingSpan
import java.io.File
import kotlin.math.min

/**
 * Minimal A4 page writer on top of Android's PdfDocument.
 * Text goes through StaticLayout, so Arabic is shaped and laid out right-to-left correctly.
 * Content flows down the page and continues on a new page when it runs out of room.
 */
class PdfWriter(
    private val rtl: Boolean,
    private val regular: Typeface,
    private val bold: Typeface,
    private val footerText: (page: Int) -> String,
) {
    private val doc = PdfDocument()
    private var page: PdfDocument.Page? = null
    private var pageNumber = 0
    val canvas: Canvas get() = page!!.canvas
    var y = 0f
        private set

    private val bottomLimit get() = PAGE_H - MARGIN - FOOTER_SPACE

    fun paint(size: Float, color: Int, isBold: Boolean = false) = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        textSize = size
        this.color = color
        typeface = if (isBold) bold else regular
    }

    fun newPage() {
        finishPage()
        pageNumber++
        page = doc.startPage(PdfDocument.PageInfo.Builder(PAGE_W.toInt(), PAGE_H.toInt(), pageNumber).create())
        y = MARGIN
    }

    private fun finishPage() {
        val p = page ?: return
        val footer = paint(8f, 0xFF94A3B8.toInt())
        val text = footerText(pageNumber)
        val w = footer.measureText(text)
        p.canvas.drawLine(MARGIN, PAGE_H - MARGIN - 14f, PAGE_W - MARGIN, PAGE_H - MARGIN - 14f, Paint().apply { color = 0xFFE2E8F0.toInt(); strokeWidth = 0.6f })
        p.canvas.drawText(text, (PAGE_W - w) / 2f, PAGE_H - MARGIN, footer)
        doc.finishPage(p)
        page = null
    }

    /** Makes sure [height] fits on the current page, otherwise starts a new one. */
    fun ensure(height: Float) {
        if (page == null) newPage()
        if (y + height > bottomLimit && y > MARGIN + 1f) newPage()
    }

    fun space(h: Float) { y += h }

    private fun layout(text: CharSequence, paint: TextPaint, width: Int, align: Layout.Alignment = Layout.Alignment.ALIGN_NORMAL): StaticLayout =
        StaticLayout.Builder.obtain(text, 0, text.length, paint, width)
            .setAlignment(align)
            .setTextDirection(if (rtl) TextDirectionHeuristics.RTL else TextDirectionHeuristics.LTR)
            .setLineSpacing(2f, 1f)
            .setIncludePad(false)
            .build()

    /** Paragraph that may span pages: drawn line by line. [inset] narrows it on the reading-start side. */
    fun text(text: CharSequence, paint: TextPaint, inset: Float = 0f, after: Float = 4f, align: Layout.Alignment = Layout.Alignment.ALIGN_NORMAL) {
        if (text.isEmpty()) return
        val width = (CONTENT_W - inset).toInt()
        val l = layout(text, paint, width, align)
        val x = if (rtl) MARGIN else MARGIN + inset
        for (i in 0 until l.lineCount) {
            val top = l.getLineTop(i).toFloat()
            val bottom = l.getLineBottom(i).toFloat()
            ensure(bottom - top)
            canvas.save()
            canvas.translate(x, y - top)
            canvas.clipRect(0f, top, width.toFloat(), bottom)
            l.draw(canvas)
            canvas.restore()
            y += bottom - top
        }
        y += after
    }

    /** "Label: value" with the label in bold. */
    fun field(label: String, value: String, paint: TextPaint, labelColor: Int, inset: Float = 0f) {
        val sb = SpannableStringBuilder()
        sb.append("$label: ", BoldSpan(bold), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
        sb.setSpan(ForegroundColorSpan(labelColor), 0, sb.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
        sb.append(value)
        text(sb, paint, inset, after = 3f)
    }

    /** Coloured band with a white title (section headers). */
    fun band(title: String, color: Int, size: Float = 13f) {
        val p = paint(size, 0xFFFFFFFF.toInt(), isBold = true)
        val l = layout(title, p, (CONTENT_W - 24).toInt())
        val h = l.height + 14f
        ensure(h + 40f) // keep a header together with at least a bit of content
        canvas.drawRoundRect(RectF(MARGIN, y, PAGE_W - MARGIN, y + h), 8f, 8f, Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color = color })
        canvas.save()
        canvas.translate(MARGIN + 12f, y + 7f)
        l.draw(canvas)
        canvas.restore()
        y += h + 8f
    }

    /** Thin side-accent block, used to mark the start of each record. */
    fun accent(color: Int, height: Float) {
        val x = if (rtl) PAGE_W - MARGIN - 3f else MARGIN
        canvas.drawRoundRect(RectF(x, y, x + 3f, y + height), 2f, 2f, Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color = color })
    }

    fun divider(color: Int = 0xFFE2E8F0.toInt()) {
        ensure(10f)
        y += 4f
        canvas.drawLine(MARGIN, y, PAGE_W - MARGIN, y, Paint().apply { this.color = color; strokeWidth = 0.6f })
        y += 6f
    }

    /** Scales a picture to fit the content width (and at most [maxH] tall), centred. */
    fun image(bitmap: Bitmap, maxH: Float = 420f) {
        val scale = min(CONTENT_W / bitmap.width, maxH / bitmap.height).coerceAtMost(1.5f)
        val w = bitmap.width * scale
        val h = bitmap.height * scale
        ensure(h + 6f)
        val left = MARGIN + (CONTENT_W - w) / 2f
        val dst = RectF(left, y, left + w, y + h)
        canvas.drawBitmap(bitmap, Rect(0, 0, bitmap.width, bitmap.height), dst, Paint(Paint.FILTER_BITMAP_FLAG))
        canvas.drawRect(dst, Paint().apply { style = Paint.Style.STROKE; color = 0xFFCBD5E1.toInt(); strokeWidth = 0.5f })
        y += h + 8f
    }

    fun writeTo(file: File) {
        if (page == null && pageNumber == 0) newPage()
        finishPage()
        file.parentFile?.mkdirs()
        file.outputStream().use { doc.writeTo(it) }
        doc.close()
    }

    fun close() {
        runCatching { doc.close() }
    }

    private class BoldSpan(private val tf: Typeface) : MetricAffectingSpan() {
        override fun updateMeasureState(p: TextPaint) { p.typeface = tf }
        override fun updateDrawState(p: TextPaint) { p.typeface = tf }
    }

    companion object {
        const val PAGE_W = 595f   // A4 at 72 dpi
        const val PAGE_H = 842f
        const val MARGIN = 36f
        const val FOOTER_SPACE = 18f
        const val CONTENT_W = PAGE_W - 2 * MARGIN
    }
}
