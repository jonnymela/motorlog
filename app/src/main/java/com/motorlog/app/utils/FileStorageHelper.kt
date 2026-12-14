package com.motorlog.app.utils

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.webkit.MimeTypeMap
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream

object FileStorageHelper {

    fun redimensionarYComprimirBitmap(
        bitmap: Bitmap,
        maxLadoPx: Int = 1600,
        calidadJpeg: Int = 85
    ): Bitmap {
        val ancho = bitmap.width
        val alto = bitmap.height
        val maxLadoActual = maxOf(ancho, alto)

        val bitmapEscalado = if (maxLadoActual > maxLadoPx) {
            val escala = maxLadoPx.toFloat() / maxLadoActual.toFloat()
            val nuevoAncho = (ancho * escala).toInt()
            val nuevoAlto = (alto * escala).toInt()
            Bitmap.createScaledBitmap(bitmap, nuevoAncho, nuevoAlto, true)
        } else {
            bitmap
        }

        val outputStream = ByteArrayOutputStream()
        bitmapEscalado.compress(Bitmap.CompressFormat.JPEG, calidadJpeg, outputStream)
        val bytesCompresion = outputStream.toByteArray()
        return BitmapFactory.decodeByteArray(bytesCompresion, 0, bytesCompresion.size)
    }

    fun guardarArchivoEnAlmacenamientoInterno(context: Context, uri: Uri): String? {
        return try {
            val facturasDir = File(context.filesDir, "facturas").apply {
                if (!exists()) mkdirs()
            }

            val mimeType = context.contentResolver.getType(uri)
            val extension = if (mimeType != null) {
                MimeTypeMap.getSingleton().getExtensionFromMimeType(mimeType) ?: "bin"
            } else {
                if (uri.toString().endsWith(".pdf", ignoreCase = true)) "pdf" else "jpg"
            }

            val fileName = "factura_${System.currentTimeMillis()}.$extension"
            val destFile = File(facturasDir, fileName)

            context.contentResolver.openInputStream(uri)?.use { inputStream ->
                FileOutputStream(destFile).use { outputStream ->
                    inputStream.copyTo(outputStream)
                }
            } ?: return null

            destFile.absolutePath
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    fun guardarBitmapEnAlmacenamientoInterno(context: Context, bitmap: Bitmap): String? {
        return try {
            val facturasDir = File(context.filesDir, "facturas").apply {
                if (!exists()) mkdirs()
            }

            val fileName = "factura_${System.currentTimeMillis()}.jpg"
            val destFile = File(facturasDir, fileName)

            FileOutputStream(destFile).use { outputStream ->
                bitmap.compress(Bitmap.CompressFormat.JPEG, 90, outputStream)
            }

            destFile.absolutePath
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    fun abrirDocumentoOriginal(context: Context, archivoPath: String): Boolean {
        return try {
            val file = File(archivoPath)
            if (!file.exists()) return false

            val uri = androidx.core.content.FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                file
            )

            val extension = file.extension.lowercase()
            val mimeType = when (extension) {
                "pdf" -> "application/pdf"
                "png" -> "image/png"
                "jpg", "jpeg" -> "image/jpeg"
                else -> "*/*"
            }

            val intent = android.content.Intent(android.content.Intent.ACTION_VIEW).apply {
                setDataAndType(uri, mimeType)
                addFlags(android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION)
                addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
            }

            val chooser = android.content.Intent.createChooser(intent, "Open invoice with...")
            chooser.addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(chooser)
            true
        } catch (e: Exception) {
            e.printStackTrace()
            false
        }
    }
}
