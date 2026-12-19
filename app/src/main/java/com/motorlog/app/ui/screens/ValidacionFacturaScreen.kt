package com.motorlog.app.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddCircleOutline
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.TwoWheeler
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.motorlog.ai.R
import com.motorlog.app.data.local.entity.VehiculoEntity
import com.motorlog.app.data.model.FacturaEscaneada
import com.motorlog.app.data.model.ServicioDetectado
import com.motorlog.app.ui.components.AgregarVehiculoDialog
import com.motorlog.app.utils.CategoriaServicio
import com.motorlog.app.utils.CurrencyFormatter
import com.motorlog.app.utils.UserPreferencesManager

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ValidacionFacturaScreen(
    facturaEscaneada: FacturaEscaneada,
    archivoPath: String?,
    vehiculos: List<VehiculoEntity>,
    vehiculoActivoInicial: VehiculoEntity?,
    facturaIdExistente: Long? = null,
    onConfirmar: (
        facturaIdExistente: Long?,
        vehiculoId: Long,
        fecha: String?,
        taller: String?,
        kilometraje: Int?,
        totalFactura: Double?,
        moneda: String,
        archivoUri: String?,
        notas: String?,
        servicios: List<ServicioDetectado>
    ) -> Unit,
    onCancelar: () -> Unit,
    onCrearVehiculoRapido: (tipo: String, marca: String, modelo: String, anio: Int?, matricula: String?, kilometraje: Int) -> Unit
) {
    val vehiculoCoincidente = remember(facturaEscaneada.matricula, vehiculos) {
        val mat = facturaEscaneada.matricula?.trim()?.replace("-", "")?.replace(" ", "")
        if (!mat.isNullOrEmpty()) {
            vehiculos.find { v ->
                v.matricula?.trim()?.replace("-", "")?.replace(" ", "")?.equals(mat, ignoreCase = true) == true
            }
        } else null
    }

    var vehiculoSeleccionado by remember(vehiculoCoincidente, vehiculoActivoInicial, vehiculos) {
        mutableStateOf(vehiculoCoincidente ?: vehiculoActivoInicial ?: vehiculos.firstOrNull())
    }

    val context = LocalContext.current
    val defaultUserCurrency = remember { UserPreferencesManager.getDefaultCurrencyCode(context) }

    var fechaTexto by remember { mutableStateOf(facturaEscaneada.fecha ?: "") }
    var tallerTexto by remember { mutableStateOf(facturaEscaneada.taller ?: "") }
    var kilometrajeTexto by remember { mutableStateOf(facturaEscaneada.kilometraje?.toString() ?: "") }
    var totalTexto by remember { mutableStateOf(facturaEscaneada.totalFactura?.toString() ?: "") }
    var monedaTexto by remember {
        mutableStateOf(
            if (UserPreferencesManager.isValidCurrencyCode(facturaEscaneada.moneda)) {
                facturaEscaneada.moneda!!.uppercase()
            } else {
                defaultUserCurrency
            }
        )
    }
    var expandirSelectorMoneda by remember { mutableStateOf(false) }
    var notasTexto by remember { mutableStateOf("") }

    val servicios = remember {
        mutableStateListOf<ServicioDetectado>().apply {
            addAll(facturaEscaneada.servicios)
        }
    }

    var mostrarDialogoNuevoVehiculo by remember { mutableStateOf(false) }
    var errorMensaje by remember { mutableStateOf<String?>(null) }
    var expandirSelectorVehiculo by remember { mutableStateOf(false) }

    val errSelectVehicleMsg = stringResource(R.string.err_select_vehicle)
    val noPlateText = stringResource(R.string.no_plate)
    val defaultOtherCat = stringResource(R.string.cat_other)

    if (mostrarDialogoNuevoVehiculo) {
        AgregarVehiculoDialog(
            matriculaInicial = facturaEscaneada.matricula,
            tipoInicial = facturaEscaneada.tipoVehiculoDetectado,
            onDismissRequest = { mostrarDialogoNuevoVehiculo = false },
            onVehiculoCreado = { tipo, marca, modelo, anio, mat, km ->
                mostrarDialogoNuevoVehiculo = false
                onCrearVehiculoRapido(tipo, marca, modelo, anio, mat, km)
            }
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(if (facturaIdExistente != null) R.string.edit_invoice_title else R.string.review_confirm_invoice), fontWeight = FontWeight.Bold) },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer
                )
            )
        },
        bottomBar = {
            Surface(
                tonalElevation = 8.dp,
                shadowElevation = 8.dp,
                modifier = Modifier.navigationBarsPadding()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedButton(
                        onClick = onCancelar,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(stringResource(R.string.cancel))
                    }

                    Button(
                        onClick = {
                            val v = vehiculoSeleccionado
                            if (v == null) {
                                errorMensaje = errSelectVehicleMsg
                                return@Button
                            }
                            val km = kilometrajeTexto.toIntOrNull()
                            val total = totalTexto.toDoubleOrNull()
                            onConfirmar(
                                facturaIdExistente,
                                v.id,
                                fechaTexto.ifBlank { null },
                                tallerTexto.ifBlank { null },
                                km,
                                total,
                                monedaTexto.ifBlank { "EUR" },
                                archivoPath,
                                notasTexto.ifBlank { null },
                                servicios.toList()
                            )
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Default.Check, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text(stringResource(R.string.save))
                    }
                }
            }
        }
    ) { paddingValues ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .imePadding()
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            contentPadding = PaddingValues(vertical = 16.dp)
        ) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = stringResource(R.string.assigned_vehicle),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(8.dp))

                        ExposedDropdownMenuBox(
                            expanded = expandirSelectorVehiculo,
                            onExpandedChange = { expandirSelectorVehiculo = !expandirSelectorVehiculo }
                        ) {
                            OutlinedTextField(
                                value = vehiculoSeleccionado?.let { "${it.marca} ${it.modelo} (${it.matricula ?: noPlateText})" } ?: stringResource(R.string.select_vehicle),
                                onValueChange = {},
                                readOnly = true,
                                label = { Text(stringResource(R.string.active_vehicle)) },
                                leadingIcon = {
                                    Icon(
                                        imageVector = if (vehiculoSeleccionado?.tipo == "moto") Icons.Default.TwoWheeler else Icons.Default.DirectionsCar,
                                        contentDescription = null
                                    )
                                },
                                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expandirSelectorVehiculo) },
                                modifier = Modifier
                                    .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                                    .fillMaxWidth()
                            )

                            ExposedDropdownMenu(
                                expanded = expandirSelectorVehiculo,
                                onDismissRequest = { expandirSelectorVehiculo = false }
                            ) {
                                vehiculos.forEach { vehiculo ->
                                    DropdownMenuItem(
                                        text = { Text("${vehiculo.marca} ${vehiculo.modelo} - ${vehiculo.matricula ?: noPlateText}") },
                                        leadingIcon = {
                                            Icon(
                                                imageVector = if (vehiculo.tipo == "moto") Icons.Default.TwoWheeler else Icons.Default.DirectionsCar,
                                                contentDescription = null
                                            )
                                        },
                                        onClick = {
                                            vehiculoSeleccionado = vehiculo
                                            expandirSelectorVehiculo = false
                                        }
                                    )
                                }
                                HorizontalDivider()
                                DropdownMenuItem(
                                    text = { Text(stringResource(R.string.create_new_vehicle_btn), fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary) },
                                    onClick = {
                                        expandirSelectorVehiculo = false
                                        mostrarDialogoNuevoVehiculo = true
                                    }
                                )
                            }
                        }

                        if (vehiculos.isEmpty()) {
                            Spacer(modifier = Modifier.height(8.dp))
                            Button(
                                onClick = { mostrarDialogoNuevoVehiculo = true },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(Icons.Default.Add, contentDescription = null)
                                Spacer(Modifier.width(8.dp))
                                Text(stringResource(R.string.add_first_vehicle_btn))
                            }
                        }
                    }
                }
            }

            errorMensaje?.let { msg ->
                item {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer)
                    ) {
                        Text(
                            text = msg,
                            modifier = Modifier.padding(16.dp),
                            color = MaterialTheme.colorScheme.onErrorContainer
                        )
                    }
                }
            }

            item {
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(stringResource(R.string.invoice_details), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)

                        OutlinedTextField(
                            value = tallerTexto,
                            onValueChange = { tallerTexto = it },
                            label = { Text(stringResource(R.string.workshop_merchant)) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = fechaTexto,
                                onValueChange = { fechaTexto = it },
                                label = { Text(stringResource(R.string.date_label)) },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )

                            OutlinedTextField(
                                value = kilometrajeTexto,
                                onValueChange = { kilometrajeTexto = it },
                                label = { Text(stringResource(R.string.mileage_label)) },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier.weight(1f)
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = totalTexto,
                                onValueChange = { totalTexto = it },
                                label = { Text(stringResource(R.string.total_label)) },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                modifier = Modifier.weight(1f)
                            )

                            ExposedDropdownMenuBox(
                                expanded = expandirSelectorMoneda,
                                onExpandedChange = { expandirSelectorMoneda = !expandirSelectorMoneda },
                                modifier = Modifier.weight(0.6f)
                            ) {
                                OutlinedTextField(
                                    value = monedaTexto,
                                    onValueChange = {},
                                    readOnly = true,
                                    label = { Text(stringResource(R.string.currency_label)) },
                                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expandirSelectorMoneda) },
                                    modifier = Modifier
                                        .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                                        .fillMaxWidth()
                                )

                                ExposedDropdownMenu(
                                    expanded = expandirSelectorMoneda,
                                    onDismissRequest = { expandirSelectorMoneda = false }
                                ) {
                                    UserPreferencesManager.COMMON_CURRENCIES.forEach { curr ->
                                        DropdownMenuItem(
                                            text = { Text(curr) },
                                            onClick = {
                                                monedaTexto = curr
                                                expandirSelectorMoneda = false
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(stringResource(R.string.service_breakdown), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    TextButton(
                        onClick = {
                            servicios.add(
                                ServicioDetectado(
                                    categoria = defaultOtherCat,
                                    descripcion = "",
                                    costo = 0.0
                                )
                            )
                        }
                    ) {
                        Icon(Icons.Default.AddCircleOutline, contentDescription = null)
                        Spacer(Modifier.width(4.dp))
                        Text(stringResource(R.string.add))
                    }
                }
            }

            itemsIndexed(servicios) { index, servicio ->
                ServicioItemEditableCard(
                    servicio = servicio,
                    onServicioChanged = { nuevoServicio ->
                        servicios[index] = nuevoServicio
                        val nuevoTotal = servicios.sumOf { it.costo }
                        if (nuevoTotal > 0) {
                            totalTexto = String.format(java.util.Locale.US, "%.2f", nuevoTotal)
                        }
                    },
                    onEliminar = {
                        servicios.removeAt(index)
                        val nuevoTotal = servicios.sumOf { it.costo }
                        totalTexto = String.format(java.util.Locale.US, "%.2f", nuevoTotal)
                    }
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ServicioItemEditableCard(
    servicio: ServicioDetectado,
    onServicioChanged: (ServicioDetectado) -> Unit,
    onEliminar: () -> Unit
) {
    var expandirCategoria by remember { mutableStateOf(false) }
    var descripcionTexto by remember(servicio.descripcion) { mutableStateOf(servicio.descripcion) }
    var costoTexto by remember(servicio.costo) { mutableStateOf(if (servicio.costo == 0.0) "" else servicio.costo.toString()) }

    val catEnum = remember(servicio.categoria) { CategoriaServicio.fromString(servicio.categoria) }
    val categoriaLocalizada = catEnum.nombreLocalizado

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp)
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                ExposedDropdownMenuBox(
                    expanded = expandirCategoria,
                    onExpandedChange = { expandirCategoria = !expandirCategoria },
                    modifier = Modifier.weight(1f)
                ) {
                    OutlinedTextField(
                        value = categoriaLocalizada,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text(stringResource(R.string.category)) },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expandirCategoria) },
                        modifier = Modifier
                            .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                            .fillMaxWidth()
                    )

                    ExposedDropdownMenu(
                        expanded = expandirCategoria,
                        onDismissRequest = { expandirCategoria = false }
                    ) {
                        CategoriaServicio.entries.forEach { catItem ->
                            val itemNombre = catItem.nombreLocalizado
                            DropdownMenuItem(
                                text = { Text(itemNombre) },
                                onClick = {
                                    onServicioChanged(servicio.copy(categoria = catItem.aliasEspanol))
                                    expandirCategoria = false
                                }
                            )
                        }
                    }
                }

                IconButton(onClick = onEliminar) {
                    Icon(
                        imageVector = Icons.Default.Delete,
                        contentDescription = stringResource(R.string.delete_service),
                        tint = MaterialTheme.colorScheme.error
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = descripcionTexto,
                    onValueChange = {
                        descripcionTexto = it
                        onServicioChanged(servicio.copy(descripcion = it))
                    },
                    label = { Text(stringResource(R.string.description)) },
                    modifier = Modifier.weight(1f)
                )

                OutlinedTextField(
                    value = costoTexto,
                    onValueChange = {
                        costoTexto = it
                        val c = it.toDoubleOrNull() ?: 0.0
                        onServicioChanged(servicio.copy(costo = c))
                    },
                    label = { Text(stringResource(R.string.cost)) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.weight(0.5f)
                )
            }
        }
    }
}