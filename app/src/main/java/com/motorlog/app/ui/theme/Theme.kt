package com.motorlog.app.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

// Paleta Automoción MotorLog
val AzulCobaltoLight = Color(0xFF1D4ED8)      // Botones principales y FAB
val AzulCobaltoDark = Color(0xFF60A5FA)       // Botones en modo oscuro
val AzulContenedorLight = Color(0xFFDBEAFE)   // Tarjetas destacadas y chips activos
val AzulContenedorDark = Color(0xFF1E3A8A)

val AceroSecundarioLight = Color(0xFF475569)  // Textos secundarios e iconos técnicos
val AceroSecundarioDark = Color(0xFF94A3B8)

val AmbarTestigoLight = Color(0xFFD97706)     // Alertas de ITV / Mantenimiento próximo
val AmbarTestigoDark = Color(0xFFFBBF24)
val AmbarContenedorLight = Color(0xFFFEF3C7)
val AmbarContenedorDark = Color(0xFF78350F)

val FondoClaro = Color(0xFFF8FAFC)            // Blanco técnico muy limpio
val SuperficieClaro = Color(0xFFFFFFFF)       // Tarjetas de facturas
val FondoOscuro = Color(0xFF0F172A)           // Gris asfalto / pizarra oscuro
val SuperficieOscuro = Color(0xFF1E293B)      // Tarjetas en modo oscuro

private val LightColorScheme = lightColorScheme(
    primary = AzulCobaltoLight,
    onPrimary = Color.White,
    primaryContainer = AzulContenedorLight,
    onPrimaryContainer = Color(0xFF1E3A8A),
    secondary = AceroSecundarioLight,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFE2E8F0),
    onSecondaryContainer = Color(0xFF0F172A),
    tertiary = AmbarTestigoLight,
    onTertiary = Color.White,
    tertiaryContainer = AmbarContenedorLight,
    onTertiaryContainer = Color(0xFF78350F),
    background = FondoClaro,
    onBackground = Color(0xFF0F172A),
    surface = SuperficieClaro,
    onSurface = Color(0xFF0F172A),
    surfaceVariant = Color(0xFFF1F5F9),
    onSurfaceVariant = Color(0xFF475569),
    outline = Color(0xFFCBD5E1)
)

private val DarkColorScheme = darkColorScheme(
    primary = AzulCobaltoDark,
    onPrimary = Color(0xFF0F172A),
    primaryContainer = AzulContenedorDark,
    onPrimaryContainer = Color(0xFFDBEAFE),
    secondary = AceroSecundarioDark,
    onSecondary = Color(0xFF0F172A),
    secondaryContainer = Color(0xFF334155),
    onSecondaryContainer = Color(0xFFF8FAFC),
    tertiary = AmbarTestigoDark,
    onTertiary = Color(0xFF0F172A),
    tertiaryContainer = AmbarContenedorDark,
    onTertiaryContainer = Color(0xFFFEF3C7),
    background = FondoOscuro,
    onBackground = Color(0xFFF8FAFC),
    surface = SuperficieOscuro,
    onSurface = Color(0xFFF8FAFC),
    surfaceVariant = Color(0xFF1E293B),
    onSurfaceVariant = Color(0xFF94A3B8),
    outline = Color(0xFF334155)
)

@Composable
fun MotorLogTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    val view = LocalView.current

    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            val controller = WindowCompat.getInsetsController(window, view)
            controller.isAppearanceLightStatusBars = !darkTheme
            controller.isAppearanceLightNavigationBars = !darkTheme
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        content = content
    )
}
