package com.example.util

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.os.Bundle
import android.os.CancellationSignal
import android.os.ParcelFileDescriptor
import android.print.PageRange
import android.print.PrintAttributes
import android.print.PrintDocumentAdapter
import android.print.PrintDocumentInfo
import android.print.PrintManager
import androidx.core.content.FileProvider
import com.example.R
import com.example.data.db.CafeProfileEntity
import com.example.data.db.CustomerEntity
import com.example.data.db.ExpenseEntity
import com.example.data.db.IncomeEntity
import com.example.data.db.InventoryItemEntity
import com.example.data.db.OrderRecordEntity
import com.example.data.db.PaymentTransactionEntity
import com.example.data.db.SettlementEntity
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream

object ReportExportManager {

    fun loadLogoBitmap(context: Context, logoUri: String?): Bitmap? {
        if (!logoUri.isNullOrBlank()) {
            val loaded = runCatching {
                context.contentResolver.openInputStream(Uri.parse(logoUri))?.use { BitmapFactory.decodeStream(it) }
            }.getOrNull()
            if (loaded != null) return loaded
        }
        return runCatching { BitmapFactory.decodeResource(context.resources, R.drawable.cafe_bliss_logo) }.getOrNull()
    }

    fun createBusinessPdfReport(
        context: Context,
        profile: CafeProfileEntity,
        reportTitle: String,
        periodLabel: String,
        totalIncome: Double,
        totalExpenses: Double,
        estimatedProfit: Double,
        income: List<IncomeEntity>,
        expenses: List<ExpenseEntity>,
        orders: List<OrderRecordEntity>,
        transactions: List<PaymentTransactionEntity>,
        settlements: List<SettlementEntity>,
        customers: List<CustomerEntity>,
        inventory: List<InventoryItemEntity>
    ): File {
        val dir = File(context.cacheDir, "reports").apply { mkdirs() }
        val file = File(dir, "CafeBliss_${reportTitle.replace(" ", "_")}_${System.currentTimeMillis() % 10000}.pdf")
        val sym = profile.currencySymbol

        val doc = PdfDocument()
        val page = doc.startPage(PdfDocument.PageInfo.Builder(595, 842, 1).create())
        val c = page.canvas

        // Soft cream/blush header
        c.drawColor(Color.WHITE)
        c.drawRect(0f, 0f, 595f, 118f, Paint().apply { color = Color.parseColor("#FDF0F2") })
        c.drawLine(0f, 118f, 595f, 118f, Paint().apply { color = Color.parseColor("#E3B4BF"); strokeWidth = 2f })

        val logo = loadLogoBitmap(context, profile.logoUri)
        if (logo != null) {
            c.drawBitmap(logo, null, RectF(36f, 24f, 102f, 90f), null)
        }

        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#4A2230")
            textSize = 23f
            typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
        }
        val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#9E5B6E")
            textSize = 11.5f
        }
        c.drawText(profile.cafeName, 118f, 54f, titlePaint)
        c.drawText("$reportTitle • $periodLabel", 118f, 75f, subPaint)
        c.drawText("Generated ${FormatUtils.formatDateTime(System.currentTimeMillis())}", 118f, 93f, Paint(subPaint).apply { textSize = 9.5f })

        val hPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#4A2230")
            textSize = 13f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val bPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#4E3A41")
            textSize = 10.5f
        }
        val rPaint = Paint(bPaint).apply { textAlign = Paint.Align.RIGHT }
        val roseLine = Paint().apply { color = Color.parseColor("#F0DCE1"); strokeWidth = 1f }

        var y = 148f
        c.drawText("Financial Overview (Estimated Profit = Total Income − Total Expenses)", 40f, y, hPaint)
        y += 20f
        c.drawText("Total Income (${income.size} entries)", 44f, y, bPaint)
        c.drawText(FormatUtils.formatCurrency(totalIncome, sym), 330f, y, rPaint)
        y += 16f
        c.drawText("Total Expenses (${expenses.size} entries)", 44f, y, bPaint)
        c.drawText(FormatUtils.formatCurrency(totalExpenses, sym), 330f, y, rPaint)
        y += 16f
        c.drawText("Estimated Profit", 44f, y, hPaint)
        c.drawText(FormatUtils.formatCurrency(estimatedProfit, sym), 330f, y, Paint(rPaint).apply {
            color = Color.parseColor("#C05E77"); typeface = Typeface.DEFAULT_BOLD
        })
        y += 18f
        c.drawText("Orders: ${orders.size}  •  Customers: ${customers.size}  •  Transactions: ${transactions.size}  •  Settlements: ${settlements.size}  •  Stock Items: ${inventory.size}", 44f, y, Paint(bPaint).apply { textSize = 9.5f; color = Color.parseColor("#7D5F69") })
        y += 20f
        c.drawLine(40f, y, 555f, y, roseLine)
        y += 22f

        c.drawText("Recent Income Entries", 40f, y, hPaint); y += 16f
        income.take(9).forEach {
            c.drawText("${it.title.take(28)} (${it.category})", 44f, y, bPaint)
            c.drawText(FormatUtils.formatCurrency(it.amount, sym), 555f, y, rPaint)
            y += 14f
        }
        if (income.isEmpty()) { c.drawText("No income entries in this period.", 44f, y, bPaint); y += 14f }

        y += 10f; c.drawLine(40f, y, 555f, y, roseLine); y += 22f
        c.drawText("Recent Expense Entries", 40f, y, hPaint); y += 16f
        expenses.take(9).forEach {
            c.drawText("${it.title.take(28)} (${it.category})", 44f, y, bPaint)
            c.drawText(FormatUtils.formatCurrency(it.amount, sym), 555f, y, rPaint)
            y += 14f
        }
        if (expenses.isEmpty()) { c.drawText("No expenses recorded in this period.", 44f, y, bPaint); y += 14f }

        y += 10f; c.drawLine(40f, y, 555f, y, roseLine); y += 22f
        c.drawText("Online Payment & Settlement Summary", 40f, y, hPaint); y += 16f
        val settledSum = settlements.filter { it.status == "Settled" }.sumOf { it.netAmount }
        val feesSum = settlements.sumOf { it.gatewayFees }
        c.drawText("Successful Transactions: ${transactions.count { it.status == "Successful" }}", 44f, y, bPaint)
        c.drawText(FormatUtils.formatCurrency(transactions.filter { it.status == "Successful" }.sumOf { it.amount }, sym), 555f, y, rPaint)
        y += 15f
        c.drawText("Bank Settled Net (Fees: ${FormatUtils.formatCurrency(feesSum, sym)})", 44f, y, bPaint)
        c.drawText(FormatUtils.formatCurrency(settledSum, sym), 555f, y, rPaint)

        y += 28f
        c.drawText("Note: Estimated profit differs from audited accounting profit. Manual payment entries are not bank-verified.", 40f, 808f, Paint(bPaint).apply { textSize = 8.5f; color = Color.GRAY })

        doc.finishPage(page)
        FileOutputStream(file).use { doc.writeTo(it) }
        doc.close()
        return file
    }

    fun buildBusinessCsv(
        profile: CafeProfileEntity,
        income: List<IncomeEntity>,
        expenses: List<ExpenseEntity>,
        orders: List<OrderRecordEntity>,
        transactions: List<PaymentTransactionEntity>,
        settlements: List<SettlementEntity>
    ): String {
        val sb = StringBuilder()
        sb.appendLine("Cafe Bliss Report,${FormatUtils.csvEscape(profile.cafeName)},${profile.currencyCode}")
        sb.appendLine()
        sb.appendLine("INCOME")
        sb.appendLine("Date,Title,Category,Amount,Payment Method,Ref,Notes")
        income.forEach {
            sb.appendLine("${FormatUtils.csvEscape(FormatUtils.formatDateTime(it.timestamp))},${FormatUtils.csvEscape(it.title)},${FormatUtils.csvEscape(it.category)},${FormatUtils.formatNumber(it.amount)},${FormatUtils.csvEscape(it.paymentMethod)},${FormatUtils.csvEscape(it.transactionRef)},${FormatUtils.csvEscape(it.notes)}")
        }
        sb.appendLine()
        sb.appendLine("EXPENSES")
        sb.appendLine("Date,Title,Category,Amount,Payment Method,Notes")
        expenses.forEach {
            sb.appendLine("${FormatUtils.csvEscape(FormatUtils.formatDateTime(it.timestamp))},${FormatUtils.csvEscape(it.title)},${FormatUtils.csvEscape(it.category)},${FormatUtils.formatNumber(it.amount)},${FormatUtils.csvEscape(it.paymentMethod)},${FormatUtils.csvEscape(it.notes)}")
        }
        sb.appendLine()
        sb.appendLine("ORDERS")
        sb.appendLine("Date,Order #,Customer,Phone,Amount,Items,Type,Status")
        orders.forEach {
            sb.appendLine("${FormatUtils.csvEscape(FormatUtils.formatDateTime(it.timestamp))},${FormatUtils.csvEscape(it.orderNumber)},${FormatUtils.csvEscape(it.customerName)},${FormatUtils.csvEscape(it.customerPhone)},${FormatUtils.formatNumber(it.orderAmount)},${it.itemCount},${it.orderType},${it.paymentStatus}")
        }
        sb.appendLine()
        sb.appendLine("TRANSACTIONS")
        sb.appendLine("Date,Transaction ID,Amount,Method,App,Customer,Status,Source,Gateway Ref")
        transactions.forEach {
            sb.appendLine("${FormatUtils.csvEscape(FormatUtils.formatDateTime(it.timestamp))},${FormatUtils.csvEscape(it.transactionId)},${FormatUtils.formatNumber(it.amount)},${it.paymentMethod},${FormatUtils.csvEscape(it.paymentApp)},${FormatUtils.csvEscape(it.customerName)},${it.status},${it.source},${FormatUtils.csvEscape(it.gatewayReferenceId)}")
        }
        sb.appendLine()
        sb.appendLine("SETTLEMENTS")
        sb.appendLine("Date,Ref,Gross,Fees,Refunds,Net,Status")
        settlements.forEach {
            sb.appendLine("${FormatUtils.csvEscape(FormatUtils.formatDate(it.settlementDate))},${FormatUtils.csvEscape(it.settlementRef)},${FormatUtils.formatNumber(it.grossAmount)},${FormatUtils.formatNumber(it.gatewayFees)},${FormatUtils.formatNumber(it.refundAmount)},${FormatUtils.formatNumber(it.netAmount)},${it.status}")
        }
        return sb.toString()
    }

    fun savePosterPng(context: Context, bitmap: Bitmap, filename: String): File {
        val dir = File(context.cacheDir, "receipts").apply { mkdirs() }
        val file = File(dir, filename)
        FileOutputStream(file).use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
        return file
    }

    fun shareFile(context: Context, file: File, mimeType: String, title: String) {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, title).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }

    fun printBitmapAsPdf(context: Context, bitmap: Bitmap, jobName: String) {
        val dir = File(context.cacheDir, "receipts").apply { mkdirs() }
        val pdfFile = File(dir, "$jobName.pdf")
        val doc = PdfDocument()
        val page = doc.startPage(PdfDocument.PageInfo.Builder(bitmap.width, bitmap.height, 1).create())
        page.canvas.drawBitmap(bitmap, 0f, 0f, null)
        doc.finishPage(page)
        FileOutputStream(pdfFile).use { doc.writeTo(it) }
        doc.close()
        printPdfFile(context, pdfFile, jobName)
    }

    fun printPdfFile(context: Context, file: File, jobName: String) {
        val printManager = context.getSystemService(Context.PRINT_SERVICE) as? PrintManager ?: return
        val adapter = object : PrintDocumentAdapter() {
            override fun onLayout(
                oldAttributes: PrintAttributes?, newAttributes: PrintAttributes?,
                cancellationSignal: CancellationSignal?, callback: LayoutResultCallback?, extras: Bundle?
            ) {
                if (cancellationSignal?.isCanceled == true) { callback?.onLayoutCancelled(); return }
                callback?.onLayoutFinished(
                    PrintDocumentInfo.Builder("$jobName.pdf").setContentType(PrintDocumentInfo.CONTENT_TYPE_DOCUMENT).build(),
                    true
                )
            }
            override fun onWrite(
                pages: Array<out PageRange>?, destination: ParcelFileDescriptor?,
                cancellationSignal: CancellationSignal?, callback: WriteResultCallback?
            ) {
                runCatching {
                    FileInputStream(file).use { input ->
                        FileOutputStream(destination?.fileDescriptor).use { output -> input.copyTo(output) }
                    }
                }.onSuccess { callback?.onWriteFinished(arrayOf(PageRange.ALL_PAGES)) }
                    .onFailure { callback?.onWriteFailed(it.message) }
            }
        }
        printManager.print(jobName, adapter, null)
    }
}
