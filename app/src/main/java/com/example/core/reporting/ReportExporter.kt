package com.example.core.reporting

import android.content.Context
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import androidx.core.content.res.ResourcesCompat
import com.example.R
import com.example.core.database.*
import com.example.core.model.AppLanguage
import com.example.core.model.MoneyMath
import com.example.core.model.MosqueClock
import java.io.File
import java.io.FileOutputStream

/**
 * Generates real A4 B&W-friendly PDF documents (using bundled Noto Sans Bengali typeface)
 * and RFC-4180 UTF-8 CSV exports with spreadsheet formula-injection neutralization.
 */
class ReportExporter(
    private val context: Context,
    private val clock: MosqueClock
) {
    private fun loadBengaliTypeface(): Typeface {
        return try {
            ResourcesCompat.getFont(context, R.font.noto_sans_bengali) ?: Typeface.DEFAULT
        } catch (_: Exception) {
            Typeface.DEFAULT
        }
    }

    fun exportMonthlyStatementPdf(
        mosque: MosqueEntity,
        periodLabel: String,
        accountBalances: List<AccountBalanceRow>,
        fundBalances: List<FundBalanceRow>,
        recentEntries: List<JournalEntryEntity>,
        lang: AppLanguage,
        useBanglaDigits: Boolean
    ): File {
        val doc = PdfDocument()
        val pageWidth = 595 // A4 @ 72dpi
        val pageHeight = 842
        val margin = 40f
        val tf = loadBengaliTypeface()

        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = Typeface.create(tf, Typeface.BOLD)
            textSize = 15f
            color = Color.BLACK
        }
        val subtitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = tf
            textSize = 10f
            color = Color.DKGRAY
        }
        val sectionPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = Typeface.create(tf, Typeface.BOLD)
            textSize = 11.5f
            color = Color.BLACK
        }
        val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = tf
            textSize = 9.5f
            color = Color.BLACK
        }
        val linePaint = Paint().apply {
            color = Color.LTGRAY
            strokeWidth = 0.8f
        }

        var pageNum = 1
        var pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNum).create()
        var page = doc.startPage(pageInfo)
        var canvas = page.canvas
        var y = margin + 12f

        fun drawHeader() {
            canvas.drawText(mosque.nameBn, margin, y, titlePaint)
            y += 16f
            val sub = buildString {
                if (mosque.address.isNotBlank()) append("${mosque.address} • ")
                append("প্রতিবেদন কাল: $periodLabel • মুদ্রা: ${mosque.currencyCode}")
            }
            canvas.drawText(sub, margin, y, subtitlePaint)
            y += 12f
            canvas.drawText("তৈরির তারিখ: ${clock.todayIso(mosque.zoneId)} (পোস্টকৃত লেনদেন ভিত্তিক)", margin, y, subtitlePaint)
            y += 10f
            canvas.drawLine(margin, y, pageWidth - margin, y, linePaint)
            y += 18f
        }

        fun ensureSpace(needed: Float) {
            if (y + needed > pageHeight - 54f) {
                canvas.drawText("পৃষ্ঠা $pageNum", pageWidth - margin - 45f, pageHeight - 24f, subtitlePaint)
                doc.finishPage(page)
                pageNum++
                pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNum).create()
                page = doc.startPage(pageInfo)
                canvas = page.canvas
                y = margin + 12f
                drawHeader()
            }
        }

        drawHeader()

        // Section 1: Cash & Bank Accounts
        canvas.drawText("১. হিসাবভিত্তিক স্থিতি (নগদ / ব্যাংক / ওয়ালেট)", margin, y, sectionPaint)
        y += 16f
        accountBalances.filter { it.type == "ASSET" }.forEach { acc ->
            ensureSpace(16f)
            canvas.drawText("${acc.code}  ${acc.nameBn}", margin, y, bodyPaint)
            val amt = MoneyMath.formatMoney(acc.netBalanceMinor, mosque.currencyCode, lang, useBanglaDigits)
            canvas.drawText(amt, pageWidth - margin - 110f, y, bodyPaint)
            y += 15f
        }
        y += 10f

        // Section 2: Funds Summary
        ensureSpace(32f)
        canvas.drawText("২. তহবিলভিত্তিক স্থিতি", margin, y, sectionPaint)
        y += 16f
        fundBalances.forEach { f ->
            ensureSpace(16f)
            val label = "${f.code}  ${f.nameBn}" + if (f.restricted) " (সংরক্ষিত)" else ""
            canvas.drawText(label, margin, y, bodyPaint)
            val amt = MoneyMath.formatMoney(f.netResourceMinor, mosque.currencyCode, lang, useBanglaDigits)
            canvas.drawText(amt, pageWidth - margin - 110f, y, bodyPaint)
            y += 15f
        }
        y += 10f

        // Section 3: Trial Balance Verification
        ensureSpace(40f)
        val totalDr = accountBalances.sumOf { it.totalDebitMinor }
        val totalCr = accountBalances.sumOf { it.totalCreditMinor }
        canvas.drawText("৩. ট্রায়াল ব্যালেন্স যাচাই", margin, y, sectionPaint)
        y += 16f
        canvas.drawText(
            "মোট ডেবিট: ${MoneyMath.formatMoney(totalDr, mosque.currencyCode, lang, useBanglaDigits)}   |   মোট ক্রেডিট: ${MoneyMath.formatMoney(totalCr, mosque.currencyCode, lang, useBanglaDigits)}",
            margin, y, bodyPaint
        )
        y += 20f

        // Section 4: Posted Ledger Register
        ensureSpace(32f)
        canvas.drawText("৪. খতিয়ান তালিকা (সাম্প্রতিক পোস্টকৃত লেনদেন)", margin, y, sectionPaint)
        y += 16f
        recentEntries.filter { it.status == "POSTED" }.take(60).forEach { e ->
            ensureSpace(16f)
            val lineText = "${e.localDate}  ${e.receiptNo ?: "-"}  ${e.memo.take(38)}"
            canvas.drawText(lineText, margin, y, bodyPaint)
            val amt = MoneyMath.formatMoney(e.totalAmountMinor, mosque.currencyCode, lang, useBanglaDigits)
            canvas.drawText(amt, pageWidth - margin - 110f, y, bodyPaint)
            y += 14f
        }

        // Signatory block
        ensureSpace(64f)
        y += 24f
        canvas.drawLine(margin, y, margin + 130f, y, linePaint)
        canvas.drawLine(pageWidth - margin - 130f, y, pageWidth - margin, y, linePaint)
        y += 13f
        canvas.drawText("অর্থ সম্পাদক / কোষাধ্যক্ষ", margin, y, subtitlePaint)
        canvas.drawText("সভাপতি / সাধারণ সম্পাদক", pageWidth - margin - 130f, y, subtitlePaint)
        canvas.drawText("পৃষ্ঠা $pageNum", pageWidth - margin - 45f, pageHeight - 24f, subtitlePaint)

        doc.finishPage(page)

        val dir = File(context.cacheDir, "exports").apply { mkdirs() }
        val file = File(dir, "mihrab_statement_${clock.todayIso(mosque.zoneId)}.pdf")
        FileOutputStream(file).use { out -> doc.writeTo(out) }
        doc.close()
        return file
    }

    fun exportReceiptPdf(
        mosque: MosqueEntity,
        entry: JournalEntryEntity,
        lang: AppLanguage,
        useBanglaDigits: Boolean
    ): File {
        val doc = PdfDocument()
        val pageWidth = 420
        val pageHeight = 595 // A5 Voucher
        val margin = 32f
        val tf = loadBengaliTypeface()

        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = Typeface.create(tf, Typeface.BOLD)
            textSize = 14f
            color = Color.BLACK
        }
        val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = tf
            textSize = 10.5f
            color = Color.BLACK
        }
        val mutedPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = tf
            textSize = 9f
            color = Color.DKGRAY
        }
        val linePaint = Paint().apply { color = Color.GRAY; strokeWidth = 0.8f }

        val page = doc.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, 1).create())
        val c = page.canvas
        var y = margin + 12f
        c.drawText(mosque.nameBn, margin, y, titlePaint)
        y += 16f
        c.drawText(mosque.address.ifBlank { mosque.district }, margin, y, mutedPaint)
        y += 14f
        c.drawLine(margin, y, pageWidth - margin, y, linePaint)
        y += 22f

        c.drawText("রসিদ / ভাউচার নং: ${entry.receiptNo ?: "অপেক্ষমাণ"}", margin, y, titlePaint)
        y += 20f
        c.drawText("তারিখ: ${clock.formatDateDisplay(entry.localDate, lang, useBanglaDigits)}", margin, y, bodyPaint)
        y += 18f
        c.drawText("ধরন: ${entry.kind}   •   অবস্থা: ${entry.status}", margin, y, bodyPaint)
        y += 18f
        if (entry.personDisplayName.isNotBlank()) {
            c.drawText("ব্যক্তি / দাতা: ${entry.personDisplayName}", margin, y, bodyPaint)
            y += 18f
        }
        c.drawText("বিবরণ: ${entry.memo}", margin, y, bodyPaint)
        y += 18f
        c.drawText("মাধ্যম: ${entry.paymentMethod}", margin, y, bodyPaint)
        y += 24f
        c.drawLine(margin, y, pageWidth - margin, y, linePaint)
        y += 24f
        c.drawText(
            "মোট পরিমাণ: ${MoneyMath.formatMoney(entry.totalAmountMinor, entry.currencyCode, lang, useBanglaDigits)}",
            margin, y, titlePaint
        )
        y += 60f
        c.drawLine(margin, y, margin + 130f, y, linePaint)
        y += 14f
        c.drawText("গ্রহণকারী / অনুমোদনকারী স্বাক্ষর", margin, y, mutedPaint)
        doc.finishPage(page)

        val dir = File(context.cacheDir, "exports").apply { mkdirs() }
        val safeSerial = (entry.receiptNo ?: entry.id.take(8)).replace(Regex("[^A-Za-z0-9_-]"), "_")
        val file = File(dir, "mihrab_receipt_$safeSerial.pdf")
        FileOutputStream(file).use { out -> doc.writeTo(out) }
        doc.close()
        return file
    }

    fun exportLedgerCsv(mosque: MosqueEntity, entries: List<JournalEntryEntity>): File {
        val sb = StringBuilder()
        sb.append('\uFEFF') // UTF-8 BOM so Excel displays Bengali script properly
        sb.appendLine("Date,ReceiptNo,Kind,Status,Person,Method,AmountMinor,AmountFormatted,Memo")
        for (e in entries) {
            val row = listOf(
                e.localDate,
                e.receiptNo.orEmpty(),
                e.kind,
                e.status,
                e.personDisplayName,
                e.paymentMethod,
                e.totalAmountMinor.toString(),
                MoneyMath.formatMoney(e.totalAmountMinor, e.currencyCode, AppLanguage.ENGLISH, false, true),
                e.memo
            ).joinToString(",") { sanitizeCsvCell(it) }
            sb.appendLine(row)
        }
        val dir = File(context.cacheDir, "exports").apply { mkdirs() }
        val file = File(dir, "mihrab_ledger_${clock.todayIso(mosque.zoneId)}.csv")
        file.writeText(sb.toString(), Charsets.UTF_8)
        return file
    }

    companion object {
        /**
         * RFC-4180 escaping + spreadsheet CSV formula injection neutralization.
         * Prefixes cells starting with =, +, -, @, \t, or \r with a single quote.
         */
        fun sanitizeCsvCell(raw: String): String {
            val trimmedStart = raw.trimStart()
            val safe = if (trimmedStart.isNotEmpty() && trimmedStart[0] in charArrayOf('=', '+', '-', '@', '\t', '\r')) {
                "'$raw"
            } else {
                raw
            }
            val escaped = safe.replace("\"", "\"\"")
            return "\"$escaped\""
        }
    }
}
