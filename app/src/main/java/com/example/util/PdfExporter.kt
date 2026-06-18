package com.example.util

import android.content.Context
import android.content.Intent
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.widget.Toast
import androidx.core.content.FileProvider
import com.example.data.FinancialLog
import java.io.File
import java.io.FileOutputStream
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.*

object PdfExporter {

    fun exportFinancialReport(
        context: Context,
        logs: List<FinancialLog>,
        monthYearTitle: String,
        totalIncome: Double,
        totalExpense: Double,
        netProfit: Double
    ) {
        try {
            val pdfDocument = PdfDocument()
            
            // Standard A4 Size: 595 x 842 points (72 points per inch)
            val pageInfo = PdfDocument.PageInfo.Builder(595, 842, 1).create()
            val page = pdfDocument.startPage(pageInfo)
            val canvas: Canvas = page.canvas

            val paint = Paint()
            val textPaint = Paint().apply {
                color = Color.BLACK
                isAntiAlias = true
            }

            // --- HEADER ---
            // Draw a stylish blue top bar
            paint.color = Color.rgb(10, 80, 150)
            canvas.drawRect(0f, 0f, 595f, 90f, paint)

            textPaint.apply {
                color = Color.WHITE
                textSize = 24f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            canvas.drawText("MAULANA TEKNIK", 40f, 40f, textPaint)

            textPaint.apply {
                textSize = 10f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
            }
            canvas.drawText("Jasa Service HP & Elektronik Terpercaya", 40f, 58f, textPaint)
            canvas.drawText("Jl. KH. Ahmad Dahlan, Surabaya - WA: 081234567890", 40f, 74f, textPaint)

            // Right-aligned Date in header
            textPaint.apply {
                textSize = 11f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.ITALIC)
            }
            val dateStr = SimpleDateFormat("dd MMMM yyyy", Locale("id", "ID")).format(Date())
            canvas.drawText("Tanggal Cetak: $dateStr", 420f, 40f, textPaint)

            // --- TITLE ---
            textPaint.apply {
                color = Color.BLACK
                textSize = 18f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            canvas.drawText("LAPORAN KEUANGAN BULANAN", 40f, 130f, textPaint)

            textPaint.apply {
                textSize = 13f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                color = Color.rgb(80, 80, 80)
            }
            canvas.drawText("Periode: $monthYearTitle", 40f, 150f, textPaint)

            // Draw a subtle partition line
            paint.color = Color.LTGRAY
            canvas.drawLine(40f, 165f, 555f, 165f, paint)

            // --- SUMMARY CARDS (KPIs) ---
            val cardY = 180f
            val cardHeight = 70f
            val cardWidth = 150f
            val spacing = 12f

            // Income Card (Pemasukan)
            paint.color = Color.rgb(230, 245, 235) // Light green background
            canvas.drawRoundRect(40f, cardY, 40f + cardWidth, cardY + cardHeight, 8f, 8f, paint)
            textPaint.apply {
                textSize = 9f
                color = Color.rgb(30, 120, 50)
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            canvas.drawText("TOTAL PEMASUKAN", 50f, cardY + 22f, textPaint)
            textPaint.apply {
                textSize = 13f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            canvas.drawText(formatRupiahShort(totalIncome), 50f, cardY + 48f, textPaint)

            // Expense Card (Pengeluaran)
            val expenseX = 40f + cardWidth + spacing
            paint.color = Color.rgb(255, 238, 238) // Light red background
            canvas.drawRoundRect(expenseX, cardY, expenseX + cardWidth, cardY + cardHeight, 8f, 8f, paint)
            textPaint.apply {
                color = Color.rgb(180, 40, 40)
            }
            canvas.drawText("TOTAL PENGELUARAN", expenseX + 10f, cardY + 22f, textPaint)
            textPaint.apply {
                textSize = 13f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            canvas.drawText(formatRupiahShort(totalExpense), expenseX + 10f, cardY + 48f, textPaint)

            // Net Profit Card (Laba Bersih)
            val profitX = expenseX + cardWidth + spacing
            paint.color = if (netProfit >= 0) Color.rgb(224, 242, 241) else Color.rgb(253, 235, 230)
            canvas.drawRoundRect(profitX, cardY, profitX + cardWidth, cardY + cardHeight, 8f, 8f, paint)
            textPaint.apply {
                color = if (netProfit >= 0) Color.rgb(0, 105, 92) else Color.rgb(216, 67, 21)
            }
            canvas.drawText("LABA BERSIH", profitX + 10f, cardY + 22f, textPaint)
            textPaint.apply {
                textSize = 13f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            canvas.drawText(formatRupiahShort(netProfit), profitX + 10f, cardY + 48f, textPaint)

            // --- TABLE OF TRANSACTIONS ---
            var currentY = 280f
            
            // Table Header Background
            paint.color = Color.rgb(230, 235, 245)
            canvas.drawRect(40f, currentY, 555f, currentY + 24f, paint)

            textPaint.apply {
                textSize = 9f
                color = Color.rgb(50, 50, 80)
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            canvas.drawText("TANGGAL", 45f, currentY + 16f, textPaint)
            canvas.drawText("TIPE", 160f, currentY + 16f, textPaint)
            canvas.drawText("DESKRIPSI", 230f, currentY + 16f, textPaint)
            canvas.drawText("JUMLAH (RP)", 470f, currentY + 16f, textPaint)

            currentY += 24f
            
            // Draw table contents
            val dtFormat = SimpleDateFormat("dd/MM HH:mm", Locale("id", "ID"))
            textPaint.apply {
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
                color = Color.BLACK
            }

            paint.color = Color.rgb(245, 245, 245)
            var idx = 0
            
            // Show latest 15 operations to fit perfectly in 1 page (A4)
            val printableLogs = logs.take(15)

            for (log in printableLogs) {
                // Zebra stripes
                if (idx % 2 == 0) {
                    paint.color = Color.rgb(250, 250, 250)
                    canvas.drawRect(40f, currentY, 555f, currentY + 22f, paint)
                } else {
                    paint.color = Color.WHITE
                    canvas.drawRect(40f, currentY, 555f, currentY + 22f, paint)
                }

                // Draw values
                textPaint.color = Color.rgb(100, 100, 100)
                canvas.drawText(dtFormat.format(Date(log.timestamp)), 45f, currentY + 15f, textPaint)

                // Type label with custom colors
                if (log.type == "PEMASUKAN") {
                    textPaint.color = Color.rgb(30, 120, 50)
                    canvas.drawText("PEMASUKAN", 160f, currentY + 15f, textPaint)
                } else {
                    textPaint.color = Color.rgb(180, 40, 40)
                    canvas.drawText("PENGELUARAN", 160f, currentY + 15f, textPaint)
                }

                // Desc (max 40 chars)
                textPaint.color = Color.BLACK
                val shortDesc = if (log.description.length > 38) {
                    log.description.substring(0, 36) + "..."
                } else {
                    log.description
                }
                canvas.drawText(shortDesc, 230f, currentY + 15f, textPaint)

                // Amount
                val amtStr = formatValue(log.amount)
                textPaint.color = if (log.type == "PEMASUKAN") Color.rgb(10, 110, 40) else Color.rgb(160, 20, 20)
                canvas.drawText(amtStr, 470f, currentY + 15f, textPaint)

                // Divider line
                paint.color = Color.rgb(230, 230, 230)
                canvas.drawLine(40f, currentY + 22f, 555f, currentY + 22f, paint)

                currentY += 22f
                idx++
            }

            // Draw a bottom card notice
            val noticeY = 680f
            paint.color = Color.rgb(240, 244, 250)
            canvas.drawRoundRect(40f, noticeY, 555f, noticeY + 60f, 6f, 6f, paint)

            textPaint.apply {
                color = Color.rgb(60, 80, 120)
                textSize = 9f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            canvas.drawText("SISTEM INFORMASI MANAJEMEN MAULANA TEKNIK", 50f, noticeY + 20f, textPaint)
            textPaint.apply {
                color = Color.rgb(100, 110, 130)
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
            }
            canvas.drawText("Laporan keuangan ini dihasilkan secara otomatis dan sah oleh sistem database internal.", 50f, noticeY + 35f, textPaint)
            canvas.drawText("Segala transaksi terafiliasi dengan stok suku cadang dan pelayanan service HP/Elektronik.", 50f, noticeY + 48f, textPaint)

            // Signatures
            val sigY = 760f
            textPaint.apply {
                color = Color.BLACK
                textSize = 10f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.ITALIC)
            }
            canvas.drawText("Dibuat Oleh: Sistem Auto-Laporan", 40f, sigY, textPaint)
            canvas.drawText("Mengetahui: Pemilik Toko (Maulana)", 380f, sigY, textPaint)

            pdfDocument.finishPage(page)

            // Save PDF to app Cache so we can trigger standard Android share intent (ZERO storage permissions needed!)
            val fileName = "Laporan_${monthYearTitle.replace(" ", "_")}.pdf"
            val file = File(context.cacheDir, fileName)
            val fileOutputStream = FileOutputStream(file)
            pdfDocument.writeTo(fileOutputStream)
            pdfDocument.close()
            fileOutputStream.close()

            // Trigger Share Intent
            sharePdfFile(context, file)

        } catch (e: Exception) {
            e.printStackTrace()
            Toast.makeText(context, "Gagal membuat PDF: ${e.localizedMessage}", Toast.LENGTH_LONG).show()
        }
    }

    private fun sharePdfFile(context: Context, file: File) {
        try {
            // Need a Provider to safely share application cache files
            val authority = "${context.packageName}.fileprovider"
            val uri: Uri = FileProvider.getUriForFile(context, authority, file)

            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "application/pdf"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_SUBJECT, "Laporan Keuangan Maulana Teknik")
                putExtra(Intent.EXTRA_TEXT, "Terlampir Laporan Keuangan Maulana Teknik Bulanan.")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }

            val chooser = Intent.createChooser(intent, "Bagikan Laporan Keuangan (PDF)")
            chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(chooser)
            Toast.makeText(context, "Dokumen PDF berhasil diciptakan!", Toast.LENGTH_SHORT).show()
        } catch (e: Exception) {
            e.printStackTrace()
            // Fallback notify
            Toast.makeText(context, "PDF tersimpan di cache. Gagal membagikan: ${e.localizedMessage}", Toast.LENGTH_LONG).show()
        }
    }

    private fun formatRupiahShort(amount: Double): String {
        return "Rp " + String.format(Locale.US, "%,.0f", amount)
    }

    private fun formatValue(amount: Double): String {
        return String.format(Locale.US, "%,.0f", amount)
    }
}
