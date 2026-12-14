package com.motorlog.app.data.local.relation

import androidx.room.Embedded
import androidx.room.Relation
import com.motorlog.app.data.local.entity.FacturaEntity
import com.motorlog.app.data.local.entity.ServicioEntity

data class FacturaConServicios(
    @Embedded val factura: FacturaEntity,
    @Relation(
        parentColumn = "id",
        entityColumn = "facturaId"
    )
    val servicios: List<ServicioEntity>
)
