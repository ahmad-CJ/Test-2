package com.cadview.app

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import android.os.Bundle
import android.os.CancellationSignal
import android.os.ParcelFileDescriptor
import android.print.*
import androidx.compose.ui.graphics.asAndroidPath
import androidx.core.content.FileProvider
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import kotlin.math.max
import kotlin.math.min

object Pdf {
    /** Renders the whole drawing (visible layers only) as one vector A4 page, black on white. */
    fun render(d: Drawing, title: String, hidden: Set<String>, out: File) {
        val pal = Pal(false)
        val land = d.w >= d.h
        val pw = if (land) 842 else 595; val ph = if (land) 595 else 842
        val doc = PdfDocument()
        val page = doc.startPage(PdfDocument.PageInfo.Builder(pw, ph, 1).create())
        val cv = page.canvas
        cv.drawColor(Color.WHITE)
        val m = 28f; val top = m + 24f; val aw = pw - 2 * m; val ah = ph - top - m
        val s = min(aw / max(d.w, 1e-9), ah / max(d.h, 1e-9)).toFloat()
        val cx = pw / 2f; val cy = top + ah / 2f
        val tp = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.DKGRAY; textSize = 11f }
        cv.drawText(title, m, m + 8f, tp)
        cv.save(); cv.translate(cx, cy); cv.scale(s, -s)
        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeWidth = 0.6f / s }
        for ((c, path) in buildPaths(d, hidden, pal)) { p.color = c; cv.drawPath(path.asAndroidPath(), p) }
        cv.restore()
        val t = Paint(Paint.ANTI_ALIAS_FLAG)
        for (e in d.ents) {
            if (e !is Txt || e.layer in hidden) continue
            val px = (e.h * s).toFloat(); if (px < 3f) continue
            val x = (cx + (e.x - d.ox) * s).toFloat(); val y = (cy - (e.y - d.oy) * s).toFloat()
            t.textSize = px; t.color = pal.fix(d.colorOf(e, pal.ink))
            t.textAlign = when (e.ha) { 1 -> Paint.Align.CENTER; 2 -> Paint.Align.RIGHT; else -> Paint.Align.LEFT }
            cv.save(); cv.rotate(-e.rot.toFloat(), x, y)
            e.s.split("\n").forEachIndexed { i, ln -> cv.drawText(ln, x, y + i * px * 1.4f, t) }
            cv.restore()
        }
        doc.finishPage(page)
        out.outputStream().use { doc.writeTo(it) }
        doc.close()
    }

    fun share(ctx: Context, f: File, name: String) {
        val uri = FileProvider.getUriForFile(ctx, "${ctx.packageName}.fileprovider", f)
        val i = Intent(Intent.ACTION_SEND).apply {
            type = "application/pdf"; putExtra(Intent.EXTRA_STREAM, uri); putExtra(Intent.EXTRA_SUBJECT, name)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        ctx.startActivity(Intent.createChooser(i, "Share PDF").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }

    fun print(ctx: Context, f: File, name: String) {
        val pm = ctx.getSystemService(Context.PRINT_SERVICE) as PrintManager
        pm.print(name, object : PrintDocumentAdapter() {
            override fun onLayout(o: PrintAttributes?, n: PrintAttributes?, cs: CancellationSignal?, cb: LayoutResultCallback?, x: Bundle?) {
                if (cs?.isCanceled == true) { cb?.onLayoutCancelled(); return }
                cb?.onLayoutFinished(PrintDocumentInfo.Builder("$name.pdf").setContentType(PrintDocumentInfo.CONTENT_TYPE_DOCUMENT).setPageCount(1).build(), true)
            }
            override fun onWrite(pages: Array<out PageRange>?, dest: ParcelFileDescriptor?, cs: CancellationSignal?, cb: WriteResultCallback?) {
                try {
                    FileInputStream(f).use { i -> FileOutputStream(dest!!.fileDescriptor).use { o -> i.copyTo(o) } }
                    cb?.onWriteFinished(arrayOf(PageRange.ALL_PAGES))
                } catch (e: Exception) { cb?.onWriteFailed(e.message) }
            }
        }, null)
    }
}
