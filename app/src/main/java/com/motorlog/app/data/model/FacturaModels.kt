package com.motorlog.app.data.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class FacturaEscaneada(
    @SerialName("es_factura_valida") val esFacturaValida: Boolean,
    @SerialName("tipo_vehiculo_detectado") val tipoVehiculoDetectado: String,
    val fecha: String? = null,
    val taller: String? = null,
    val matricula: String? = null,
    val kilometraje: Int? = null,
    val moneda: String = "EUR",
    @SerialName("total_factura") val totalFactura: Double? = null,
    val servicios: List<ServicioDetectado> = emptyList()
)

@Serializable
data class ServicioDetectado(
    val categoria: String,
    val descripcion: String,
    val costo: Double
)
