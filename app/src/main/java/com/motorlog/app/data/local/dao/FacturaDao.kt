package com.motorlog.app.data.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import com.motorlog.app.data.local.entity.FacturaEntity
import com.motorlog.app.data.local.entity.ServicioEntity
import com.motorlog.app.data.local.relation.FacturaConServicios
import kotlinx.coroutines.flow.Flow

@Dao
interface FacturaDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFactura(factura: FacturaEntity): Long

    @Update
    suspend fun updateFactura(factura: FacturaEntity)

    @Delete
    suspend fun deleteFactura(factura: FacturaEntity)

    @Query("DELETE FROM facturas WHERE id = :id")
    suspend fun deleteFacturaById(id: Long)

    @Query("SELECT * FROM facturas WHERE id = :id")
    fun getFacturaById(id: Long): Flow<FacturaEntity?>

    @Transaction
    @Query("SELECT * FROM facturas WHERE id = :id")
    fun getFacturaConServiciosById(id: Long): Flow<FacturaConServicios?>

    @Transaction
    @Query("SELECT * FROM facturas WHERE vehiculoId = :vehiculoId ORDER BY fecha DESC, id DESC")
    fun getFacturasConServiciosByVehiculo(vehiculoId: Long): Flow<List<FacturaConServicios>>

    @Transaction
    @Query("SELECT * FROM facturas ORDER BY fecha DESC, id DESC")
    fun getAllFacturasConServicios(): Flow<List<FacturaConServicios>>

    @Transaction
    suspend fun insertFacturaConServicios(
        factura: FacturaEntity,
        servicios: List<ServicioEntity>,
        servicioDao: ServicioDao
    ): Long {
        val facturaId = insertFactura(factura)
        val serviciosConFacturaId = servicios.map { it.copy(facturaId = facturaId) }
        servicioDao.insertServicios(serviciosConFacturaId)
        return facturaId
    }

    @Transaction
    suspend fun updateFacturaConServicios(
        factura: FacturaEntity,
        servicios: List<ServicioEntity>,
        servicioDao: ServicioDao
    ) {
        updateFactura(factura)
        servicioDao.deleteServiciosByFacturaId(factura.id)
        val serviciosConFacturaId = servicios.map { it.copy(facturaId = factura.id) }
        servicioDao.insertServicios(serviciosConFacturaId)
    }
}
