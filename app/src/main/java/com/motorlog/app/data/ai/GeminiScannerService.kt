package com.motorlog.app.data.ai

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ImageDecoder
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import android.util.Base64
import android.util.Log
import com.motorlog.ai.BuildConfig
import com.motorlog.app.data.model.FacturaEscaneada
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.addJsonObject
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray
import kotlinx.serialization.json.putJsonObject
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.ByteArrayOutputStream
import java.io.File
import java.util.concurrent.TimeUnit

class GeminiScannerService {

    companion object {
        // flash-lite is built for document/JSON extraction; 3.8 is heavier and often overloaded.
        private val MODELOS_A_PROBAR = listOf("gemini-3.5-flash-lite", "gemini-3.5-flash")
        private const val MAX_LADO_PX = 800
        private const val CALIDAD_JPEG = 75
        private const val MAX_INTENTOS_POR_MODELO = 1
    }

    private val okHttpClient = OkHttpClient.Builder()
        .protocols(listOf(Protocol.HTTP_1_1))
        .connectTimeout(20, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .readTimeout(45, TimeUnit.SECONDS)
        .callTimeout(60, TimeUnit.SECONDS)
        .build()

    private val jsonParser = Json {
        ignoreUnknownKeys = true
        isLenient = true
    }

    private val systemInstructionObj = buildJsonObject {
        putJsonArray("parts") {
            addJsonObject {
                put(
                    "text",
                    """
                    You are an expert mechanic and administrator specialized in digitizing car and motorcycle workshop invoices.
                    Analyze the attached document or image and return ONLY a valid JSON object with this exact structure (no markdown or extra text):
                    {
                      "es_factura_valida": boolean,
                      "tipo_vehiculo_detectado": "coche" | "moto" | "indeterminado",
                      "fecha": "YYYY-MM-DD" or null,
                      "taller": string or null,
                      "matricula": string without spaces or null,
                      "kilometraje": integer number or null,
                      "moneda": 3-letter ISO 4217 currency code (e.g. "EUR", "USD", "INR", "GBP", "MXN") or null if unreadable,
                      "total_factura": decimal number or null,
                      "servicios": [
                        {
                          "categoria": one of ["Oil & Filters", "Tires & Wheels", "Brakes", "Battery & Electrical", "Transmission & Clutch", "Chain & Drive Kit", "Suspension & Steering", "Engine & Timing", "Exhaust & Emissions", "HVAC / Air Conditioning", "Inspection & Registration", "Bodywork, Paint & Glass", "General Service", "Other"],
                          "descripcion": string,
                          "costo": decimal number including tax
                        }
                      ]
                    }
                    If any data is not legible, return null. Never make up data.
                    """.trimIndent()
                )
            }
        }
    }

    private fun buildGenerationConfig(modelName: String) = buildJsonObject {
        put("responseMimeType", "application/json")
        put("maxOutputTokens", 2048)
        // Keep thinking minimal for invoice OCR — faster and cheaper.
        putJsonObject("thinkingConfig") {
            put(
                "thinkingLevel",
                if (modelName.contains("flash-lite")) "MINIMAL" else "LOW"
            )
        }
    }

    private fun optimizarBitmap(bitmap: Bitmap, maxLadoPx: Int = MAX_LADO_PX): Bitmap {
        val width = bitmap.width
        val height = bitmap.height
        if (width <= maxLadoPx && height <= maxLadoPx) {
            return bitmap
        }
        val ratio = width.toFloat() / height.toFloat()
        val (newWidth, newHeight) = if (width > height) {
            maxLadoPx to (maxLadoPx / ratio).toInt().coerceAtLeast(1)
        } else {
            (maxLadoPx * ratio).toInt().coerceAtLeast(1) to maxLadoPx
        }
        return Bitmap.createScaledBitmap(bitmap, newWidth, newHeight, true)
    }

    private fun bitmapToBase64(bitmap: Bitmap, calidadJpeg: Int = CALIDAD_JPEG): String {
        val outputStream = ByteArrayOutputStream()
        bitmap.compress(Bitmap.CompressFormat.JPEG, calidadJpeg, outputStream)
        val byteArray = outputStream.toByteArray()
        return Base64.encodeToString(byteArray, Base64.NO_WRAP)
    }

    private fun renderizarPdfABitmaps(context: Context, uri: Uri, maxPaginas: Int = 2): List<Bitmap> {
        val bitmaps = mutableListOf<Bitmap>()
        try {
            val pfd = context.contentResolver.openFileDescriptor(uri, "r") ?: return emptyList()
            pfd.use { descriptor ->
                val pdfRenderer = PdfRenderer(descriptor)
                try {
                    val pageCount = minOf(pdfRenderer.pageCount, maxPaginas)
                    for (i in 0 until pageCount) {
                        val page = pdfRenderer.openPage(i)
                        try {
                            val maxDimension = MAX_LADO_PX.toFloat()
                            val scale = maxDimension / maxOf(page.width, page.height).coerceAtLeast(1)
                            val width = (page.width * scale).toInt().coerceAtLeast(1)
                            val height = (page.height * scale).toInt().coerceAtLeast(1)
                            val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
                            val canvas = Canvas(bitmap)
                            canvas.drawColor(Color.WHITE)
                            page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                            bitmaps.add(bitmap)
                        } finally {
                            page.close()
                        }
                    }
                } finally {
                    pdfRenderer.close()
                }
            }
        } catch (e: Exception) {
            Log.e("MotorLogAI", "Error al renderizar páginas del PDF desde Uri", e)
        }
        return bitmaps
    }

    private fun renderizarPdfBytesABitmaps(context: Context, pdfBytes: ByteArray, maxPaginas: Int = 2): List<Bitmap> {
        return try {
            val tempFile = File.createTempFile("pdf_scan_", ".pdf", context.cacheDir)
            try {
                tempFile.writeBytes(pdfBytes)
                renderizarPdfABitmaps(context, Uri.fromFile(tempFile), maxPaginas)
            } finally {
                tempFile.delete()
            }
        } catch (e: Exception) {
            Log.e("MotorLogAI", "Error al escribir o renderizar bytes de PDF", e)
            emptyList()
        }
    }

    private suspend fun ejecutarConsulta(partsArray: JsonArray): Result<FacturaEscaneada> = withContext(Dispatchers.IO) {
        var ultimoError: Exception = Exception("Error desconocido al analizar la factura")

        for (modelName in MODELOS_A_PROBAR) {
            for (intento in 1..MAX_INTENTOS_POR_MODELO) {
                val startTime = System.currentTimeMillis()
                Log.d("MotorLogAI", "Analizando con $modelName (intento $intento)...")

                val requestBodyJson = buildJsonObject {
                    put("systemInstruction", systemInstructionObj)
                    putJsonArray("contents") {
                        addJsonObject {
                            put("parts", partsArray)
                        }
                    }
                    put("generationConfig", buildGenerationConfig(modelName))
                }

                val mediaType = "application/json; charset=utf-8".toMediaType()
                val body = requestBodyJson.toString().toRequestBody(mediaType)
                val url = "https://generativelanguage.googleapis.com/v1beta/models/$modelName:generateContent?key=${BuildConfig.GEMINI_API_KEY}"

                val request = Request.Builder()
                    .url(url)
                    .post(body)
                    .build()

                try {
                    okHttpClient.newCall(request).execute().use { response ->
                        val responseBody = response.body?.string() ?: ""
                        val duration = System.currentTimeMillis() - startTime

                        if (response.code == 503 || response.code == 429) {
                            Log.w("MotorLogAI", "Servidor saturado (${response.code}) en $modelName. Probando siguiente modelo...")
                            ultimoError = Exception("Servidor temporalmente ocupado (${response.code})")
                            delay(500)
                            break
                        }

                        if (!response.isSuccessful) {
                            Log.e("MotorLogAI", "Error HTTP ${response.code} en $modelName: $responseBody")
                            ultimoError = Exception("Error HTTP ${response.code}: $responseBody")
                            break
                        }

                        Log.d("MotorLogAI", "Respuesta HTTP 200 de $modelName en ${duration}ms")

                        val jsonElement = jsonParser.parseToJsonElement(responseBody).jsonObject
                        val candidates = jsonElement["candidates"]?.jsonArray
                        if (candidates.isNullOrEmpty()) {
                            ultimoError = Exception("Respuesta vacía de Gemini")
                            break
                        }

                        val firstCandidate = candidates[0].jsonObject
                        val parts = firstCandidate["content"]?.jsonObject?.get("parts")?.jsonArray
                        // Skip thought-only parts; take the first part that has text.
                        val rawJson = parts
                            ?.firstOrNull { it.jsonObject["text"] != null }
                            ?.jsonObject
                            ?.get("text")
                            ?.jsonPrimitive
                            ?.content

                        if (rawJson.isNullOrBlank()) {
                            ultimoError = Exception("Texto JSON vacío devuelto por Gemini")
                            break
                        }

                        val cleanJson = rawJson
                            .removePrefix("```json")
                            .removePrefix("```")
                            .removeSuffix("```")
                            .trim()

                        val factura = jsonParser.decodeFromString<FacturaEscaneada>(cleanJson)
                        Log.d("MotorLogAI", "¡Éxito con $modelName en ${duration}ms! Servicios: ${factura.servicios.size}")
                        return@withContext Result.success(factura)
                    }
                } catch (e: Exception) {
                    val duration = System.currentTimeMillis() - startTime
                    Log.e("MotorLogAI", "Excepción en $modelName tras ${duration}ms", e)
                    ultimoError = when {
                        e.message?.contains("timeout", ignoreCase = true) == true ||
                            e.cause?.message?.contains("timeout", ignoreCase = true) == true ->
                            Exception("Gemini no respondió a tiempo ($modelName). Inténtalo de nuevo.")
                        else -> e
                    }
                    // Timeout/network: skip retries on the same model and try the next one.
                    break
                }
            }
        }

        Result.failure(ultimoError)
    }

    suspend fun analizarImagenFactura(bitmap: Bitmap): Result<FacturaEscaneada> {
        return try {
            val bitmapOptimizado = optimizarBitmap(bitmap, MAX_LADO_PX)
            val base64 = bitmapToBase64(bitmapOptimizado, CALIDAD_JPEG)

            val partsArray = buildJsonArray {
                addJsonObject {
                    putJsonObject("inlineData") {
                        put("mimeType", "image/jpeg")
                        put("data", base64)
                    }
                }
                addJsonObject {
                    put("text", "Extract data from this maintenance invoice.")
                }
            }

            ejecutarConsulta(partsArray)
        } catch (e: Exception) {
            Log.e("MotorLogAI", "Error Gemini al analizar imagen", e)
            val causa = e.cause?.message
            val mensaje = if (!causa.isNullOrBlank()) {
                "${e.message ?: "Error de análisis"}\nCausa: $causa"
            } else {
                e.message ?: "Error al conectar con Gemini API"
            }
            Result.failure(Exception(mensaje, e))
        }
    }

    private fun partsDesdePdfBytes(pdfBytes: ByteArray): JsonArray {
        val base64Pdf = Base64.encodeToString(pdfBytes, Base64.NO_WRAP)
        return buildJsonArray {
            addJsonObject {
                putJsonObject("inlineData") {
                    put("mimeType", "application/pdf")
                    put("data", base64Pdf)
                }
            }
            addJsonObject {
                put("text", "Extrae los datos de esta factura de mantenimiento.")
            }
        }
    }

    private fun partsDesdeBitmaps(bitmaps: List<Bitmap>): JsonArray {
        return buildJsonArray {
            bitmaps.forEach { bmp ->
                val optimizado = optimizarBitmap(bmp, MAX_LADO_PX)
                val base64 = bitmapToBase64(optimizado, CALIDAD_JPEG)
                addJsonObject {
                    putJsonObject("inlineData") {
                        put("mimeType", "image/jpeg")
                        put("data", base64)
                    }
                }
            }
            addJsonObject {
                put("text", "Extrae los datos de esta factura de mantenimiento.")
            }
        }
    }

    suspend fun analizarPdfFactura(pdfBytes: ByteArray, context: Context? = null): Result<FacturaEscaneada> {
        return try {
            // Prefer native PDF — faster and more accurate for digital invoices.
            val pdfResult = ejecutarConsulta(partsDesdePdfBytes(pdfBytes))
            if (pdfResult.isSuccess) return pdfResult

            // Fallback: render pages to JPEG (helps with some scanned/odd PDFs).
            val pageBitmaps = context?.let { renderizarPdfBytesABitmaps(it, pdfBytes, maxPaginas = 2) }.orEmpty()
            if (pageBitmaps.isEmpty()) return pdfResult

            Log.w("MotorLogAI", "PDF nativo falló (${pdfResult.exceptionOrNull()?.message}); reintentando como imágenes")
            ejecutarConsulta(partsDesdeBitmaps(pageBitmaps))
        } catch (e: Exception) {
            Log.e("MotorLogAI", "Error Gemini al analizar PDF", e)
            val causa = e.cause?.message
            val mensaje = if (!causa.isNullOrBlank()) {
                "${e.message ?: "Error de análisis de PDF"}\nCausa: $causa"
            } else {
                e.message ?: "Error al procesar PDF con Gemini API"
            }
            Result.failure(Exception(mensaje, e))
        }
    }

    suspend fun analizarDocumentoFromUri(context: Context, uri: Uri): Result<FacturaEscaneada> {
        return try {
            val mimeType = context.contentResolver.getType(uri) ?: ""
            val isPdf = mimeType.equals("application/pdf", ignoreCase = true) ||
                uri.toString().lowercase().endsWith(".pdf")

            if (isPdf) {
                val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                    ?: throw Exception("No se pudo leer el archivo PDF")
                analizarPdfFactura(bytes, context)
            } else {
                val bitmap = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    val source = ImageDecoder.createSource(context.contentResolver, uri)
                    ImageDecoder.decodeBitmap(source) { decoder, _, _ ->
                        decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                    }
                } else {
                    @Suppress("DEPRECATION")
                    MediaStore.Images.Media.getBitmap(context.contentResolver, uri)
                }
                analizarImagenFactura(bitmap)
            }
        } catch (e: Exception) {
            Log.e("MotorLogAI", "Error Gemini al abrir/analizar Uri", e)
            val causa = e.cause?.message
            val mensaje = if (!causa.isNullOrBlank()) {
                "${e.message ?: "Error de documento"}\nCausa: $causa"
            } else {
                e.message ?: "Error al abrir o leer el documento"
            }
            Result.failure(Exception(mensaje, e))
        }
    }
}