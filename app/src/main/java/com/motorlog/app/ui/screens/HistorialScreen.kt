package com.motorlog.app.ui.screens

import android.widget.Toast
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.motorlog.app.data.local.entity.VehiculoEntity
import com.motorlog.app.data.local.relation.FacturaConServicios
import com.motorlog.app.utils.FileStorageHelper
import com.motorlog.app.utils.PdfExporter

import androidx.compose.ui.res.stringResource
import com.motorlog.ai.R

import com.motorlog.app.utils.CategoriaServicio

import androidx.compose.material.icons.filled.Edit

import com.motorlog.app.utils.CurrencyFormatter

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HistorialScreen(
    vehiculoActivo: VehiculoEntity?,
    facturas: List<FacturaConServicios>,
    onEliminarFactura: (Long) -> Unit,
    onEditarFactura: (FacturaConServicios) -> Unit = {},
    facturaDetalleSeleccionada: FacturaConServicios? = null,
    onDismissDetalle: () -> Unit = {}
) {
    val context = LocalContext.current
    var textoBusqueda by remember { mutableStateOf("") }
    val allCategoriesText = stringResource(R.string.all_categories)
    var categoriaSeleccionada by remember { mutableStateOf(allCategoriesText) }
    var facturaParaDetalle by remember { mutableStateOf<FacturaConServicios?>(facturaDetalleSeleccionada) }

    val enumCategorias = remember { CategoriaServicio.entries }

    LaunchedEffect(facturaDetalleSeleccionada) {
        if (facturaDetalleSeleccionada != null) {
            facturaParaDetalle = facturaDetalleSeleccionada
        }
    }

    val facturasFiltradas = remember(facturas, textoBusqueda, categoriaSeleccionada) {
        facturas.filter { f ->
            val coincideCategoria = if (categoriaSeleccionada == allCategoriesText) {
                true
            } else {
                f.servicios.any { s ->
                    val catEnum = CategoriaServicio.fromString(s.categoria)
                    catEnum.id.equals(categoriaSeleccionada, ignoreCase = true) ||
                    catEnum.aliasEspanol.equals(categoriaSeleccionada, ignoreCase = true) ||
                    catEnum.aliasIngles.equals(categoriaSeleccionada, ignoreCase = true)
                }
            }

            val query = textoBusqueda.trim().lowercase()
            val coincideTexto = if (query.isEmpty()) {
                true
            } else {
                val tallerCoincide = f.factura.taller?.lowercase()?.contains(query) == true
                val servicioCoincide = f.servicios.any { s -> s.descripcion.lowercase().contains(query) }
                tallerCoincide || servicioCoincide
            }

            coincideCategoria && coincideTexto
        }
    }

    val errFileNotFound = stringResource(R.string.err_file_not_found)
    val msgInvoiceDeleted = stringResource(R.string.invoice_deleted)

    facturaParaDetalle?.let { facturaConServicios ->
        FacturaDetalleDialog(
            facturaConServicios = facturaConServicios,
            onDismissRequest = {
                facturaParaDetalle = null
                onDismissDetalle()
            },
            onEditar = {
                val fToEdit = facturaConServicios
                facturaParaDetalle = null
                onDismissDetalle()
                onEditarFactura(fToEdit)
            },
            onVerDocumentoOriginal = { path ->
                val abierto = FileStorageHelper.abrirDocumentoOriginal(context, path)
                if (!abierto) {
                    Toast.makeText(context, errFileNotFound, Toast.LENGTH_SHORT).show()
                }
            },
            onEliminar = { facturaId ->
                onEliminarFactura(facturaId)
                facturaParaDetalle = null
                onDismissDetalle()
                Toast.makeText(context, msgInvoiceDeleted, Toast.LENGTH_SHORT).show()
            }
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Export PDF Dossier Button
        if (vehiculoActivo != null && facturas.isNotEmpty()) {
            OutlinedButton(
                onClick = {
                    PdfExporter.generarYCompartirDossierPdf(context, vehiculoActivo, facturas)
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Default.PictureAsPdf, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.width(8.dp))
                Text(stringResource(R.string.export_pdf_dossier))
            }
        }

        // Search Bar
        OutlinedTextField(
            value = textoBusqueda,
            onValueChange = { textoBusqueda = it },
            label = { Text(stringResource(R.string.search_placeholder)) },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        // Category filter chips
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            item {
                FilterChip(
                    selected = categoriaSeleccionada == allCategoriesText,
                    onClick = { categoriaSeleccionada = allCategoriesText },
                    label = { Text(allCategoriesText) }
                )
            }
            items(enumCategorias) { catEnum ->
                val nombreCat = catEnum.nombreLocalizado
                FilterChip(
                    selected = categoriaSeleccionada == catEnum.aliasEspanol ||
                        categoriaSeleccionada == catEnum.aliasIngles ||
                        categoriaSeleccionada == catEnum.id,
                    onClick = { categoriaSeleccionada = catEnum.aliasEspanol },
                    label = { Text(nombreCat) }
                )
            }
        }

        if (facturasFiltradas.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(bottom = 16.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ReceiptLong,
                        contentDescription = null,
                        modifier = Modifier.size(64.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = stringResource(R.string.no_invoices_found),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(bottom = 16.dp)
            ) {
                items(facturasFiltradas) { facturaConServicios ->
                    FacturaResumenCard(
                        facturaConServicios = facturaConServicios,
                        onClick = { facturaParaDetalle = facturaConServicios }
                    )
                }
            }
        }
    }
}

@Composable
fun FacturaDetalleDialog(
    facturaConServicios: FacturaConServicios,
    onDismissRequest: () -> Unit,
    onEditar: () -> Unit,
    onVerDocumentoOriginal: (String) -> Unit,
    onEliminar: (Long) -> Unit
) {
    val f = facturaConServicios.factura
    var mostrarConfirmacionEliminar by remember { mutableStateOf(false) }

    if (mostrarConfirmacionEliminar) {
        AlertDialog(
            onDismissRequest = { mostrarConfirmacionEliminar = false },
            title = { Text(stringResource(R.string.delete_invoice_title)) },
            text = { Text(stringResource(R.string.delete_invoice_confirm)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        mostrarConfirmacionEliminar = false
                        onEliminar(f.id)
                    }
                ) {
                    Text(stringResource(R.string.delete), color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { mostrarConfirmacionEliminar = false }) {
                    Text(stringResource(R.string.cancel))
                }
            }
        )
    }

    AlertDialog(
        onDismissRequest = onDismissRequest,
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = f.taller ?: stringResource(R.string.unspecified_workshop),
                    fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.weight(1f)
                )
                Row {
                    IconButton(onClick = onEditar) {
                        Icon(
                            imageVector = Icons.Default.Edit,
                            contentDescription = stringResource(R.string.edit),
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                    IconButton(onClick = { mostrarConfirmacionEliminar = true }) {
                        Icon(
                            imageVector = Icons.Default.Delete,
                            contentDescription = stringResource(R.string.delete),
                            tint = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(stringResource(R.string.date_km_format, f.fecha ?: "-", f.kilometraje?.toString() ?: "-"))
                        Text(
                            text = "Total: ${CurrencyFormatter.format(f.totalFactura ?: 0.0, f.currencyCode.ifBlank { f.moneda })}",
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        f.notas?.let {
                            Spacer(modifier = Modifier.height(4.dp))
                            Text("Notes: $it", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }

                Text(stringResource(R.string.included_services), fontWeight = FontWeight.Bold)

                facturaConServicios.servicios.forEach { servicio ->
                    val catEnum = CategoriaServicio.fromString(servicio.categoria)
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .padding(10.dp)
                                .fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = catEnum.nombreLocalizado,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(servicio.descripcion)
                            }
                            Text(
                                text = CurrencyFormatter.format(servicio.costo, f.currencyCode.ifBlank { f.moneda }),
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                if (!f.archivoUri.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Button(
                        onClick = { onVerDocumentoOriginal(f.archivoUri) },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.Description, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text(stringResource(R.string.view_original_doc))
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismissRequest) {
                Text(stringResource(R.string.close))
            }
        }
    )
}
