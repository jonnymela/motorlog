package com.motorlog.app.data.local.relation

import androidx.room.Embedded
import androidx.room.Relation
import com.motorlog.app.data.local.entity.FacturaEntity
import com.motorlog.app.data.local.entity.VehiculoEntity

data class VehiculoConFacturas(
    @Embedded val vehiculo: VehiculoEntity,
    @Relation(
        entity = FacturaEntity::class,
        parentColumn = "id",
        entityColumn = "vehiculoId"
    )
    val facturas: List<FacturaConServicios>
)
