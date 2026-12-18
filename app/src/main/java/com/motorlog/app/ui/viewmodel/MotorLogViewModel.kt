package com.motorlog.app.ui.viewmodel

import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.motorlog.app.data.local.MotorLogDatabase
import com.motorlog.app.data.local.entity.FacturaEntity
import com.motorlog.app.data.local.entity.ServicioEntity
import com.motorlog.app.data.local.entity.VehiculoEntity
import com.motorlog.app.data.model.FacturaEscaneada
import com.motorlog.app.data.model.ServicioDetectado
import com.motorlog.app.data.repository.MotorLogRepository
import com.motorlog.app.utils.FileStorageHelper
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch

sealed interface ScanUiState {
    data object Idle : ScanUiState
    data object Loading : ScanUiState
    data class Success(
        val factura: FacturaEscaneada,
        val archivoPath: String?,
        val facturaIdExistente: Long? = null
    ) : ScanUiState
    data class Error(val mensaje: String) : ScanUiState
}

class MotorLogViewModel(
    private val repository: MotorLogRepository
) : ViewModel() {

    private val _vehiculos = MutableStateFlow<List<VehiculoEntity>>(emptyList())
    val vehiculos: StateFlow<List<VehiculoEntity>> = _vehiculos.asStateFlow()

    private val _vehiculoActivo = MutableStateFlow<VehiculoEntity?>(null)
    val vehiculoActivo: StateFlow<VehiculoEntity?> = _vehiculoActivo.asStateFlow()

    private val _facturasVehiculoActivo = MutableStateFlow<List<com.motorlog.app.data.local.relation.FacturaConServicios>>(emptyList())
    val facturasVehiculoActivo: StateFlow<List<com.motorlog.app.data.local.relation.FacturaConServicios>> = _facturasVehiculoActivo.asStateFlow()

    private val _scanState = MutableStateFlow<ScanUiState>(ScanUiState.Idle)
    val scanState: StateFlow<ScanUiState> = _scanState.asStateFlow()

    init {
        cargarVehiculos()
        observarFacturasVehiculoActivo()
    }

    private fun cargarVehiculos() {
        viewModelScope.launch {
            repository.getAllVehiculos().collect { lista ->
                _vehiculos.value = lista
                if (_vehiculoActivo.value == null && lista.isNotEmpty()) {
                    _vehiculoActivo.value = lista.first()
                } else if (_vehiculoActivo.value != null) {
                    _vehiculoActivo.value = lista.find { it.id == _vehiculoActivo.value?.id } ?: lista.firstOrNull()
                }
            }
        }
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    private fun observarFacturasVehiculoActivo() {
        viewModelScope.launch {
            _vehiculoActivo
                .flatMapLatest { vehiculo ->
                    if (vehiculo != null) {
                        repository.getFacturasPorVehiculo(vehiculo.id)
                    } else {
                        flowOf(emptyList())
                    }
                }
                .collect { facturas ->
                    _facturasVehiculoActivo.value = facturas
                }
        }
    }

    fun seleccionarVehiculo(vehiculo: VehiculoEntity) {
        _vehiculoActivo.value = vehiculo
    }

    fun escanearDocumento(context: Context, uri: Uri) {
        _scanState.value = ScanUiState.Loading
        viewModelScope.launch {
            val localPath = FileStorageHelper.guardarArchivoEnAlmacenamientoInterno(context, uri)
            val resultado = repository.analizarFacturaDocumento(context, uri)
            resultado.onSuccess { factura ->
                if (factura.esFacturaValida) {
                    _scanState.value = ScanUiState.Success(factura, localPath)
                } else {
                    _scanState.value = ScanUiState.Error("The file does not appear to be a valid workshop invoice.")
                }
            }.onFailure { error ->
                _scanState.value = ScanUiState.Error(error.localizedMessage ?: "Error analyzing invoice")
            }
        }
    }

    fun escanearBitmap(context: Context, bitmap: Bitmap) {
        _scanState.value = ScanUiState.Loading
        viewModelScope.launch {
            val localPath = FileStorageHelper.guardarBitmapEnAlmacenamientoInterno(context, bitmap)
            val resultado = repository.analizarFacturaBitmap(bitmap)
            resultado.onSuccess { factura ->
                if (factura.esFacturaValida) {
                    _scanState.value = ScanUiState.Success(factura, localPath)
                } else {
                    _scanState.value = ScanUiState.Error("The image does not appear to be a valid workshop invoice.")
                }
            }.onFailure { error ->
                _scanState.value = ScanUiState.Error(error.localizedMessage ?: "Error analyzing image")
            }
        }
    }

    fun resetScanState() {
        _scanState.value = ScanUiState.Idle
    }

    fun iniciarRegistroManual() {
        _scanState.value = ScanUiState.Success(
            factura = FacturaEscaneada(
                esFacturaValida = true,
                tipoVehiculoDetectado = _vehiculoActivo.value?.tipo ?: "indeterminado",
                fecha = null,
                taller = null,
                matricula = _vehiculoActivo.value?.matricula,
                kilometraje = _vehiculoActivo.value?.kilometrajeActual,
                moneda = "EUR",
                totalFactura = 0.0,
                servicios = emptyList()
            ),
            archivoPath = null
        )
    }

    fun actualizarKilometrajeVehiculo(vehiculoId: Long, nuevoKm: Int) {
        viewModelScope.launch {
            repository.updateKilometrajeVehiculo(vehiculoId, nuevoKm)
        }
    }

    fun actualizarFechaItvVehiculo(vehiculoId: Long, fecha: String?) {
        viewModelScope.launch {
            repository.updateFechaItvVehiculo(vehiculoId, fecha)
        }
    }

    fun eliminarFactura(facturaId: Long) {
        viewModelScope.launch {
            repository.deleteFactura(facturaId)
        }
    }

    fun eliminarVehiculo(vehiculo: VehiculoEntity) {
        viewModelScope.launch {
            if (_vehiculoActivo.value?.id == vehiculo.id) {
                val restante = _vehiculos.value.filter { it.id != vehiculo.id }
                _vehiculoActivo.value = restante.firstOrNull()
            }
            repository.deleteVehiculo(vehiculo)
        }
    }

    fun agregarVehiculo(
        tipo: String,
        marca: String,
        modelo: String,
        anio: Int?,
        matricula: String?,
        kilometraje: Int,
        fotoUri: String? = null,
        onSuccess: (Long) -> Unit = {}
    ) {
        viewModelScope.launch {
            val nuevoVehiculo = VehiculoEntity(
                tipo = tipo,
                marca = marca,
                modelo = modelo,
                anio = anio,
                matricula = matricula,
                kilometrajeActual = kilometraje,
                fotoUri = fotoUri
            )
            val id = repository.insertVehiculo(nuevoVehiculo)
            val vehiculoCreado = nuevoVehiculo.copy(id = id)
            _vehiculoActivo.value = vehiculoCreado
            onSuccess(id)
        }
    }

    fun iniciarEdicionFactura(facturaConServicios: com.motorlog.app.data.local.relation.FacturaConServicios) {
        val f = facturaConServicios.factura
        val sList = facturaConServicios.servicios.map { s ->
            ServicioDetectado(
                categoria = s.categoria,
                descripcion = s.descripcion,
                costo = s.costo
            )
        }
        _scanState.value = ScanUiState.Success(
            factura = FacturaEscaneada(
                esFacturaValida = true,
                tipoVehiculoDetectado = _vehiculoActivo.value?.tipo ?: "indeterminado",
                fecha = f.fecha,
                taller = f.taller,
                matricula = _vehiculoActivo.value?.matricula,
                kilometraje = f.kilometraje,
                moneda = f.moneda,
                totalFactura = f.totalFactura,
                servicios = sList
            ),
            archivoPath = f.archivoUri,
            facturaIdExistente = f.id
        )
    }

    fun guardarFacturaConfirmada(
        facturaIdExistente: Long? = null,
        vehiculoId: Long,
        fecha: String?,
        taller: String?,
        kilometraje: Int?,
        totalFactura: Double?,
        moneda: String,
        archivoUri: String?,
        notas: String?,
        servicios: List<ServicioDetectado>,
        onSuccess: () -> Unit
    ) {
        viewModelScope.launch {
            if (facturaIdExistente != null && facturaIdExistente > 0) {
                val facturaEntity = FacturaEntity(
                    id = facturaIdExistente,
                    vehiculoId = vehiculoId,
                    fecha = fecha,
                    taller = taller,
                    kilometraje = kilometraje,
                    totalFactura = totalFactura,
                    moneda = moneda,
                    archivoUri = archivoUri,
                    notas = notas
                )
                val serviciosEntities = servicios.map {
                    ServicioEntity(
                        facturaId = facturaIdExistente,
                        categoria = it.categoria,
                        descripcion = it.descripcion,
                        costo = it.costo
                    )
                }
                repository.actualizarFacturaExistente(facturaEntity, serviciosEntities)
            } else {
                val facturaEntity = FacturaEntity(
                    vehiculoId = vehiculoId,
                    fecha = fecha,
                    taller = taller,
                    kilometraje = kilometraje,
                    totalFactura = totalFactura,
                    moneda = moneda,
                    archivoUri = archivoUri,
                    notas = notas
                )
                val serviciosEntities = servicios.map {
                    ServicioEntity(
                        facturaId = 0,
                        categoria = it.categoria,
                        descripcion = it.descripcion,
                        costo = it.costo
                    )
                }
                repository.guardarFacturaConfirmada(facturaEntity, serviciosEntities)
            }
            _scanState.value = ScanUiState.Idle
            onSuccess()
        }
    }
}

class MotorLogViewModelFactory(
    private val context: Context
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(MotorLogViewModel::class.java)) {
            val db = MotorLogDatabase.getDatabase(context)
            val repo = MotorLogRepository(
                vehiculoDao = db.vehiculoDao(),
                facturaDao = db.facturaDao(),
                servicioDao = db.servicioDao()
            )
            return MotorLogViewModel(repo) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}
