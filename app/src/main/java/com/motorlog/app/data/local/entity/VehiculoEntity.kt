package com.motorlog.app.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "vehiculos",
    indices = [Index(value = ["matricula"], unique = true)]
)
data class VehiculoEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val tipo: String, // "coche" | "moto"
    val marca: String,
    val modelo: String,
    val anio: Int? = null,
    val matricula: String? = null,
    val kilometrajeActual: Int = 0,
    val fotoUri: String? = null,
    val fechaProximaItv: String? = null
)
