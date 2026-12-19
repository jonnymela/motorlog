package com.motorlog.app.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.motorlog.app.data.local.entity.VehiculoEntity
import com.motorlog.app.data.local.relation.FacturaConServicios
import java.util.Calendar

import androidx.compose.ui.res.stringResource
import com.motorlog.ai.R

import com.motorlog.app.utils.CategoriaServicio

import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.ui.platform.LocalContext
import com.motorlog.app.utils.CurrencyFormatter
import com.motorlog.app.utils.UserPreferencesManager

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EstadisticasScreen(
    vehiculoActivo: VehiculoEntity?,
    facturas: List<FacturaConServicios>
) {
    val context = LocalContext.current
    val defaultUserCurrency = remember { UserPreferencesManager.getDefaultCurrencyCode(context) }
    var periodoSeleccionado by remember { mutableStateOf("This year") }
    val anioActual = remember { Calendar.getInstance().get(Calendar.YEAR).toString() }

    val facturasFiltradas = remember(facturas, periodoSeleccionado, anioActual) {
        if (periodoSeleccionado == "This year" || periodoSeleccionado == "Este año") {
            facturas.filter { it.factura.fecha?.startsWith(anioActual) == true }
        } else {
            facturas
        }
    }

    val monedasPresentes = remember(facturasFiltradas) {
        facturasFiltradas
            .map { (it.factura.currencyCode.ifBlank { it.factura.moneda }).uppercase() }
            .distinct()
            .filter { it.isNotBlank() }
    }

    var monedaFiltro by remember(monedasPresentes) {
        mutableStateOf(monedasPresentes.firstOrNull() ?: defaultUserCurrency)
    }

    val facturasMoneda = remember(facturasFiltradas, monedaFiltro, monedasPresentes) {
        if (monedasPresentes.size > 1) {
            facturasFiltradas.filter { (it.factura.currencyCode.ifBlank { it.factura.moneda }).equals(monedaFiltro, ignoreCase = true) }
        } else {
            facturasFiltradas
        }
    }

    val monedaActiva = if (monedasPresentes.size > 1) monedaFiltro else (monedasPresentes.firstOrNull() ?: defaultUserCurrency)

    val gastoTotal = remember(facturasMoneda) {
        facturasMoneda.sumOf { it.factura.totalFactura ?: 0.0 }
    }

    val totalVisitas = facturasMoneda.size

    val costePorKm = remember(gastoTotal, vehiculoActivo, facturasMoneda) {
        val kmAct = vehiculoActivo?.kilometrajeActual ?: 0
        if (kmAct > 0 && gastoTotal > 0) {
            gastoTotal / kmAct
        } else 0.0
    }

    // Desglose por categorías mapeadas
    val desgloseCategorias = remember(facturasMoneda, gastoTotal) {
        val mapaCostes = mutableMapOf<CategoriaServicio, Double>()
        facturasMoneda.forEach { f ->
            f.servicios.forEach { s ->
                val catEnum = CategoriaServicio.fromString(s.categoria)
                val actual = mapaCostes.getOrDefault(catEnum, 0.0)
                mapaCostes[catEnum] = actual + s.costo
            }
        }
        mapaCostes.entries
            .filter { it.value > 0 }
            .sortedByDescending { it.value }
            .map { entry ->
                val porcentaje = if (gastoTotal > 0) (entry.value / gastoTotal) else 0.0
                CategoriaEstadistica(
                    categoriaEnum = entry.key,
                    costoTotal = entry.value,
                    porcentaje = porcentaje,
                    monedaCode = monedaActiva
                )
            }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        contentPadding = PaddingValues(bottom = 16.dp)
    ) {
        item {
            // Period Selector
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = periodoSeleccionado == "This year" || periodoSeleccionado == "Este año",
                    onClick = { periodoSeleccionado = "This year" },
                    label = { Text(stringResource(R.string.this_year, anioActual)) },
                    modifier = Modifier.weight(1f)
                )

                FilterChip(
                    selected = periodoSeleccionado == "All time" || periodoSeleccionado == "Histórico Total",
                    onClick = { periodoSeleccionado = "All time" },
                    label = { Text(stringResource(R.string.all_time)) },
                    modifier = Modifier.weight(1f)
                )
            }
        }

        if (monedasPresentes.size > 1) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = stringResource(R.string.filter_by_currency),
                        style = MaterialTheme.typography.labelMedium
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(monedasPresentes) { curr ->
                            FilterChip(
                                selected = monedaFiltro.equals(curr, ignoreCase = true),
                                onClick = { monedaFiltro = curr },
                                label = { Text(curr) }
                            )
                        }
                    }
                }
            }
        }

        item {
            // KPI Cards
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    KpiCard(
                        titulo = stringResource(R.string.total_spend),
                        valor = CurrencyFormatter.format(gastoTotal, monedaActiva),
                        modifier = Modifier.weight(1f)
                    )

                    KpiCard(
                        titulo = stringResource(R.string.workshop_visits),
                        valor = "$totalVisitas",
                        modifier = Modifier.weight(1f)
                    )
                }

                KpiCard(
                    titulo = stringResource(R.string.avg_cost_per_km),
                    valor = "${CurrencyFormatter.format(costePorKm, monedaActiva)} / km",
                    subtitulo = stringResource(R.string.estimated_mileage_sub, vehiculoActivo?.kilometrajeActual ?: 0),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        item {
            Text(
                text = stringResource(R.string.breakdown_by_category),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        }

        if (desgloseCategorias.isEmpty()) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                ) {
                    Text(
                        text = stringResource(R.string.no_expenses_period),
                        modifier = Modifier.padding(16.dp),
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }
        } else {
            items(desgloseCategorias) { item ->
                CategoriaDesgloseCard(item)
            }
        }
    }
}

data class CategoriaEstadistica(
    val categoriaEnum: CategoriaServicio,
    val costoTotal: Double,
    val porcentaje: Double,
    val monedaCode: String
)

@Composable
fun KpiCard(
    titulo: String,
    valor: String,
    subtitulo: String? = null,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = titulo,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onPrimaryContainer
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = valor,
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
            subtitulo?.let {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = it,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
            }
        }
    }
}

@Composable
fun CategoriaDesgloseCard(item: CategoriaEstadistica) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = item.categoriaEnum.nombreLocalizado,
                    fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.bodyLarge
                )
                Text(
                    text = "${CurrencyFormatter.format(item.costoTotal, item.monedaCode)} (${String.format(java.util.Locale.US, "%.1f%%", item.porcentaje * 100)})",
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            LinearProgressIndicator(
                progress = { item.porcentaje.toFloat() },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp),
                color = MaterialTheme.colorScheme.primary,
                trackColor = MaterialTheme.colorScheme.surfaceVariant
            )
        }
    }
}
