package pe.condominio.app.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val CondominioColorScheme = lightColorScheme(
    primary = Primario,
    onPrimary = Color.White,
    primaryContainer = AzulSuave,
    onPrimaryContainer = PrimarioOscuro,
    secondary = PrimarioOscuro,
    onSecondary = Color.White,
    secondaryContainer = AzulSuave,
    onSecondaryContainer = PrimarioOscuro,
    tertiary = Exito,
    onTertiary = Color.White,
    background = FondoApp,
    onBackground = TextoPrincipal,
    surface = Color.White,
    onSurface = TextoPrincipal,
    surfaceVariant = AzulDemoFondo,
    onSurfaceVariant = TextoSecundario,
    outline = Borde,
    outlineVariant = Borde,
    error = Error,
    onError = Color.White,
    errorContainer = ErrorFondo,
    onErrorContainer = ErrorTexto,
)

private val CondominioShapes = Shapes(
    extraSmall = RoundedCornerShape(10.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(18.dp),
    extraLarge = RoundedCornerShape(24.dp),
)

@Composable
fun CondominioTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = CondominioColorScheme,
        typography = CondominioTypography,
        shapes = CondominioShapes,
        content = content,
    )
}
