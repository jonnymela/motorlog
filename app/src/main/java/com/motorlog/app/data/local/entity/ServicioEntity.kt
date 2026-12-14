package com.motorlog.app.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "servicios",
    foreignKeys = [
        ForeignKey(
            entity = FacturaEntity::class,
            parentColumns = ["id"],
            childColumns = ["facturaId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["facturaId"])]
)
data class ServicioEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val facturaId: Long,
    val categoria: String,
    val descripcion: String,
    val costo: Double
)
