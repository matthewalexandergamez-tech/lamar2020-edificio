package pe.condominio.app.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import pe.condominio.app.ui.theme.AzulSuave
import pe.condominio.app.ui.theme.Borde
import pe.condominio.app.ui.theme.LuminanciaCian
import pe.condominio.app.ui.theme.LuminanciaIndigo
import pe.condominio.app.ui.theme.TextoPrincipal

/**
 * Efecto táctil "Modern Glass & Luminance": micro-escala al presionar y resplandor
 * radial + borde con gradiente. Se usa junto a un componente que ya gestiona el clic
 * (por ejemplo `Button` con la misma [interactionSource]).
 */
@Composable
fun Modifier.glowPress(
    interactionSource: MutableInteractionSource,
    glowColor: Color = LuminanciaCian,
    cornerRadius: Dp = 18.dp,
    scalePressed: Float = 0.96f,
    enabled: Boolean = true,
): Modifier {
    val pressed by interactionSource.collectIsPressedAsState()
    val activo = pressed && enabled
    val escala by animateFloatAsState(
        targetValue = if (activo) scalePressed else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMediumLow,
        ),
        label = "luminancePressScale",
    )
    val brillo by animateFloatAsState(
        targetValue = if (activo) 1f else 0f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMedium,
        ),
        label = "luminancePressGlow",
    )
    return this
        .graphicsLayer {
            scaleX = escala
            scaleY = escala
        }
        .drawWithContent {
            val radio = cornerRadius.toPx()
            if (brillo > 0.01f) {
                drawRoundRect(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            glowColor.copy(alpha = 0.42f * brillo),
                            glowColor.copy(alpha = 0.12f * brillo),
                            Color.Transparent,
                        ),
                        center = Offset(size.width * 0.5f, size.height * 0.35f),
                        radius = size.maxDimension * 0.85f,
                    ),
                    size = size,
                    cornerRadius = CornerRadius(radio, radio),
                )
            }
            drawContent()
            if (brillo > 0.01f) {
                drawRoundRect(
                    brush = Brush.linearGradient(
                        colors = listOf(
                            glowColor.copy(alpha = 0.9f * brillo),
                            Color.White.copy(alpha = 0.35f * brillo),
                            LuminanciaIndigo.copy(alpha = 0.8f * brillo),
                        ),
                    ),
                    size = size,
                    cornerRadius = CornerRadius(radio, radio),
                    style = Stroke(width = 1.8.dp.toPx()),
                )
            }
        }
}

/**
 * Hace clicable cualquier superficie con el acabado de iluminación al presionar:
 * escala 0.96f, halo radial y borde degradado en cian (o ámbar según acento).
 */
@Composable
fun Modifier.glowClickable(
    enabled: Boolean = true,
    glowColor: Color = LuminanciaCian,
    cornerRadius: Dp = 18.dp,
    scalePressed: Float = 0.96f,
    role: Role = Role.Button,
    onClickLabel: String? = null,
    onClick: () -> Unit,
): Modifier {
    val interactionSource = remember { MutableInteractionSource() }
    return glowPress(
        interactionSource = interactionSource,
        glowColor = glowColor,
        cornerRadius = cornerRadius,
        scalePressed = scalePressed,
        enabled = enabled,
    ).clickable(
        interactionSource = interactionSource,
        indication = null,
        enabled = enabled,
        onClickLabel = onClickLabel,
        role = role,
        onClick = onClick,
    )
}

/** Chip de filtro tipo píldora con cristal claro y luminiscencia cian/índigo al seleccionar. */
@Composable
fun GlassFilterChip(
    texto: String,
    seleccionado: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    glowColor: Color = LuminanciaCian,
) {
    val shape = RoundedCornerShape(50)
    val fondo = if (seleccionado) {
        Brush.horizontalGradient(listOf(LuminanciaCian, LuminanciaIndigo))
    } else {
        Brush.horizontalGradient(
            listOf(
                Color.White.copy(alpha = 0.94f),
                Color(0xFFEDF4FF),
            ),
        )
    }
    Box(
        modifier = modifier
            .height(38.dp)
            .then(
                if (seleccionado) {
                    Modifier.shadow(
                        elevation = 4.dp,
                        shape = shape,
                        clip = false,
                        ambientColor = LuminanciaCian,
                        spotColor = LuminanciaIndigo,
                    )
                } else {
                    Modifier
                },
            )
            .clip(shape)
            .background(brush = fondo)
            .then(if (seleccionado) Modifier else Modifier.border(1.dp, Borde, shape))
            .glowClickable(
                enabled = enabled,
                glowColor = glowColor,
                cornerRadius = 19.dp,
                role = Role.Tab,
                onClick = onClick,
            )
            .padding(horizontal = 12.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = texto,
            style = MaterialTheme.typography.labelMedium,
            color = if (seleccionado) Color.White else TextoPrincipal,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/** Barra de progreso luminosa con llenado animado (`animateFloatAsState`) y degradado brillante. */
@Composable
fun GlowProgressBar(
    progreso: Float,
    modifier: Modifier = Modifier,
    height: Dp = 12.dp,
    colors: List<Color> = listOf(LuminanciaCian, LuminanciaIndigo),
) {
    val objetivo = progreso.coerceIn(0f, 1f)
    var iniciado by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { iniciado = true }
    val llenado by animateFloatAsState(
        targetValue = if (iniciado) objetivo else 0f,
        animationSpec = tween(durationMillis = 700, easing = FastOutSlowInEasing),
        label = "luminanceProgress",
    )
    val shape = RoundedCornerShape(50)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .clip(shape)
            .background(AzulSuave)
            .border(1.dp, Color.White.copy(alpha = 0.75f), shape),
    ) {
        if (llenado > 0.001f) {
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .fillMaxWidth(llenado)
                    .clip(shape)
                    .background(Brush.horizontalGradient(colors))
                    .drawWithContent {
                        drawContent()
                        drawRect(
                            brush = Brush.verticalGradient(
                                colors = listOf(
                                    Color.White.copy(alpha = 0.45f),
                                    Color.Transparent,
                                ),
                                endY = size.height * 0.6f,
                            ),
                            size = size,
                        )
                    },
            )
        }
    }
}
