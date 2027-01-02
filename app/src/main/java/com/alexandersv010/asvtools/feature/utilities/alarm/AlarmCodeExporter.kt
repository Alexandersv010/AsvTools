package com.alexandersv010.asvtools.feature.utilities.alarm

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.pdf.PdfDocument
import android.os.Bundle
import android.os.CancellationSignal
import android.os.ParcelFileDescriptor
import android.print.PageRange
import android.print.PrintAttributes
import android.print.PrintDocumentAdapter
import android.print.PrintDocumentInfo
import android.print.PrintManager
import android.content.Context
import com.alexandersv010.asvtools.R
import com.alexandersv010.asvtools.feature.codes.barcode.BarcodeEncoder
import com.alexandersv010.asvtools.feature.codes.barcode.BarcodeType
import com.alexandersv010.asvtools.feature.codes.generator.QrEncoder
import com.alexandersv010.asvtools.feature.codes.generator.QrErrorCorrection
import java.io.FileOutputStream

/** Genera la vista previa del código de la alarma con ZXing. */
object AlarmCodeEncoder {

    private const val SIZE_PX = 720

    fun bitmap(code: String, format: AlarmCodeFormat): Bitmap = when (format) {
        AlarmCodeFormat.QR -> QrEncoder.bitmap(code, QrErrorCorrection.M, SIZE_PX)
        AlarmCodeFormat.CODE_128 -> BarcodeEncoder.bitmap(
            content = code,
            type = BarcodeType.CODE_128,
            widthPx = SIZE_PX,
            caption = code,
        )
    }
}

/** Envía el código a la impresión del sistema en una hoja A4. */
object AlarmCodePrinter {

    fun print(context: Context, label: String, code: String, bitmap: Bitmap): Boolean {
        val manager = context.getSystemService(PrintManager::class.java) ?: return false
        val jobName = context.getString(R.string.alarm_print_job, label)
        return runCatching {
            manager.print(
                jobName,
                AlarmCodePrintAdapter(context, label, code, bitmap),
                PrintAttributes.Builder()
                    .setMediaSize(PrintAttributes.MediaSize.ISO_A4)
                    .build(),
            )
            true
        }.getOrDefault(false)
    }

    private class AlarmCodePrintAdapter(
        private val context: Context,
        private val label: String,
        private val code: String,
        private val bitmap: Bitmap,
    ) : PrintDocumentAdapter() {

        override fun onLayout(
            oldAttributes: PrintAttributes?,
            newAttributes: PrintAttributes,
            cancellationSignal: CancellationSignal?,
            callback: LayoutResultCallback,
            extras: Bundle?,
        ) {
            if (cancellationSignal?.isCanceled == true) {
                callback.onLayoutCancelled()
                return
            }
            val info = PrintDocumentInfo.Builder(
                context.getString(R.string.alarm_print_file, label),
            )
                .setContentType(PrintDocumentInfo.CONTENT_TYPE_DOCUMENT)
                .setPageCount(1)
                .build()
            callback.onLayoutFinished(info, true)
        }

        override fun onWrite(
            pages: Array<out PageRange>?,
            destination: ParcelFileDescriptor,
            cancellationSignal: CancellationSignal?,
            callback: WriteResultCallback,
        ) {
            if (cancellationSignal?.isCanceled == true) {
                callback.onWriteCancelled()
                return
            }
            try {
                val document = PdfDocument()
                val pageInfo = PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, 1).create()
                val page = document.startPage(pageInfo)
                drawPage(page.canvas)
                document.finishPage(page)
                FileOutputStream(destination.fileDescriptor).use { output ->
                    document.writeTo(output)
                }
                document.close()
                callback.onWriteFinished(arrayOf(PageRange.ALL_PAGES))
            } catch (error: Exception) {
                callback.onWriteFailed(error.message ?: error::class.java.simpleName)
            }
        }

        private fun drawPage(canvas: Canvas) {
            canvas.drawColor(Color.WHITE)
            val titlePaint = Paint().apply {
                isAntiAlias = true
                color = Color.BLACK
                textSize = 24f
                textAlign = Paint.Align.CENTER
            }
            canvas.drawText(label, PAGE_WIDTH / 2f, 80f, titlePaint)

            val side = 400f
            val left = (PAGE_WIDTH - side) / 2f
            val top = 130f
            val target = RectF(left, top, left + side, top + side)
            val bitmapPaint = Paint(Paint.FILTER_BITMAP_FLAG)
            canvas.drawBitmap(bitmap, null, target, bitmapPaint)

            val codePaint = Paint().apply {
                isAntiAlias = true
                color = Color.BLACK
                textSize = 18f
                textAlign = Paint.Align.CENTER
            }
            canvas.drawText(code, PAGE_WIDTH / 2f, top + side + 48f, codePaint)
        }
    }

    private const val PAGE_WIDTH = 595
    private const val PAGE_HEIGHT = 842
}
