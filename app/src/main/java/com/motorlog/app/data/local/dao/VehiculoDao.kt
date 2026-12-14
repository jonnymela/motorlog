package com.motorlog.app.data.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import com.motorlog.app.data.local.entity.VehiculoEntity
import com.motorlog.app.data.local.relation.VehiculoConFacturas
import kotlinx.coroutines.flow.Flow

@Dao
interface VehiculoDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertVehiculo(vehiculo: VehiculoEntity): Long

    @Update
    suspend fun updateVehiculo(vehiculo: VehiculoEntity)

    @Delete
    suspend fun deleteVehiculo(vehiculo: VehiculoEntity)

    @Query("DELETE FROM vehiculos WHERE id = :id")
    suspend fun deleteVehiculoById(id: Long)

    @Query("SELECT * FROM vehiculos WHERE id = :id")
    fun getVehiculoById(id: Long): Flow<VehiculoEntity?>

    @Query("SELECT * FROM vehiculos WHERE matricula = :matricula LIMIT 1")
    fun getVehiculoByMatricula(matricula: String): Flow<VehiculoEntity?>

    @Query("SELECT * FROM vehiculos WHERE matricula IS NOT NULL AND UPPER(matricula) = UPPER(:matricula) LIMIT 1")
    suspend fun getVehiculoByMatriculaDirect(matricula: String): VehiculoEntity?

    @Query("SELECT * FROM vehiculos ORDER BY marca, modelo ASC")
    fun getAllVehiculos(): Flow<List<VehiculoEntity>>

    @Transaction
    @Query("SELECT * FROM vehiculos WHERE id = :vehiculoId")
    fun getVehiculoConFacturas(vehiculoId: Long): Flow<VehiculoConFacturas?>

    @Query("UPDATE vehiculos SET kilometrajeActual = :nuevoKilometraje WHERE id = :vehiculoId AND kilometrajeActual < :nuevoKilometraje")
    suspend fun updateKilometrajeSiEsMayor(vehiculoId: Long, nuevoKilometraje: Int)

    @Query("UPDATE vehiculos SET kilometrajeActual = :nuevoKm WHERE id = :vehiculoId")
    suspend fun updateKilometraje(vehiculoId: Long, nuevoKm: Int)

    @Query("UPDATE vehiculos SET fechaProximaItv = :fecha WHERE id = :vehiculoId")
    suspend fun updateFechaItv(vehiculoId: Long, fecha: String?)
}
