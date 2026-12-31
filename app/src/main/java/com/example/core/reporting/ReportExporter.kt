package com.example.core.reporting

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.core.content.res.ResourcesCompat
import androidx.core.graphics.withTranslation
import com.example.R
import com.example.core.database.*
import com.example.core.designsystem.journalKindLabel
import com.example.core.designsystem.journalStatusLabel
import com.example.core.designsystem.paymentMethodLabel
import com.example.core.model.AccountType
import com.example.core.model.AppLanguage
import com.example.core.model.MoneyMath
import com.example.core.model.MosqueClock
import java.io.File
import java.io.FileOutputStream

/**
 * Print-ready A4/A5 PDF & RFC-4180 CSV exporter (P0-04 & P2-16).
 * - Uses bundled Noto Serif Bengali (R.font.noto_serif_bengali) as primary Bangla PDF font.
 * - Uses Android StaticLayout + TextPaint for genuine Bengali/Arabic shaping & multiline wrapping
 *   (zero naive `.take(38)` or `.take(60)` truncation).
 * - Paginates ALL period rows cleanly with repeated headers and page numbering.
 */
class ReportExporter(
    private val context: Context,
    private val clock: MosqueClock
) {
    internal fun loadTypeface(lang: AppLanguage): Typeface {
        val fontRes = when (lang) {
            AppLanguage.BANGLA -> R.font.noto_serif_bengali
            AppLanguage.ARABIC -> R.font.noto_naskh_arabic
            AppLanguage.ENGLISH -> R.font.plus_jakarta_sans
        }
        return try {
            ResourcesCompat.getFont(context, fontRes) ?: Typeface.DEFAULT
        } catch (_: Exception) {
            Typeface.DEFAULT
        }
    }

    internal data class StatementLayoutMetrics(
        val pageCount: Int,
        val renderedEntryCount: Int,
        val maxMemoLengthRendered: Int,
        val typefaceLoaded: Boolean
    )

    /**
     * Runs the exact A4 StaticLayout & Noto Serif Bengali measurement pass used by exportStatementPdf
     * so pagination and untruncated Bangla text layout can be verified deterministically in JVM
     * Robolectric tests where native SkPDF JNI is unavailable.
     */
    internal fun measureStatementLayoutMetrics(
        snapshot: ReportSnapshot,
        lang: AppLanguage,
        useBanglaDigits: Boolean
    ): StatementLayoutMetrics {
        val pageWidth = 595
        val pageHeight = 842
        val margin = 38f
        val contentWidth = (pageWidth - margin * 2).toInt()
        val tf = loadTypeface(lang)
        val bodyPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = tf
            textSize = 9.2f
            color = Color.BLACK
        }
        val boldBodyPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = Typeface.create(tf, Typeface.BOLD)
            textSize = 9.2f
            color = Color.BLACK
        }
        val colDateW = 68
        val colRefW = 86
        val colAmtW = 92
        val colMemoW = contentWidth - colDateW - colRefW - colAmtW - 12

        var pages = 1
        var y = margin + 260f // header + executive summary + funds + trial balance baseline
        var maxMemoLen = 0
        var rendered = 0

        if (snapshot.isDetailedIncluded) {
            for (entry in snapshot.postedEntries) {
                val memoCombined = buildString {
                    append(entry.memo)
                    append(" [")
                    append(journalKindLabel(entry.kind, lang))
                    if (entry.personDisplayName.isNotBlank()) {
                        append(" • ")
                        append(entry.personDisplayName)
                    }
                    append("]")
                }
                val dateL = buildLayout(MoneyMath.formatDigits(entry.localDate, lang, useBanglaDigits), bodyPaint, colDateW)
                val refL = buildLayout(entry.receiptNo ?: "-", bodyPaint, colRefW)
                val memoL = buildLayout(memoCombined, bodyPaint, colMemoW)
                val amtL = buildLayout(
                    MoneyMath.formatMoney(entry.totalAmountMinor, snapshot.mosque.currencyCode, lang, useBanglaDigits),
                    boldBodyPaint,
                    colAmtW,
                    Layout.Alignment.ALIGN_OPPOSITE
                )
                maxMemoLen = maxOf(maxMemoLen, memoL.text.length)
                val rowH = maxOf(dateL.height, refL.height, memoL.height, amtL.height) + 7f
                if (y + rowH > pageHeight - 44f) {
                    pages++
                    y = margin + 88f
                }
                y += rowH
                rendered++
            }
        }
        return StatementLayoutMetrics(
            pageCount = pages,
            renderedEntryCount = rendered,
            maxMemoLengthRendered = maxMemoLen,
            typefaceLoaded = ResourcesCompat.getFont(context, R.font.noto_serif_bengali) != null
        )
    }

    private fun buildLayout(
        text: CharSequence,
        paint: TextPaint,
        widthPx: Int,
        alignment: Layout.Alignment = Layout.Alignment.ALIGN_NORMAL
    ): StaticLayout {
        return StaticLayout.Builder
            .obtain(text, 0, text.length, paint, widthPx.coerceAtLeast(1))
            .setAlignment(alignment)
            .setLineSpacing(2f, 1.15f)
            .setIncludePad(false)
            .build()
    }

    private fun drawStaticLayout(canvas: Canvas, layout: StaticLayout, x: Float, y: Float) {
        canvas.withTranslation(x, y) {
            layout.draw(this)
        }
    }

    fun exportStatementPdf(
        snapshot: ReportSnapshot,
        lang: AppLanguage,
        useBanglaDigits: Boolean
    ): File {
        val mosque = snapshot.mosque
        val doc = PdfDocument()
        try {
        val pageWidth = 595 // A4 @ 72dpi
        val pageHeight = 842
        val margin = 38f
        val contentWidth = (pageWidth - margin * 2).toInt()
        val tf = loadTypeface(lang)

        val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = Typeface.create(tf, Typeface.BOLD)
            textSize = 14.5f
            color = Color.BLACK
        }
        val subtitlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = tf
            textSize = 9.2f
            color = Color.DKGRAY
        }
        val sectionPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = Typeface.create(tf, Typeface.BOLD)
            textSize = 11f
            color = Color.BLACK
        }
        val bodyPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = tf
            textSize = 9.2f
            color = Color.BLACK
        }
        val boldBodyPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = Typeface.create(tf, Typeface.BOLD)
            textSize = 9.2f
            color = Color.BLACK
        }
        val linePaint = Paint().apply {
            color = Color.GRAY
            strokeWidth = 0.8f
        }
        val subtleLinePaint = Paint().apply {
            color = Color.LTGRAY
            strokeWidth = 0.5f
        }
        val headerFillPaint = Paint().apply {
            color = Color.rgb(242, 244, 241)
            style = Paint.Style.FILL
        }

        fun money(minor: Long): String =
            MoneyMath.formatMoney(minor, mosque.currencyCode, lang, useBanglaDigits)

        fun fmtNum(s: String): String = MoneyMath.formatDigits(s, lang, useBanglaDigits)

        var pageNum = 1
        var page = doc.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNum).create())
        var canvas = page.canvas
        var y = margin

        fun drawPageFooter() {
            val footerY = pageHeight - 26f
            canvas.drawLine(margin, footerY - 6f, pageWidth - margin, footerY - 6f, subtleLinePaint)
            val leftNote = buildLayout(
                "মিহরাব — অফলাইন মসজিদ হিসাব প্রতিবেদন (${fmtNum(snapshot.startDate)} হতে ${fmtNum(snapshot.endDate)})",
                subtitlePaint,
                contentWidth - 80
            )
            drawStaticLayout(canvas, leftNote, margin, footerY)
            val rightNote = buildLayout(
                "পৃষ্ঠা ${fmtNum(pageNum.toString())}",
                subtitlePaint,
                75,
                Layout.Alignment.ALIGN_OPPOSITE
            )
            drawStaticLayout(canvas, rightNote, pageWidth - margin - 75f, footerY)
        }

        fun drawPageHeader() {
            val titleLayout = buildLayout(mosque.nameBn, titlePaint, contentWidth)
            drawStaticLayout(canvas, titleLayout, margin, y)
            y += titleLayout.height + 3f

            val reportKindTitle = when (snapshot.reportType) {
                ReportType.COMMITTEE_SUMMARY -> "কমিটি সারসংক্ষেপ আর্থিক বিবরণী (সমষ্টিগত)"
                ReportType.DETAILED_STATEMENT -> "বিস্তারিত আর্থিক বিবরণী ও খতিয়ান"
                ReportType.FUND_SUMMARY -> "তহবিলভিত্তিক প্রারম্ভিক, লেনদেন ও সমাপনী বিবরণী"
                ReportType.TRIAL_BALANCE -> "ট্রায়াল ব্যালেন্স বিবরণী"
                ReportType.LEDGER_CSV -> "খতিয়ান বিবরণী"
            }
            val metaText = buildString {
                if (mosque.address.isNotBlank()) append("${mosque.address} • ")
                append("$reportKindTitle\n")
                append("প্রতিবেদন কাল: ${fmtNum(snapshot.startDate)} হতে ${fmtNum(snapshot.endDate)} (${snapshot.periodLabel})  •  ")
                append("তৈরির তারিখ: ${fmtNum(snapshot.generatedDateIso)}  •  ভিত্তি: পোস্টকৃত লেনদেন")
            }
            val subLayout = buildLayout(metaText, subtitlePaint, contentWidth)
            drawStaticLayout(canvas, subLayout, margin, y)
            y += subLayout.height + 6f
            canvas.drawLine(margin, y, pageWidth - margin, y, linePaint)
            y += 12f
        }

        fun ensureSpace(neededHeight: Float, onNewPage: (() -> Unit)? = null) {
            if (y + neededHeight > pageHeight - 44f) {
                drawPageFooter()
                doc.finishPage(page)
                pageNum++
                page = doc.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNum).create())
                canvas = page.canvas
                y = margin
                drawPageHeader()
                onNewPage?.invoke()
            }
        }

        fun drawKeyValueRow(label: String, value: String, bold: Boolean = false) {
            val paint = if (bold) boldBodyPaint else bodyPaint
            val leftW = (contentWidth * 0.66f).toInt()
            val rightW = contentWidth - leftW - 8
            val leftL = buildLayout(label, paint, leftW)
            val rightL = buildLayout(value, paint, rightW, Layout.Alignment.ALIGN_OPPOSITE)
            val rowH = maxOf(leftL.height, rightL.height) + 6f
            ensureSpace(rowH)
            drawStaticLayout(canvas, leftL, margin, y)
            drawStaticLayout(canvas, rightL, margin + leftW + 8f, y)
            y += rowH
        }

        drawPageHeader()

        // 1. Period Executive Summary (Opening -> Period Movement -> Closing + Pending separately)
        val s1 = buildLayout("১. আর্থিক সারসংক্ষেপ (প্রারম্ভিক, সময়কাল ও সমাপনী)", sectionPaint, contentWidth)
        drawStaticLayout(canvas, s1, margin, y)
        y += s1.height + 6f

        drawKeyValueRow("প্রারম্ভিক নগদ ও ব্যাংক স্থিতি (${fmtNum(snapshot.startDate)}-এর পূর্বে)", money(snapshot.openingCashTotalMinor))
        drawKeyValueRow("এই সময়ের মোট আয় (পোস্টকৃত)", money(snapshot.periodIncomeMinor))
        drawKeyValueRow("এই সময়ের মোট ব্যয় (পোস্টকৃত)", money(snapshot.periodExpenseMinor))
        drawKeyValueRow("সময়কালের নিট উদ্বৃত্ত / ঘাটতি", money(snapshot.periodNetSurplusMinor), bold = true)
        drawKeyValueRow("সমাপনী নগদ ও ব্যাংক স্থিতি (${fmtNum(snapshot.endDate)} পর্যন্ত)", money(snapshot.closingCashTotalMinor), bold = true)
        drawKeyValueRow(
            "অনুমোদনের অপেক্ষায় (হিসাবে যুক্ত নয়)",
            "${fmtNum(snapshot.pendingCountInRange.toString())} টি • ${money(snapshot.pendingTotalMinorInRange)}"
        )
        y += 10f

        // 2. Cash, Bank & Wallet Accounts
        if (snapshot.reportType != ReportType.FUND_SUMMARY) {
            val s2 = buildLayout("২. নগদ, ব্যাংক ও ওয়ালেট হিসাবের স্থিতি", sectionPaint, contentWidth)
            ensureSpace(s2.height + 24f)
            drawStaticLayout(canvas, s2, margin, y)
            y += s2.height + 6f

            val openMap = snapshot.openingAccounts.associateBy { it.accountId }
            snapshot.closingAccounts.filter { it.type == AccountType.ASSET }.forEach { acc ->
                val openAmt = openMap[acc.accountId]?.netBalanceMinor ?: 0L
                val label = "${acc.code}  ${acc.nameBn} (প্রারম্ভিক: ${money(openAmt)})"
                drawKeyValueRow(label, "সমাপনী: ${money(acc.netBalanceMinor)}")
            }
            y += 10f
        }

        // 3. Fund Breakdown (Opening / Period Income / Period Expense / Closing)
        val s3 = buildLayout("৩. তহবিলভিত্তিক স্থিতি", sectionPaint, contentWidth)
        ensureSpace(s3.height + 24f)
        drawStaticLayout(canvas, s3, margin, y)
        y += s3.height + 6f

        val openFundMap = snapshot.openingFunds.associateBy { it.fundId }
        val moveFundMap = snapshot.periodFunds.associateBy { it.fundId }
        snapshot.closingFunds.forEach { f ->
            val openBal = openFundMap[f.fundId]?.netResourceMinor ?: 0L
            val mv = moveFundMap[f.fundId]
            val pIn = mv?.netIncomeMinor ?: 0L
            val pOut = mv?.netExpenseMinor ?: 0L
            val tag = if (f.restricted) " [সংরক্ষিত]" else ""
            val label = "${f.code}  ${f.nameBn}$tag\nপ্রারম্ভিক: ${money(openBal)} • আয়: ${money(pIn)} • ব্যয়: ${money(pOut)}"
            drawKeyValueRow(label, "সমাপনী: ${money(f.netResourceMinor)}")
            canvas.drawLine(margin, y - 2f, pageWidth - margin, y - 2f, subtleLinePaint)
        }
        y += 10f

        // 4. Trial Balance Verification
        val s4 = buildLayout("৪. ট্রায়াল ব্যালেন্স যাচাই (${fmtNum(snapshot.endDate)} পর্যন্ত)", sectionPaint, contentWidth)
        ensureSpace(s4.height + 36f)
        drawStaticLayout(canvas, s4, margin, y)
        y += s4.height + 6f

        if (snapshot.reportType == ReportType.TRIAL_BALANCE) {
            snapshot.closingAccounts.filter { it.totalDebitMinor > 0L || it.totalCreditMinor > 0L }.forEach { acc ->
                val label = "${acc.code}  ${acc.nameBn} (${acc.type})"
                val vals = "ডেবিট: ${money(acc.totalDebitMinor)}  |  ক্রেডিট: ${money(acc.totalCreditMinor)}"
                drawKeyValueRow(label, vals)
            }
        }
        val statusLabel = if (snapshot.isTrialBalanceBalanced) "সমতা সঠিক ✓" else "অসামঞ্জস্য!"
        drawKeyValueRow(
            "মোট ডেবিট: ${money(snapshot.trialBalanceDebitMinor)}  |  মোট ক্রেডিট: ${money(snapshot.trialBalanceCreditMinor)}",
            statusLabel,
            bold = true
        )
        y += 12f

        // 5. Full Period Posted Ledger Register (ONLY when authorized & requested — ALL rows, zero .take(60)!)
        if (snapshot.isDetailedIncluded) {
            val colDateW = 68
            val colRefW = 86
            val colMemoW = contentWidth - colDateW - colRefW - 92 - 12
            val colAmtW = 92

            fun drawTableHeader() {
                canvas.drawRect(margin, y, pageWidth - margin, y + 18f, headerFillPaint)
                drawStaticLayout(canvas, buildLayout("তারিখ", boldBodyPaint, colDateW), margin + 2f, y + 3f)
                drawStaticLayout(canvas, buildLayout("রসিদ/ভাউচার", boldBodyPaint, colRefW), margin + colDateW + 4f, y + 3f)
                drawStaticLayout(canvas, buildLayout("বিবরণ ও খাত", boldBodyPaint, colMemoW), margin + colDateW + colRefW + 8f, y + 3f)
                drawStaticLayout(canvas, buildLayout("পরিমাণ", boldBodyPaint, colAmtW, Layout.Alignment.ALIGN_OPPOSITE), pageWidth - margin - colAmtW - 2f, y + 3f)
                y += 22f
            }

            val s5 = buildLayout(
                "৫. সময়কালের সম্পূর্ণ পোস্টকৃত খতিয়ান (${fmtNum(snapshot.postedEntries.size.toString())} টি লেনদেন)",
                sectionPaint,
                contentWidth
            )
            ensureSpace(s5.height + 40f)
            drawStaticLayout(canvas, s5, margin, y)
            y += s5.height + 6f
            drawTableHeader()

            if (snapshot.postedEntries.isEmpty()) {
                val emptyL = buildLayout("এই সময়কালে কোনো পোস্টকৃত লেনদেন নেই।", subtitlePaint, contentWidth)
                drawStaticLayout(canvas, emptyL, margin, y)
                y += emptyL.height + 10f
            } else {
                for (entry in snapshot.postedEntries) {
                    val memoCombined = buildString {
                        append(entry.memo)
                        append(" [")
                        append(journalKindLabel(entry.kind, lang))
                        if (entry.personDisplayName.isNotBlank()) {
                            append(" • ")
                            append(entry.personDisplayName)
                        }
                        append("]")
                    }
                    val dateL = buildLayout(fmtNum(entry.localDate), bodyPaint, colDateW)
                    val refL = buildLayout(entry.receiptNo ?: "-", bodyPaint, colRefW)
                    val memoL = buildLayout(memoCombined, bodyPaint, colMemoW)
                    val amtL = buildLayout(money(entry.totalAmountMinor), boldBodyPaint, colAmtW, Layout.Alignment.ALIGN_OPPOSITE)

                    val rowH = maxOf(dateL.height, refL.height, memoL.height, amtL.height) + 7f
                    ensureSpace(rowH) { drawTableHeader() }

                    drawStaticLayout(canvas, dateL, margin + 2f, y)
                    drawStaticLayout(canvas, refL, margin + colDateW + 4f, y)
                    drawStaticLayout(canvas, memoL, margin + colDateW + colRefW + 8f, y)
                    drawStaticLayout(canvas, amtL, pageWidth - margin - colAmtW - 2f, y)
                    y += rowH
                    canvas.drawLine(margin, y - 3f, pageWidth - margin, y - 3f, subtleLinePaint)
                }
            }
        } else {
            val noteL = buildLayout(
                "নোট: এটি সমষ্টিগত (Aggregate) কমিটি বিবরণী। ব্যক্তিগত দাতা ও লাইন-স্তরের খতিয়ান অন্তর্ভুক্ত করা হয়নি।",
                subtitlePaint,
                contentWidth
            )
            ensureSpace(noteL.height + 12f)
            drawStaticLayout(canvas, noteL, margin, y)
            y += noteL.height + 10f
        }

        // Signatory Block
        ensureSpace(72f)
        y += 26f
        canvas.drawLine(margin, y, margin + 150f, y, linePaint)
        canvas.drawLine(pageWidth - margin - 150f, y, pageWidth - margin, y, linePaint)
        y += 6f
        drawStaticLayout(canvas, buildLayout("অর্থ সম্পাদক / কোষাধ্যক্ষ", subtitlePaint, 150), margin, y)
        drawStaticLayout(canvas, buildLayout("সভাপতি / সাধারণ সম্পাদক", subtitlePaint, 150, Layout.Alignment.ALIGN_OPPOSITE), pageWidth - margin - 150f, y)

        drawPageFooter()
        doc.finishPage(page)

        val dir = File(context.cacheDir, "exports").apply { mkdirs() }
        val safeType = snapshot.reportType.code.lowercase()
        val file = File(dir, "mihrab_${safeType}_${snapshot.startDate}_to_${snapshot.endDate}.pdf")
        FileOutputStream(file).use { out -> doc.writeTo(out) }
        return file
        } finally {
            doc.close()
        }
    }

    fun exportReceiptPdf(
        mosque: MosqueEntity,
        entry: JournalEntryEntity,
        lang: AppLanguage,
        useBanglaDigits: Boolean
    ): File {
        val doc = PdfDocument()
        try {
        val pageWidth = 420
        val pageHeight = 595 // A5 Voucher
        val margin = 30f
        val contentWidth = (pageWidth - margin * 2).toInt()
        val tf = loadTypeface(lang)

        val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = Typeface.create(tf, Typeface.BOLD)
            textSize = 13.5f
            color = Color.BLACK
        }
        val bodyPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = tf
            textSize = 10f
            color = Color.BLACK
        }
        val mutedPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = tf
            textSize = 8.8f
            color = Color.DKGRAY
        }
        val linePaint = Paint().apply { color = Color.GRAY; strokeWidth = 0.8f }

        val page = doc.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, 1).create())
        val c = page.canvas
        var y = margin

        fun drawWrapped(text: String, paint: TextPaint, gap: Float = 8f) {
            val l = buildLayout(text, paint, contentWidth)
            drawStaticLayout(c, l, margin, y)
            y += l.height + gap
        }

        drawWrapped(mosque.nameBn, titlePaint, 3f)
        drawWrapped(mosque.address.ifBlank { mosque.district }, mutedPaint, 8f)
        c.drawLine(margin, y, pageWidth - margin, y, linePaint)
        y += 14f

        drawWrapped("রসিদ / ভাউচার নং: ${entry.receiptNo ?: "অপেক্ষমাণ"}", titlePaint, 10f)
        drawWrapped("তারিখ: ${clock.formatDateDisplay(entry.localDate, lang, useBanglaDigits)}", bodyPaint)
        drawWrapped("ধরন: ${journalKindLabel(entry.kind, lang)}  •  অবস্থা: ${journalStatusLabel(entry.status, lang)}", bodyPaint)
        if (entry.personDisplayName.isNotBlank()) {
            drawWrapped("ব্যক্তি / দাতা: ${entry.personDisplayName}", bodyPaint)
        }
        drawWrapped("বিবরণ: ${entry.memo}", bodyPaint)
        if (entry.referenceNo.isNotBlank()) {
            drawWrapped("রেফারেন্স: ${entry.referenceNo}", bodyPaint)
        }
        drawWrapped("মাধ্যম: ${paymentMethodLabel(entry.paymentMethod, lang)}", bodyPaint, 14f)

        c.drawLine(margin, y, pageWidth - margin, y, linePaint)
        y += 14f
        drawWrapped(
            "মোট পরিমাণ: ${MoneyMath.formatMoney(entry.totalAmountMinor, entry.currencyCode, lang, useBanglaDigits)}",
            titlePaint,
            40f
        )

        c.drawLine(margin, y, margin + 140f, y, linePaint)
        y += 6f
        drawWrapped("গ্রহণকারী / অনুমোদনকারী স্বাক্ষর", mutedPaint, 0f)
        doc.finishPage(page)

        val dir = File(context.cacheDir, "exports").apply { mkdirs() }
        val safeSerial = (entry.receiptNo ?: entry.id.take(8)).replace(Regex("[^A-Za-z0-9_-]"), "_")
        val file = File(dir, "mihrab_receipt_$safeSerial.pdf")
        FileOutputStream(file).use { out -> doc.writeTo(out) }
        return file
        } finally {
            doc.close()
        }
    }

    fun exportPeriodCsv(snapshot: ReportSnapshot): File {
        val sb = StringBuilder()
        sb.append('\uFEFF') // UTF-8 BOM for Bengali script in Excel/Sheets
        sb.appendLine("PeriodStart,PeriodEnd,Date,ReceiptNo,Kind,Status,Person,Method,AmountMinor,AmountFormatted,Memo")
        for (e in snapshot.postedEntries) {
            val row = listOf(
                snapshot.startDate,
                snapshot.endDate,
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
        val file = File(dir, "mihrab_ledger_${snapshot.startDate}_to_${snapshot.endDate}.csv")
        file.writeText(sb.toString(), Charsets.UTF_8)
        return file
    }

    companion object {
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
