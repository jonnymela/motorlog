package com.motorlog.app.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "facturas",
    foreignKeys = [
        ForeignKey(
            entity = VehiculoEntity::class,
            parentColumns = ["id"],
            childColumns = ["vehiculoId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["vehiculoId"])]
)
data class FacturaEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val vehiculoId: Long,
    val fecha: String? = null,
    val taller: String? = null,
    val kilometraje: Int? = null,
    val totalFactura: Double? = null,
    val moneda: String = "EUR",
    val currencyCode: String = "EUR",
    val archivoUri: String? = null,
    val notas: String? = null
)
