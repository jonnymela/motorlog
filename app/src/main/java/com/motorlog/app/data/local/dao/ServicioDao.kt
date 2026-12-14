package com.motorlog.app.data.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.motorlog.app.data.local.entity.ServicioEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface ServicioDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertServicio(servicio: ServicioEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertServicios(servicios: List<ServicioEntity>)

    @Update
    suspend fun updateServicio(servicio: ServicioEntity)

    @Delete
    suspend fun deleteServicio(servicio: ServicioEntity)

    @Query("DELETE FROM servicios WHERE facturaId = :facturaId")
    suspend fun deleteServiciosByFacturaId(facturaId: Long)

    @Query("SELECT * FROM servicios WHERE facturaId = :facturaId")
    fun getServiciosByFacturaId(facturaId: Long): Flow<List<ServicioEntity>>
}
