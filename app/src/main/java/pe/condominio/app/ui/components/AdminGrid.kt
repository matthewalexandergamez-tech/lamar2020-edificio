package pe.condominio.app.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import pe.condominio.app.ui.theme.AzulSuave
import pe.condominio.app.ui.theme.Borde
import pe.condominio.app.ui.theme.LuminanciaAmbar
import pe.condominio.app.ui.theme.LuminanciaCian
import pe.condominio.app.ui.theme.Pendiente
import pe.condominio.app.ui.theme.Primario
import pe.condominio.app.ui.theme.TextoPrincipal
import pe.condominio.app.ui.theme.TextoSecundario

/**
 * Tarjeta compacta para las parrillas de 2 columnas de conserjería:
 * miniatura/icono, título, subtítulo, fecha y chip de estado.
 */
@Composable
fun AdminGridCard(
    titulo: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    subtitulo: String? = null,
    detalle: String? = null,
    fecha: String? = null,
    estado: String? = null,
    estadoTipo: EstadoPill? = null,
    fotoArchivo: String? = null,
    icono: ImageVector? = null,
    resaltado: Boolean = false,
) {
    val interactionSource = remember { MutableInteractionSource() }
    Card(
        onClick = onClick,
        modifier = modifier
            .fillMaxWidth()
            .glowPress(
                interactionSource = interactionSource,
                glowColor = if (resaltado) LuminanciaAmbar else LuminanciaCian,
                cornerRadius = 16.dp,
            ),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        border = BorderStroke(
            width = if (resaltado) 2.dp else 1.dp,
            color = if (resaltado) Pendiente else Borde,
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        interactionSource = interactionSource,
    ) {
        Column(modifier = Modifier.padding(10.dp)) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(92.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(AzulSuave),
                contentAlignment = Alignment.Center,
            ) {
                if (!fotoArchivo.isNullOrBlank()) {
                    FotoThumb(
                        archivo = fotoArchivo,
                        tamano = 92.dp,
                        modifier = Modifier.fillMaxWidth(),
                        onClick = onClick,
                    )
                } else if (icono != null) {
                    Icon(
                        imageVector = icono,
                        contentDescription = null,
                        tint = Primario,
                        modifier = Modifier.size(34.dp),
                    )
                } else {
                    Text(
                        text = titulo.trim().take(1).uppercase().ifBlank { "•" },
                        style = MaterialTheme.typography.headlineMedium,
                        color = Primario,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
            Text(
                text = titulo,
                style = MaterialTheme.typography.titleSmall,
                color = TextoPrincipal,
                fontWeight = FontWeight.Bold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            if (!subtitulo.isNullOrBlank()) {
                Spacer(Modifier.height(2.dp))
                Text(
                    text = subtitulo,
                    style = MaterialTheme.typography.bodySmall,
                    color = TextoSecundario,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (!detalle.isNullOrBlank()) {
                Text(
                    text = detalle,
                    style = MaterialTheme.typography.bodySmall,
                    color = TextoSecundario,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (!fecha.isNullOrBlank()) {
                Spacer(Modifier.height(4.dp))
                Text(
                    text = fecha,
                    style = MaterialTheme.typography.labelSmall,
                    color = TextoSecundario,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (!estado.isNullOrBlank()) {
                Spacer(Modifier.height(6.dp))
                StatusPill(texto = estado, tipo = estadoTipo ?: estadoPillDe(estado))
            }
        }
    }
}

/** Botón flotante inferior derecho con signo + y etiqueta breve. */
@Composable
fun AdminFab(
    texto: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    containerColor: Color = Primario,
    glowColor: Color = LuminanciaCian,
) {
    val interactionSource = remember { MutableInteractionSource() }
    ExtendedFloatingActionButton(
        onClick = onClick,
        modifier = modifier.glowPress(
            interactionSource = interactionSource,
            glowColor = glowColor,
            cornerRadius = 18.dp,
        ),
        containerColor = containerColor,
        contentColor = Color.White,
        shape = RoundedCornerShape(18.dp),
        elevation = FloatingActionButtonDefaults.elevation(defaultElevation = 4.dp),
        interactionSource = interactionSource,
        icon = { Icon(Icons.Rounded.Add, contentDescription = null) },
        text = {
            Text(
                text = texto,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
            )
        },
    )
}

/** Hoja inferior con un formulario desplazable (crear/editar). */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminFormSheet(
    titulo: String,
    onDismiss: () -> Unit,
    content: @Composable ColumnScope.() -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = Color.White,
        dragHandle = { BottomSheetDefaults.DragHandle(color = Borde) },
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(start = 18.dp, end = 18.dp, bottom = 28.dp),
        ) {
            Text(
                text = titulo,
                style = MaterialTheme.typography.titleLarge,
                color = TextoPrincipal,
                fontWeight = FontWeight.Bold,
            )
            Spacer(Modifier.height(12.dp))
            content()
        }
    }
}
