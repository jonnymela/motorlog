package com.motorlog.app.utils

import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.motorlog.ai.R

enum class CategoriaServicio(
    val id: String,
    @StringRes val nombreResId: Int,
    val aliasEspanol: String,
    val aliasIngles: String
) {
    ACEITE_FILTROS("oil_filters", R.string.cat_oil_filters, "Aceite y Filtros", "Oil & Filters"),
    NEUMATICOS("tires", R.string.cat_tires_wheels, "Neumáticos", "Tires & Wheels"),
    FRENOS("brakes", R.string.cat_brakes, "Frenos", "Brakes"),
    BATERIA_ELECTRICIDAD("battery", R.string.cat_battery_electrical, "Batería y Electricidad", "Battery & Electrical"),
    TRANSMISION_EMBRAGUE("transmission", R.string.cat_transmission_clutch, "Transmisión y Embrague", "Transmission & Clutch"),
    KIT_ARRASTRE("chain", R.string.cat_chain_drive, "Kit de Arrastre / Cadena", "Chain & Drive Kit"),
    SUSPENSION_DIRECCION("suspension", R.string.cat_suspension_steering, "Suspensión y Dirección", "Suspension & Steering"),
    MOTOR_DISTRIBUCION("engine", R.string.cat_engine_timing, "Motor y Distribución", "Engine & Timing"),
    ESCAPE_EMISIONES("exhaust", R.string.cat_exhaust_emissions, "Escape y Emisiones", "Exhaust & Emissions"),
    CLIMATIZACION("hvac", R.string.cat_hvac, "Climatización", "HVAC / Air Conditioning"),
    ITV_TRAMITES("inspection", R.string.cat_inspection, "ITV y Trámites", "Inspection & Registration"),
    CHAPA_PINTURA("bodywork", R.string.cat_bodywork_glass, "Chapa, Pintura y Lunas", "Bodywork, Paint & Glass"),
    REVISION_GENERAL("general_service", R.string.cat_general_service, "Revisión General", "General Service"),
    OTROS("other", R.string.cat_other, "Otros", "Other");

    val nombreLocalizado: String
        @Composable
        get() = stringResource(nombreResId)

    companion object {
        fun fromString(str: String): CategoriaServicio {
            val s = str.trim()
            if (s.isEmpty()) return OTROS

            return entries.find { cat ->
                cat.id.equals(s, ignoreCase = true) ||
                cat.aliasEspanol.equals(s, ignoreCase = true) ||
                cat.aliasIngles.equals(s, ignoreCase = true)
            } ?: entries.find { cat ->
                when (cat) {
                    ACEITE_FILTROS -> s.contains("Aceite", ignoreCase = true) || s.contains("Oil", ignoreCase = true) || s.contains("Filtro", ignoreCase = true) || s.contains("Filter", ignoreCase = true)
                    NEUMATICOS -> s.contains("Neum", ignoreCase = true) || s.contains("Tire", ignoreCase = true) || s.contains("Wheel", ignoreCase = true) || s.contains("Rueda", ignoreCase = true)
                    FRENOS -> s.contains("Freno", ignoreCase = true) || s.contains("Brak", ignoreCase = true) || s.contains("Pastilla", ignoreCase = true) || s.contains("Disco", ignoreCase = true)
                    BATERIA_ELECTRICIDAD -> s.contains("Bater", ignoreCase = true) || s.contains("Batter", ignoreCase = true) || s.contains("Electr", ignoreCase = true)
                    TRANSMISION_EMBRAGUE -> s.contains("Transm", ignoreCase = true) || s.contains("Embrag", ignoreCase = true) || s.contains("Clutch", ignoreCase = true)
                    KIT_ARRASTRE -> s.contains("Chain", ignoreCase = true) || s.contains("Arrastre", ignoreCase = true) || s.contains("Cadena", ignoreCase = true)
                    SUSPENSION_DIRECCION -> s.contains("Suspen", ignoreCase = true) || s.contains("Direcc", ignoreCase = true) || s.contains("Steer", ignoreCase = true) || s.contains("Alinea", ignoreCase = true)
                    MOTOR_DISTRIBUCION -> s.contains("Motor", ignoreCase = true) || s.contains("Engin", ignoreCase = true) || s.contains("Distrib", ignoreCase = true) || s.contains("Timing", ignoreCase = true)
                    ESCAPE_EMISIONES -> s.contains("Escape", ignoreCase = true) || s.contains("Exhaust", ignoreCase = true) || s.contains("Emisi", ignoreCase = true)
                    CLIMATIZACION -> s.contains("Climat", ignoreCase = true) || s.contains("Aire", ignoreCase = true) || s.contains("HVAC", ignoreCase = true) || s.contains("Condit", ignoreCase = true)
                    ITV_TRAMITES -> s.contains("ITV", ignoreCase = true) || s.contains("Inspect", ignoreCase = true) || s.contains("MOT", ignoreCase = true)
                    CHAPA_PINTURA -> s.contains("Chapa", ignoreCase = true) || s.contains("Pintur", ignoreCase = true) || s.contains("Luna", ignoreCase = true) || s.contains("Body", ignoreCase = true) || s.contains("Glass", ignoreCase = true)
                    REVISION_GENERAL -> s.contains("Revis", ignoreCase = true) || s.contains("Gener", ignoreCase = true)
                    OTROS -> false
                }
            } ?: OTROS
        }
    }
}
