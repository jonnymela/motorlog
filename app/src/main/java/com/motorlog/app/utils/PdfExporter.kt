package com.motorlog.app.utils

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import androidx.core.content.FileProvider
import com.motorlog.app.data.local.entity.VehiculoEntity
import com.motorlog.app.data.local.relation.FacturaConServicios
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object PdfExporter {

    fun generarYCompartirDossierPdf(
        context: Context,
        vehiculo: VehiculoEntity,
        facturas: List<FacturaConServicios>
    ) {
        try {
            val pdfDocument = PdfDocument()
            val pageInfo = PdfDocument.PageInfo.Builder(595, 842, 1).create() // Formato A4 (595x842 pt)
            val page = pdfDocument.startPage(pageInfo)
            val canvas = page.canvas

            val paint = Paint()
            val textPaint = Paint()

            // Main Header
            paint.color = Color.parseColor("#1976D2")
            canvas.drawRect(0f, 0f, 595f, 80f, paint)

            // Title
            textPaint.color = Color.WHITE
            textPaint.textSize = 24f
            textPaint.isFakeBoldText = true
            canvas.drawText("MotorLog", 20f, 45f, textPaint)

            textPaint.textSize = 12f
            textPaint.isFakeBoldText = false
            canvas.drawText("Vehicle Maintenance Dossier", 20f, 65f, textPaint)

            // Issue Date
            val fechaHoy = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault()).format(Date())
            textPaint.textAlign = Paint.Align.RIGHT
            canvas.drawText("Date: $fechaHoy", 575f, 45f, textPaint)
            textPaint.textAlign = Paint.Align.LEFT

            // Vehicle Data Section
            var yPos = 110f
            textPaint.color = Color.BLACK
            textPaint.textSize = 16f
            textPaint.isFakeBoldText = true
            canvas.drawText("VEHICLE DETAILS", 20f, yPos, textPaint)

            yPos += 10f
            paint.color = Color.LTGRAY
            paint.strokeWidth = 1f
            canvas.drawLine(20f, yPos, 575f, yPos, paint)

            yPos += 20f
            textPaint.textSize = 12f
            textPaint.isFakeBoldText = false
            canvas.drawText("Vehicle: ${vehiculo.marca} ${vehiculo.modelo} (${vehiculo.tipo.uppercase()})", 20f, yPos, textPaint)
            canvas.drawText("License Plate: ${vehiculo.matricula ?: "No plate"}", 320f, yPos, textPaint)

            yPos += 18f
            canvas.drawText("Current Mileage: ${vehiculo.kilometrajeActual} km", 20f, yPos, textPaint)
            val totalGasto = facturas.sumOf { it.factura.totalFactura ?: 0.0 }
            val defaultCurrency = UserPreferencesManager.getDefaultCurrencyCode(context)
            val totalGastoText = CurrencyFormatter.format(totalGasto, defaultCurrency)
            canvas.drawText("Total Accumulated Spend: $totalGastoText", 320f, yPos, textPaint)

            // Service History Table Section
            yPos += 40f
            textPaint.textSize = 16f
            textPaint.isFakeBoldText = true
            canvas.drawText("SERVICE HISTORY (${facturas.size})", 20f, yPos, textPaint)

            yPos += 10f
            // Table Header Background
            paint.color = Color.parseColor("#E0E0E0")
            canvas.drawRect(20f, yPos, 575f, yPos + 22f, paint)

            yPos += 15f
            textPaint.textSize = 10f
            textPaint.isFakeBoldText = true
            textPaint.color = Color.BLACK
            canvas.drawText("DATE", 25f, yPos, textPaint)
            canvas.drawText("KM", 100f, yPos, textPaint)
            canvas.drawText("WORKSHOP", 160f, yPos, textPaint)
            canvas.drawText("SERVICES / CONCEPT", 290f, yPos, textPaint)
            canvas.drawText("AMOUNT", 510f, yPos, textPaint)

            yPos += 18f
            textPaint.isFakeBoldText = false

            facturas.forEach { item ->
                val f = item.factura
                if (yPos > 800f) {
                    return@forEach
                }

                val serviciosText = if (item.servicios.isNotEmpty()) {
                    item.servicios.joinToString(", ") { "${it.categoria}: ${it.descripcion}" }
                } else "General service"

                val serviciosTrunc = if (serviciosText.length > 38) serviciosText.take(35) + "..." else serviciosText

                canvas.drawText(f.fecha ?: "-", 25f, yPos, textPaint)
                canvas.drawText("${f.kilometraje ?: "-"} km", 100f, yPos, textPaint)
                canvas.drawText((f.taller ?: "Workshop").take(18), 160f, yPos, textPaint)
                canvas.drawText(serviciosTrunc, 290f, yPos, textPaint)
                val lineAmount = CurrencyFormatter.format(f.totalFactura ?: 0.0, f.currencyCode.ifBlank { f.moneda })
                canvas.drawText(lineAmount, 510f, yPos, textPaint)

                yPos += 18f
                paint.color = Color.parseColor("#EEEEEE")
                canvas.drawLine(20f, yPos - 12f, 575f, yPos - 12f, paint)
            }

            // Footer
            textPaint.textSize = 9f
            textPaint.color = Color.GRAY
            canvas.drawText("Maintenance dossier automatically generated by MotorLog - Digital Logbook", 20f, 825f, textPaint)

            pdfDocument.finishPage(page)

            // Save PDF File
            val dossiersDir = File(context.filesDir, "dossiers").apply {
                if (!exists()) mkdirs()
            }
            val matFile = (vehiculo.matricula ?: "vehicle_${vehiculo.id}").lowercase().replace(" ", "_")
            val pdfFile = File(dossiersDir, "maintenance_dossier_$matFile.pdf")

            FileOutputStream(pdfFile).use { out ->
                pdfDocument.writeTo(out)
            }
            pdfDocument.close()

            // Share Intent
            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                pdfFile
            )

            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                type = "application/pdf"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_SUBJECT, "Maintenance Dossier - ${vehiculo.marca} ${vehiculo.modelo}")
                putExtra(Intent.EXTRA_TEXT, "Attached maintenance dossier for vehicle ${vehiculo.marca} ${vehiculo.modelo} (${vehiculo.matricula ?: "No plate"}). Generated with MotorLog.")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }

            val chooser = Intent.createChooser(shareIntent, "Export and share PDF Dossier")
            chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(chooser)

        } catch (e: Exception) {
            e.printStackTrace()
        }
    }
}
