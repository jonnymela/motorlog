# Contexto del Proyecto: MotorLog (Android)

## 1. Visión General de la App
**MotorLog** es una aplicación Android nativa para gestionar el mantenimiento, revisiones y gastos de vehículos (**coches y motos**).
Su funcionalidad principal es permitir al usuario hacer una foto a una factura de taller o subir un PDF/imagen para que la IA (**Gemini API**) extraiga automáticamente los datos estructurados (taller, fecha, matrícula, kilometraje y desglose de servicios con categorías y precios) y los guarde en el historial del vehículo.

## 2. Stack Tecnológico Actual
* **Lenguaje:** Kotlin 2.0.20
* **UI:** Jetpack Compose + Material 3 + Material Icons Extended
* **SDK IA:** `com.google.ai.client.generativeai:generativeai:0.9.0` (Modelo: `gemini-1.5-flash` con `responseSchema` y salida JSON estricta).
* **Serialización:** `kotlinx-serialization-json:1.7.3`
* **Min SDK:** 26 | **Target SDK:** 35

## 3. Estructura de Archivos Existente
El proyecto ya cuenta con un prototipo funcional de escaneo con esta estructura en `com.motorlog.app`:
* `data/model/FacturaModels.kt`: Contiene las data classes `@Serializable`:
    * `FacturaEscaneada` (`esFacturaValida`, `tipoVehiculoDetectado` ["coche" | "moto" | "indeterminado"], `fecha`, `taller`, `matricula`, `kilometraje`, `moneda`, `totalFactura`, `servicios`).
    * `ServicioDetectado` (`categoria`, `descripcion`, `costo`).
* `data/ai/GeminiScannerService.kt`: Servicio que configura el `GenerativeModel` con el `systemInstruction` de mecánico/administrativo en España y el `Schema` JSON estricto con 14 categorías cerradas (incluyendo específicas de moto como *"Kit de Arrastre / Cadena"* y de coche como *"Climatización"*). Expone `suspend fun analizarImagenFactura(bitmap: Bitmap): Result<FacturaEscaneada>`.
* `MainActivity.kt`: Contiene `MotorLogScreen()`, una UI inicial con botones para lanzar cámara (`TakePicturePreview`) y galería (`GetContent`), llama a `GeminiScannerService` y muestra en pantalla los resultados extraídos.

## 4. Arquitectura de Datos Objetivo (Pendiente de implementar)
La app debe soportar múltiples vehículos por usuario y persistencia de datos (Room para almacenamiento local offline-first, o Supabase):
1. **Vehículos (`vehiculos`):** `id`, `tipo` ("coche" | "moto"), `marca`, `modelo`, `anio`, `matricula` (clave para auto-asignar facturas escaneadas), `kilometrajeActual`, `fotoUri`.
2. **Facturas (`facturas`):** `id`, `vehiculoId` (FK), `fecha`, `taller`, `kilometraje`, `totalFactura`, `moneda`, `archivoUri` (foto/PDF original guardado), `notas`.
3. **Servicios (`servicios`):** `id`, `facturaId` (FK con borrado en cascada), `categoria`, `descripcion`, `costo`.

## 5. Flujo UX y Funcionalidades a Desarrollar (Roadmap)
1. **Soporte de PDFs e Intent de Compartir:** Permitir seleccionar PDFs desde el selector de archivos (`application/pdf`) y recibir archivos compartidos desde otras apps (WhatsApp/Gmail) mediante `ACTION_SEND`, enviándolos a Gemini como `blob("application/pdf", bytes)` o renderizándolos.
2. **Persistencia Local (Room Database):** Implementar entidades, DAOs y ViewModels para guardar los vehículos, las facturas confirmadas y sus servicios. Al guardar una factura con `kilometraje > vehiculo.kilometrajeActual`, actualizar automáticamente los kilómetros del vehículo.
3. **Pantalla de Validación Editable:** Antes de guardar en base de datos, permitir al usuario revisar y editar los campos extraídos por Gemini (cambiar vehículo asignado, corregir precios, añadir/eliminar líneas de servicio).
4. **Navegación Principal (Bottom Navigation Bar + FAB central):**
    * **Garaje (Home):** Selector de vehículo activo (coche/moto), resumen de km y gasto anual, alertas de próximos mantenimientos (ITV, aceite) y últimas 3 facturas.
    * **Botón Central (+):** Acceso rápido a Cámara, Galería/PDF o Registro Manual.
    * **Historial:** Lista cronológica con buscador, filtros por categoría, vista de factura original y botón para exportar un **Dossier PDF de mantenimiento** (para venta de vehículo de segunda mano).
    * **Estadísticas:** Coste total, coste medio por km (€/km) y desglose visual por categorías.

## 6. Instrucciones para ti (Agente)
* Mantén siempre las convenciones de Jetpack Compose moderno (State hoisting, ViewModels, corrutinas/Flow, Material 3).
* Respeta los nombres de campos y el esquema JSON ya definidos en `FacturaModels.kt` y `GeminiScannerService.kt`.
* Código limpio, modularizado por capas (`data`, `domain`/`ui`) y textos de interfaz siempre en español de España.