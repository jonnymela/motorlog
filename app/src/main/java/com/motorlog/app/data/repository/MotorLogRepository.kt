package com.motorlog.app.data.repository

import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import com.motorlog.app.data.ai.GeminiScannerService
import com.motorlog.app.data.local.dao.FacturaDao
import com.motorlog.app.data.local.dao.ServicioDao
import com.motorlog.app.data.local.dao.VehiculoDao
import com.motorlog.app.data.local.entity.FacturaEntity
import com.motorlog.app.data.local.entity.ServicioEntity
import com.motorlog.app.data.local.entity.VehiculoEntity
import com.motorlog.app.data.local.relation.FacturaConServicios
import com.motorlog.app.data.local.relation.VehiculoConFacturas
import com.motorlog.app.data.model.FacturaEscaneada
import kotlinx.coroutines.flow.Flow

class MotorLogRepository(
    private val vehiculoDao: VehiculoDao,
    private val facturaDao: FacturaDao,
    private val servicioDao: ServicioDao,
    private val geminiScannerService: GeminiScannerService = GeminiScannerService()
) {

    fun getAllVehiculos(): Flow<List<VehiculoEntity>> = vehiculoDao.getAllVehiculos()

    fun getVehiculoById(id: Long): Flow<VehiculoEntity?> = vehiculoDao.getVehiculoById(id)

    suspend fun getVehiculoPorMatricula(matricula: String): VehiculoEntity? {
        if (matricula.isBlank()) return null
        return vehiculoDao.getVehiculoByMatriculaDirect(matricula.trim())
    }

    suspend fun insertVehiculo(vehiculo: VehiculoEntity): Long {
        val matriculaLimpia = if (vehiculo.matricula.isNullOrBlank()) null else vehiculo.matricula.trim().uppercase()
        val vehiculoAjustado = vehiculo.copy(matricula = matriculaLimpia)
        return vehiculoDao.insertVehiculo(vehiculoAjustado)
    }

    suspend fun updateVehiculo(vehiculo: VehiculoEntity) {
        val matriculaLimpia = if (vehiculo.matricula.isNullOrBlank()) null else vehiculo.matricula.trim().uppercase()
        val vehiculoAjustado = vehiculo.copy(matricula = matriculaLimpia)
        vehiculoDao.updateVehiculo(vehiculoAjustado)
    }

    suspend fun deleteVehiculo(vehiculo: VehiculoEntity) {
        vehiculoDao.deleteVehiculo(vehiculo)
    }

    fun getAllFacturasConServicios(): Flow<List<FacturaConServicios>> = facturaDao.getAllFacturasConServicios()

    fun getFacturasPorVehiculo(vehiculoId: Long): Flow<List<FacturaConServicios>> =
        facturaDao.getFacturasConServiciosByVehiculo(vehiculoId)

    fun getVehiculoConFacturas(vehiculoId: Long): Flow<VehiculoConFacturas?> =
        vehiculoDao.getVehiculoConFacturas(vehiculoId)

    suspend fun guardarFacturaConfirmada(
        factura: FacturaEntity,
        servicios: List<ServicioEntity>
    ): Long {
        val facturaId = facturaDao.insertFacturaConServicios(factura, servicios, servicioDao)

        // Si el kilometraje de la factura es mayor que el del vehículo, actualizar automáticamente
        factura.kilometraje?.let { km ->
            if (km > 0) {
                vehiculoDao.updateKilometrajeSiEsMayor(factura.vehiculoId, km)
            }
        }
        return facturaId
    }

    suspend fun actualizarFacturaExistente(
        factura: FacturaEntity,
        servicios: List<ServicioEntity>
    ) {
        facturaDao.updateFacturaConServicios(factura, servicios, servicioDao)
        factura.kilometraje?.let { km ->
            if (km > 0) {
                vehiculoDao.updateKilometrajeSiEsMayor(factura.vehiculoId, km)
            }
        }
    }

    suspend fun updateKilometrajeVehiculo(vehiculoId: Long, nuevoKm: Int) {
        vehiculoDao.updateKilometraje(vehiculoId, nuevoKm)
    }

    suspend fun updateFechaItvVehiculo(vehiculoId: Long, fecha: String?) {
        vehiculoDao.updateFechaItv(vehiculoId, fecha)
    }

    suspend fun deleteFactura(facturaId: Long) {
        facturaDao.deleteFacturaById(facturaId)
    }

    suspend fun analizarFacturaDocumento(context: Context, uri: Uri): Result<FacturaEscaneada> {
        return geminiScannerService.analizarDocumentoFromUri(context, uri)
    }

    suspend fun analizarFacturaBitmap(bitmap: Bitmap): Result<FacturaEscaneada> {
        return geminiScannerService.analizarImagenFactura(bitmap)
    }
}
