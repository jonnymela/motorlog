package com.motorlog.app.ui.screens

import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddAPhoto
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.motorlog.ai.R
import com.motorlog.app.data.local.relation.FacturaConServicios
import com.motorlog.app.ui.components.AgregarVehiculoDialog
import com.motorlog.app.ui.viewmodel.MotorLogViewModel
import com.motorlog.app.ui.viewmodel.ScanUiState
import com.motorlog.app.utils.UserPreferencesManager

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainScreen(
    viewModel: MotorLogViewModel
) {
    val context = LocalContext.current
    val vehiculos by viewModel.vehiculos.collectAsState()
    val vehiculoActivo by viewModel.vehiculoActivo.collectAsState()
    val facturas by viewModel.facturasVehiculoActivo.collectAsState()
    val scanState by viewModel.scanState.collectAsState()

    var pestañaSeleccionada by remember { mutableIntStateOf(0) }
    var mostrarBottomSheetEscaneo by remember { mutableStateOf(false) }
    var mostrarDialogoVehiculo by remember { mutableStateOf(false) }
    var mostrarDialogoAjustes by remember { mutableStateOf(false) }
    var facturaDetalleSeleccionada by remember { mutableStateOf<FacturaConServicios?>(null) }

    var fotoCamaraUri by remember { mutableStateOf<Uri?>(null) }

    val msgCameraPermission = stringResource(R.string.camera_permission_required)
    val msgErrorCamera = stringResource(R.string.error_opening_camera)
    val msgInvoiceSaved = stringResource(R.string.invoice_saved)

    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { exito: Boolean ->
        if (exito) {
            fotoCamaraUri?.let { uri ->
                viewModel.escanearDocumento(context, uri)
            }
        }
    }

    val fileLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        uri?.let { viewModel.escanearDocumento(context, it) }
    }

    fun ejecutarLanzarCamara() {
        try {
            val facturasDir = java.io.File(context.cacheDir, "facturas").apply {
                if (!exists()) mkdirs()
            }
            val tempFile = java.io.File(facturasDir, "captura_${System.currentTimeMillis()}.jpg")
            if (!tempFile.exists()) {
                tempFile.createNewFile()
            }
            val uri = androidx.core.content.FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                tempFile
            )
            fotoCamaraUri = uri
            cameraLauncher.launch(uri)
        } catch (e: Exception) {
            e.printStackTrace()
            Toast.makeText(context, String.format(msgErrorCamera, e.localizedMessage ?: ""), Toast.LENGTH_SHORT).show()
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted: Boolean ->
        if (isGranted) {
            ejecutarLanzarCamara()
        } else {
            Toast.makeText(context, msgCameraPermission, Toast.LENGTH_SHORT).show()
        }
    }

    fun lanzarCamaraConPermisos() {
        val tienePermiso = androidx.core.content.ContextCompat.checkSelfPermission(
            context,
            android.Manifest.permission.CAMERA
        ) == android.content.pm.PackageManager.PERMISSION_GRANTED

        if (tienePermiso) {
            ejecutarLanzarCamara()
        } else {
            permissionLauncher.launch(android.Manifest.permission.CAMERA)
        }
    }

    if (mostrarDialogoVehiculo) {
        AgregarVehiculoDialog(
            onDismissRequest = { mostrarDialogoVehiculo = false },
            onVehiculoCreado = { tipo, marca, modelo, anio, mat, km ->
                mostrarDialogoVehiculo = false
                viewModel.agregarVehiculo(tipo, marca, modelo, anio, mat, km)
            }
        )
    }

    if (mostrarDialogoAjustes) {
        val monedaActual = remember { UserPreferencesManager.getDefaultCurrencyCode(context) }
        AjustesMonedaDialog(
            monedaActual = monedaActual,
            onDismissRequest = { mostrarDialogoAjustes = false },
            onMonedaSeleccionada = { nuevaMoneda ->
                mostrarDialogoAjustes = false
                UserPreferencesManager.setDefaultCurrencyCode(context, nuevaMoneda)
            }
        )
    }

    if (mostrarBottomSheetEscaneo) {
        ModalBottomSheet(
            onDismissRequest = { mostrarBottomSheetEscaneo = false }
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Text(
                    text = stringResource(R.string.add_invoice),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )

                ListItem(
                    headlineContent = { Text(stringResource(R.string.take_photo)) },
                    supportingContent = { Text(stringResource(R.string.take_photo_desc)) },
                    leadingContent = { Icon(Icons.Default.AddAPhoto, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
                    modifier = Modifier.clickable {
                        mostrarBottomSheetEscaneo = false
                        lanzarCamaraConPermisos()
                    }
                )

                ListItem(
                    headlineContent = { Text(stringResource(R.string.upload_pdf)) },
                    supportingContent = { Text(stringResource(R.string.upload_pdf_desc)) },
                    leadingContent = { Icon(Icons.Default.UploadFile, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
                    modifier = Modifier.clickable {
                        mostrarBottomSheetEscaneo = false
                        fileLauncher.launch("*/*")
                    }
                )

                ListItem(
                    headlineContent = { Text(stringResource(R.string.manual_entry)) },
                    supportingContent = { Text(stringResource(R.string.manual_entry_desc)) },
                    leadingContent = { Icon(Icons.Default.EditNote, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
                    modifier = Modifier.clickable {
                        mostrarBottomSheetEscaneo = false
                        viewModel.iniciarRegistroManual()
                    }
                )
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }

    val msgVehicleDeleted = stringResource(R.string.vehicle_deleted)
    val msgInvoiceUpdated = stringResource(R.string.invoice_updated)

    when (val state = scanState) {
        is ScanUiState.Success -> {
            ValidacionFacturaScreen(
                facturaEscaneada = state.factura,
                archivoPath = state.archivoPath,
                vehiculos = vehiculos,
                vehiculoActivoInicial = vehiculoActivo,
                facturaIdExistente = state.facturaIdExistente,
                onConfirmar = { idExistente, vehiculoId, fecha, taller, kilometraje, totalFactura, moneda, archivoUri, notas, servicios ->
                    viewModel.guardarFacturaConfirmada(
                        facturaIdExistente = idExistente,
                        vehiculoId = vehiculoId,
                        fecha = fecha,
                        taller = taller,
                        kilometraje = kilometraje,
                        totalFactura = totalFactura,
                        moneda = moneda,
                        archivoUri = archivoUri,
                        notas = notas,
                        servicios = servicios,
                        onSuccess = {
                            val msg = if (idExistente != null) msgInvoiceUpdated else msgInvoiceSaved
                            Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                        }
                    )
                },
                onCancelar = {
                    viewModel.resetScanState()
                },
                onCrearVehiculoRapido = { tipo, marca, modelo, anio, mat, km ->
                    viewModel.agregarVehiculo(tipo, marca, modelo, anio, mat, km)
                }
            )
        }
        else -> {
            Scaffold(
                topBar = {
                    TopAppBar(
                        title = {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    painter = painterResource(id = R.drawable.ic_motorlog_logo),
                                    contentDescription = null,
                                    tint = androidx.compose.ui.graphics.Color.Unspecified,
                                    modifier = Modifier.size(32.dp)
                                )
                                Spacer(Modifier.width(10.dp))
                                Text("MotorLog", fontWeight = FontWeight.Bold)
                            }
                        },
                        actions = {
                            IconButton(onClick = { mostrarDialogoAjustes = true }) {
                                Icon(
                                    imageVector = Icons.Default.Settings,
                                    contentDescription = stringResource(R.string.settings)
                                )
                            }
                        },
                        colors = TopAppBarDefaults.topAppBarColors(
                            containerColor = MaterialTheme.colorScheme.primaryContainer
                        )
                    )
                },
                floatingActionButton = {
                    FloatingActionButton(
                        onClick = { mostrarBottomSheetEscaneo = true },
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    ) {
                        Icon(Icons.Default.Add, contentDescription = stringResource(R.string.add_invoice))
                    }
                },
                bottomBar = {
                    NavigationBar {
                        NavigationBarItem(
                            selected = pestañaSeleccionada == 0,
                            onClick = { pestañaSeleccionada = 0 },
                            icon = { Icon(Icons.Default.DirectionsCar, contentDescription = null) },
                            label = { Text(stringResource(R.string.nav_garage)) }
                        )
                        NavigationBarItem(
                            selected = pestañaSeleccionada == 1,
                            onClick = { pestañaSeleccionada = 1 },
                            icon = { Icon(Icons.AutoMirrored.Filled.ReceiptLong, contentDescription = null) },
                            label = { Text(stringResource(R.string.nav_history)) }
                        )
                        NavigationBarItem(
                            selected = pestañaSeleccionada == 2,
                            onClick = { pestañaSeleccionada = 2 },
                            icon = { Icon(Icons.Default.BarChart, contentDescription = null) },
                            label = { Text(stringResource(R.string.nav_statistics)) }
                        )
                    }
                }
            ) { paddingValues ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(paddingValues)
                ) {
                    if (state is ScanUiState.Loading) {
                        Surface(
                            modifier = Modifier.fillMaxSize(),
                            color = MaterialTheme.colorScheme.background.copy(alpha = 0.8f)
                        ) {
                            Column(
                                modifier = Modifier.fillMaxSize(),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                CircularProgressIndicator()
                                Spacer(modifier = Modifier.height(16.dp))
                                Text(
                                    text = stringResource(R.string.invoice_reading),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    } else {
                        when (pestañaSeleccionada) {
                            0 -> GarajeScreen(
                                vehiculos = vehiculos,
                                vehiculoActivo = vehiculoActivo,
                                facturas = facturas,
                                onSeleccionarVehiculo = { viewModel.seleccionarVehiculo(it) },
                                onAgregarVehiculoClick = { mostrarDialogoVehiculo = true },
                                onEliminarVehiculoClick = { vehiculo ->
                                    viewModel.eliminarVehiculo(vehiculo)
                                    Toast.makeText(context, msgVehicleDeleted, Toast.LENGTH_SHORT).show()
                                },
                                onActualizarKmClick = { nuevoKm ->
                                    vehiculoActivo?.let { v -> viewModel.actualizarKilometrajeVehiculo(v.id, nuevoKm) }
                                },
                                onActualizarItvClick = { nuevaFecha ->
                                    vehiculoActivo?.let { v -> viewModel.actualizarFechaItvVehiculo(v.id, nuevaFecha) }
                                },
                                onVerFacturaDetail = { factura ->
                                    facturaDetalleSeleccionada = factura
                                    pestañaSeleccionada = 1
                                }
                            )
                            1 -> HistorialScreen(
                                vehiculoActivo = vehiculoActivo,
                                facturas = facturas,
                                onEliminarFactura = { facturaId -> viewModel.eliminarFactura(facturaId) },
                                onEditarFactura = { facturaConServicios -> viewModel.iniciarEdicionFactura(facturaConServicios) },
                                facturaDetalleSeleccionada = facturaDetalleSeleccionada,
                                onDismissDetalle = { facturaDetalleSeleccionada = null }
                            )
                            2 -> EstadisticasScreen(
                                vehiculoActivo = vehiculoActivo,
                                facturas = facturas
                            )
                        }

                        if (state is ScanUiState.Error) {
                            Snackbar(
                                modifier = Modifier
                                    .padding(16.dp)
                                    .align(Alignment.BottomCenter),
                                action = {
                                    TextButton(onClick = { viewModel.resetScanState() }) {
                                        Text("OK", color = MaterialTheme.colorScheme.inversePrimary)
                                    }
                                }
                            ) {
                                Text(state.mensaje)
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AjustesMonedaDialog(
    monedaActual: String,
    onDismissRequest: () -> Unit,
    onMonedaSeleccionada: (String) -> Unit
) {
    var expandir by remember { mutableStateOf(false) }
    var seleccion by remember { mutableStateOf(monedaActual) }

    AlertDialog(
        onDismissRequest = onDismissRequest,
        title = { Text(stringResource(R.string.settings_title), fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(stringResource(R.string.default_currency_title), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text(stringResource(R.string.default_currency_desc), style = MaterialTheme.typography.bodySmall)

                ExposedDropdownMenuBox(
                    expanded = expandir,
                    onExpandedChange = { expandir = !expandir }
                ) {
                    OutlinedTextField(
                        value = seleccion,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text(stringResource(R.string.currency_label)) },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expandir) },
                        modifier = Modifier
                            .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                            .fillMaxWidth()
                    )

                    ExposedDropdownMenu(
                        expanded = expandir,
                        onDismissRequest = { expandir = false }
                    ) {
                        UserPreferencesManager.COMMON_CURRENCIES.forEach { curr ->
                            DropdownMenuItem(
                                text = { Text(curr) },
                                onClick = {
                                    seleccion = curr
                                    expandir = false
                                }
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onMonedaSeleccionada(seleccion)
                }
            ) {
                Text(stringResource(R.string.save))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismissRequest) {
                Text(stringResource(R.string.cancel))
            }
        }
    )
}
