package com.example.util

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.net.Uri
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.qrcode.QRCodeWriter
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel

object QrCodeGenerator {

    /**
     * Generates a standards-compliant UPI payment URI.
     * For reusable merchant QR, pass amount = null.
     */
    fun buildUpiUri(
        upiId: String,
        payeeName: String,
        amount: Double? = null,
        note: String = "Cafe Bliss Payment",
        txRef: String? = null
    ): String {
        val cleanVpa = upiId.trim()
        val builder = Uri.parse("upi://pay").buildUpon()
            .appendQueryParameter("pa", cleanVpa)
            .appendQueryParameter("pn", payeeName.ifBlank { "Cafe Bliss" })
            .appendQueryParameter("cu", "INR")
        if (amount != null && amount > 0.0) {
            builder.appendQueryParameter("am", "%.2f".format(amount))
        }
        if (note.isNotBlank()) {
            builder.appendQueryParameter("tn", note.take(40))
        }
        if (!txRef.isNullOrBlank()) {
            builder.appendQueryParameter("tr", txRef.take(35))
        }
        return builder.build().toString()
    }

    /** Generates a scannable ISO/IEC 18004 QR code bitmap with rose-plum modules on crisp white. */
    fun generateQrBitmap(
        content: String,
        sizePx: Int = 720,
        moduleColor: Int = Color.parseColor("#4A2230"),
        backgroundColor: Int = Color.WHITE
    ): Bitmap {
        val hints = mapOf(
            EncodeHintType.ERROR_CORRECTION to ErrorCorrectionLevel.M,
            EncodeHintType.MARGIN to 2,
            EncodeHintType.CHARACTER_SET to "UTF-8"
        )
        val matrix = QRCodeWriter().encode(content, BarcodeFormat.QR_CODE, sizePx, sizePx, hints)
        val bmp = Bitmap.createBitmap(matrix.width, matrix.height, Bitmap.Config.ARGB_8888)
        for (x in 0 until matrix.width) {
            for (y in 0 until matrix.height) {
                bmp.setPixel(x, y, if (matrix.get(x, y)) moduleColor else backgroundColor)
            }
        }
        return bmp
    }

    /** Creates a shareable/printable Cafe Bliss pink standee poster containing the scannable UPI QR. */
    fun generateBrandedQrPoster(
        cafeName: String,
        upiId: String,
        qrBitmap: Bitmap,
        amountLabel: String?,
        logoBitmap: Bitmap? = null
    ): Bitmap {
        val w = 780
        val h = 1040
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawColor(Color.parseColor("#FDF0F2"))

        val cardPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE }
        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#E3B4BF")
            style = Paint.Style.STROKE
            strokeWidth = 4f
        }
        val cardRect = RectF(44f, 44f, w - 44f, h - 44f)
        c.drawRoundRect(cardRect, 42f, 42f, cardPaint)
        c.drawRoundRect(cardRect, 42f, 42f, borderPaint)

        var y = 110f
        if (logoBitmap != null) {
            val logoRect = RectF((w / 2f) - 52f, y, (w / 2f) + 52f, y + 104f)
            c.drawBitmap(logoBitmap, null, logoRect, null)
            y += 136f
        } else {
            y += 18f
        }

        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#4A2230")
            textSize = 46f
            typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        c.drawText(cafeName.ifBlank { "Cafe Bliss" }, w / 2f, y, titlePaint)
        y += 40f

        val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#A46072")
            textSize = 24f
            textAlign = Paint.Align.CENTER
        }
        c.drawText("Scan & Pay with any UPI App", w / 2f, y, subPaint)
        y += 38f

        val qrSize = 480f
        val qrRect = RectF((w - qrSize) / 2f, y, (w + qrSize) / 2f, y + qrSize)
        c.drawBitmap(qrBitmap, null, qrRect, null)
        y += qrSize + 44f

        if (!amountLabel.isNullOrBlank()) {
            val amtPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#C05E77")
                textSize = 42f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                textAlign = Paint.Align.CENTER
            }
            c.drawText(amountLabel, w / 2f, y, amtPaint)
            y += 42f
        }

        val upiPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#4A2230")
            textSize = 26f
            textAlign = Paint.Align.CENTER
        }
        c.drawText("UPI ID: $upiId", w / 2f, y, upiPaint)
        y += 36f

        val appsPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#8A6D75")
            textSize = 20f
            textAlign = Paint.Align.CENTER
        }
        c.drawText("Google Pay  •  PhonePe  •  Paytm  •  BHIM", w / 2f, y, appsPaint)

        return bmp
    }
}
