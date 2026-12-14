package com.motorlog.app.ui.components

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.TwoWheeler
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp

import androidx.compose.ui.res.stringResource
import com.motorlog.ai.R

@Composable
fun AgregarVehiculoDialog(
    matriculaInicial: String? = null,
    tipoInicial: String? = null,
    onDismissRequest: () -> Unit,
    onVehiculoCreado: (tipo: String, marca: String, modelo: String, anio: Int?, matricula: String?, kilometraje: Int) -> Unit
) {
    var tipo by remember { mutableStateOf(if (tipoInicial == "moto") "moto" else "coche") }
    var marca by remember { mutableStateOf("") }
    var modelo by remember { mutableStateOf("") }
    var anioTexto by remember { mutableStateOf("") }
    var matricula by remember { mutableStateOf(matriculaInicial ?: "") }
    var kilometrajeTexto by remember { mutableStateOf("") }
    var errorMensaje by remember { mutableStateOf<String?>(null) }

    val errorBrandModel = stringResource(R.string.err_brand_model_required)

    AlertDialog(
        onDismissRequest = onDismissRequest,
        title = { Text(stringResource(R.string.add_vehicle), fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(stringResource(R.string.vehicle_type), style = MaterialTheme.typography.labelLarge)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = tipo == "coche",
                        onClick = { tipo = "coche" },
                        label = { Text(stringResource(R.string.car)) },
                        leadingIcon = { Icon(Icons.Default.DirectionsCar, contentDescription = null) },
                        modifier = Modifier.weight(1f)
                    )
                    FilterChip(
                        selected = tipo == "moto",
                        onClick = { tipo = "moto" },
                        label = { Text(stringResource(R.string.motorcycle)) },
                        leadingIcon = { Icon(Icons.Default.TwoWheeler, contentDescription = null) },
                        modifier = Modifier.weight(1f)
                    )
                }

                OutlinedTextField(
                    value = marca,
                    onValueChange = { marca = it },
                    label = { Text(stringResource(R.string.brand_hint)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = modelo,
                    onValueChange = { modelo = it },
                    label = { Text(stringResource(R.string.model_hint)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = matricula,
                        onValueChange = { matricula = it.uppercase() },
                        label = { Text(stringResource(R.string.license_plate)) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters),
                        modifier = Modifier.weight(1f)
                    )

                    OutlinedTextField(
                        value = anioTexto,
                        onValueChange = { if (it.length <= 4) anioTexto = it },
                        label = { Text(stringResource(R.string.year)) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f)
                    )
                }

                OutlinedTextField(
                    value = kilometrajeTexto,
                    onValueChange = { kilometrajeTexto = it },
                    label = { Text(stringResource(R.string.current_mileage)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth()
                )

                errorMensaje?.let {
                    Text(
                        text = it,
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (marca.isBlank() || modelo.isBlank()) {
                        errorMensaje = errorBrandModel
                        return@Button
                    }
                    val km = kilometrajeTexto.toIntOrNull() ?: 0
                    val anio = anioTexto.toIntOrNull()
                    val mat = matricula.ifBlank { null }
                    onVehiculoCreado(tipo, marca, modelo, anio, mat, km)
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
