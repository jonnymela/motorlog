package com.motorlog.app.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.TwoWheeler
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.motorlog.app.data.local.entity.VehiculoEntity
import com.motorlog.app.data.local.relation.FacturaConServicios
import java.util.Calendar

import androidx.compose.ui.res.stringResource
import com.motorlog.ai.R
import com.motorlog.app.utils.CategoriaServicio
import com.motorlog.app.utils.CurrencyFormatter
import com.motorlog.app.utils.UserPreferencesManager

import androidx.compose.material.icons.filled.Delete

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GarajeScreen(
    vehiculos: List<VehiculoEntity>,
    vehiculoActivo: VehiculoEntity?,
    facturas: List<FacturaConServicios>,
    onSeleccionarVehiculo: (VehiculoEntity) -> Unit,
    onAgregarVehiculoClick: () -> Unit,
    onEliminarVehiculoClick: (VehiculoEntity) -> Unit,
    onActualizarKmClick: (nuevoKm: Int) -> Unit,
    onActualizarItvClick: (fecha: String?) -> Unit,
    onVerFacturaDetail: (FacturaConServicios) -> Unit
) {
    var expandirMenuVehiculos by remember { mutableStateOf(false) }
    var mostrarDialogoEditarKm by remember { mutableStateOf(false) }
    var mostrarDialogoEditarItv by remember { mutableStateOf(false) }
    var vehiculoParaEliminar by remember { mutableStateOf<VehiculoEntity?>(null) }

    // Gasto año actual
    val anioActual = remember { Calendar.getInstance().get(Calendar.YEAR).toString() }
    val gastoAnioActual = remember(facturas, anioActual) {
        facturas
            .filter { it.factura.fecha?.startsWith(anioActual) == true }
            .sumOf { it.factura.totalFactura ?: 0.0 }
    }

    // Smart maintenance alerts
    val ultimaFacturaAceite = remember(facturas) {
        facturas.find { f -> f.servicios.any { s -> s.categoria == "Oil & Filters" || s.categoria == "Aceite y Filtros" } }
    }
    val ultimaFacturaITV = remember(facturas) {
        facturas.find { f -> f.servicios.any { s -> s.categoria == "Inspection & Registration" || s.categoria == "ITV y Trámites" } }
    }

    if (mostrarDialogoEditarKm && vehiculoActivo != null) {
        EditarKmDialog(
            kmActual = vehiculoActivo.kilometrajeActual,
            onDismissRequest = { mostrarDialogoEditarKm = false },
            onKmGuardado = { nuevoKm ->
                mostrarDialogoEditarKm = false
                onActualizarKmClick(nuevoKm)
            }
        )
    }

    if (mostrarDialogoEditarItv && vehiculoActivo != null) {
        val fechaItvActual = vehiculoActivo.fechaProximaItv ?: ultimaFacturaITV?.factura?.fecha
        EditarItvDialog(
            fechaActual = fechaItvActual,
            onDismissRequest = { mostrarDialogoEditarItv = false },
            onFechaGuardada = { nuevaFecha ->
                mostrarDialogoEditarItv = false
                onActualizarItvClick(nuevaFecha)
            }
        )
    }

    vehiculoParaEliminar?.let { vehiculo ->
        AlertDialog(
            onDismissRequest = { vehiculoParaEliminar = null },
            title = { Text(stringResource(R.string.delete_vehicle)) },
            text = {
                Text(
                    stringResource(
                        R.string.delete_vehicle_confirm,
                        vehiculo.marca,
                        vehiculo.modelo,
                        vehiculo.matricula ?: stringResource(R.string.no_plate)
                    )
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val toDelete = vehiculo
                        vehiculoParaEliminar = null
                        onEliminarVehiculoClick(toDelete)
                    }
                ) {
                    Text(stringResource(R.string.delete), color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { vehiculoParaEliminar = null }) {
                    Text(stringResource(R.string.cancel))
                }
            }
        )
    }

    val noPlateText = stringResource(R.string.no_plate)

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        contentPadding = PaddingValues(bottom = 16.dp)
    ) {
        item {
            // Vehicle Selector Header
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(R.string.garage_title),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            if (vehiculoActivo != null) {
                                IconButton(onClick = { vehiculoParaEliminar = vehiculoActivo }) {
                                    Icon(
                                        imageVector = Icons.Default.Delete,
                                        contentDescription = stringResource(R.string.delete_vehicle),
                                        tint = MaterialTheme.colorScheme.error
                                    )
                                }
                            }
                            TextButton(onClick = onAgregarVehiculoClick) {
                                Icon(Icons.Default.Add, contentDescription = null)
                                Spacer(Modifier.width(4.dp))
                                Text(stringResource(R.string.add_vehicle))
                            }
                        }
                    }

                    if (vehiculos.isEmpty()) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = stringResource(R.string.welcome_message),
                            style = MaterialTheme.typography.bodyMedium
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Button(
                            onClick = onAgregarVehiculoClick,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Default.Add, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text(stringResource(R.string.create_first_vehicle))
                        }
                    } else {
                        ExposedDropdownMenuBox(
                            expanded = expandirMenuVehiculos,
                            onExpandedChange = { expandirMenuVehiculos = !expandirMenuVehiculos }
                        ) {
                            OutlinedTextField(
                                value = vehiculoActivo?.let { "${it.marca} ${it.modelo} (${it.matricula ?: noPlateText})" } ?: stringResource(R.string.select_vehicle),
                                onValueChange = {},
                                readOnly = true,
                                label = { Text(stringResource(R.string.active_vehicle)) },
                                leadingIcon = {
                                    Icon(
                                        imageVector = if (vehiculoActivo?.tipo == "moto") Icons.Default.TwoWheeler else Icons.Default.DirectionsCar,
                                        contentDescription = null
                                    )
                                },
                                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expandirMenuVehiculos) },
                                modifier = Modifier
                                    .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                                    .fillMaxWidth()
                            )

                            ExposedDropdownMenu(
                                expanded = expandirMenuVehiculos,
                                onDismissRequest = { expandirMenuVehiculos = false }
                            ) {
                                vehiculos.forEach { vehiculo ->
                                    DropdownMenuItem(
                                        text = { Text("${vehiculo.marca} ${vehiculo.modelo} (${vehiculo.matricula ?: noPlateText})") },
                                        leadingIcon = {
                                            Icon(
                                                imageVector = if (vehiculo.tipo == "moto") Icons.Default.TwoWheeler else Icons.Default.DirectionsCar,
                                                contentDescription = null
                                            )
                                        },
                                        onClick = {
                                            onSeleccionarVehiculo(vehiculo)
                                            expandirMenuVehiculos = false
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        if (vehiculoActivo != null) {
            item {
                // Summary Card (Km + Annual Spend)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Card(
                        modifier = Modifier
                            .weight(1f)
                            .clickable { mostrarDialogoEditarKm = true },
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(stringResource(R.string.mileage), style = MaterialTheme.typography.labelMedium)
                                Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "${vehiculoActivo.kilometrajeActual} km",
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }

                    Card(
                        modifier = Modifier.weight(1f),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text(stringResource(R.string.spend_in_year, anioActual), style = MaterialTheme.typography.labelMedium)
                            Spacer(modifier = Modifier.height(4.dp))
                            val context = androidx.compose.ui.platform.LocalContext.current
                            val defaultCurrency = remember { UserPreferencesManager.getDefaultCurrencyCode(context) }
                            Text(
                                text = CurrencyFormatter.format(gastoAnioActual, defaultCurrency),
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }

            item {
                // Maintenance Alerts Section
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.NotificationsActive, contentDescription = null, tint = MaterialTheme.colorScheme.onSecondaryContainer)
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = stringResource(R.string.alerts_reminders),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                        }

                        val kmActual = vehiculoActivo.kilometrajeActual
                        val kmUltimoAceite = ultimaFacturaAceite?.factura?.kilometraje ?: 0
                        val diferenciaAceite = if (kmUltimoAceite > 0) kmActual - kmUltimoAceite else kmActual

                        if (ultimaFacturaAceite == null || diferenciaAceite >= 15000) {
                            AlertItemRow(
                                titulo = stringResource(R.string.oil_filter_due),
                                detalle = if (ultimaFacturaAceite == null) stringResource(R.string.oil_no_records) else stringResource(R.string.oil_km_passed, diferenciaAceite)
                            )
                        } else {
                            Text(
                                text = stringResource(R.string.oil_up_to_date, kmUltimoAceite),
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }

                        if (ultimaFacturaITV == null) {
                            AlertItemRow(
                                titulo = stringResource(R.string.inspection_due),
                                detalle = stringResource(R.string.inspection_no_records)
                            )
                        } else {
                            Text(
                                text = stringResource(R.string.inspection_registered, ultimaFacturaITV.factura.fecha ?: "-"),
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                    }
                }
            }

            item {
                Text(
                    text = stringResource(R.string.recent_services),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }

            val ultimas3 = facturas.take(3)
            if (ultimas3.isEmpty()) {
                item {
                    Text(
                        text = stringResource(R.string.no_invoices_yet),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                items(ultimas3) { facturaConServicios ->
                    FacturaResumenCard(
                        facturaConServicios = facturaConServicios,
                        onClick = { onVerFacturaDetail(facturaConServicios) }
                    )
                }
            }
        }
    }
}

@Composable
fun AlertItemRow(titulo: String, detalle: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth()
    ) {
        Icon(Icons.Default.Info, contentDescription = null, tint = MaterialTheme.colorScheme.error)
        Spacer(Modifier.width(8.dp))
        Column {
            Text(titulo, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyMedium)
            Text(detalle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSecondaryContainer)
        }
    }
}

@Composable
fun FacturaResumenCard(
    facturaConServicios: FacturaConServicios,
    onClick: () -> Unit
) {
    val f = facturaConServicios.factura
    val unspecifiedWorkshop = stringResource(R.string.unspecified_workshop)
    val fechaKmText = stringResource(R.string.date_km_format, f.fecha ?: "-", f.kilometraje?.toString() ?: "-")
    val serviciosSummaryText = if (facturaConServicios.servicios.isNotEmpty()) {
        val catEnum = CategoriaServicio.fromString(facturaConServicios.servicios.first().categoria)
        val catNombre = catEnum.nombreLocalizado
        stringResource(R.string.services_summary_format, facturaConServicios.servicios.size, catNombre)
    } else null

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(12.dp)
    ) {
        Row(
            modifier = Modifier
                .padding(16.dp)
                .fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = f.taller ?: unspecifiedWorkshop,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = fechaKmText,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                serviciosSummaryText?.let {
                    Text(
                        text = it,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
            Text(
                text = CurrencyFormatter.format(f.totalFactura ?: 0.0, f.currencyCode.ifBlank { f.moneda }),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
        }
    }
}

@Composable
fun EditarKmDialog(
    kmActual: Int,
    onDismissRequest: () -> Unit,
    onKmGuardado: (Int) -> Unit
) {
    var kmTexto by remember { mutableStateOf(kmActual.toString()) }

    AlertDialog(
        onDismissRequest = onDismissRequest,
        title = { Text(stringResource(R.string.update_mileage)) },
        text = {
            OutlinedTextField(
                value = kmTexto,
                onValueChange = { kmTexto = it },
                label = { Text(stringResource(R.string.new_mileage_label)) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        },
        confirmButton = {
            Button(
                onClick = {
                    val nuevoKm = kmTexto.toIntOrNull() ?: kmActual
                    onKmGuardado(nuevoKm)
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

@Composable
fun EditarItvDialog(
    fechaActual: String?,
    onDismissRequest: () -> Unit,
    onFechaGuardada: (String?) -> Unit
) {
    var fechaTexto by remember { mutableStateOf(fechaActual ?: "") }

    AlertDialog(
        onDismissRequest = onDismissRequest,
        title = { Text(stringResource(R.string.edit_itv_title)) },
        text = {
            OutlinedTextField(
                value = fechaTexto,
                onValueChange = { fechaTexto = it },
                label = { Text(stringResource(R.string.itv_date_label)) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        },
        confirmButton = {
            Button(
                onClick = {
                    val nuevaFecha = fechaTexto.ifBlank { null }
                    onFechaGuardada(nuevaFecha)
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
