package pe.condominio.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowDropDown
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.Chat
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import pe.condominio.app.ui.theme.AdminFondo
import pe.condominio.app.ui.theme.AzulSuave
import pe.condominio.app.ui.theme.DegradadoFin
import pe.condominio.app.ui.theme.DegradadoInicio
import pe.condominio.app.ui.theme.AdminTexto
import pe.condominio.app.ui.theme.AcentoAmbar
import pe.condominio.app.ui.theme.AcentoAmbarFondo
import pe.condominio.app.ui.theme.AcentoAzul
import pe.condominio.app.ui.theme.AcentoAzulFondo
import pe.condominio.app.ui.theme.AcentoVerde
import pe.condominio.app.ui.theme.AcentoVerdeFondo
import pe.condominio.app.ui.theme.Borde
import pe.condominio.app.ui.theme.ConserjeFondo
import pe.condominio.app.ui.theme.ConserjeTexto
import pe.condominio.app.ui.theme.Error
import pe.condominio.app.ui.theme.ErrorFondo
import pe.condominio.app.ui.theme.ErrorTexto
import pe.condominio.app.ui.theme.ExitoFondo
import pe.condominio.app.ui.theme.ExitoTexto
import pe.condominio.app.ui.theme.FondoApp
import pe.condominio.app.ui.theme.LuminanciaCian
import pe.condominio.app.ui.theme.LuminanciaIndigo
import pe.condominio.app.ui.theme.LuminanciaAmbar
import pe.condominio.app.ui.theme.PendienteFondo
import pe.condominio.app.ui.theme.PendienteTexto
import pe.condominio.app.ui.theme.Primario
import pe.condominio.app.ui.theme.PrimarioOscuro
import pe.condominio.app.ui.theme.PropietarioFondo
import pe.condominio.app.ui.theme.PropietarioTexto
import pe.condominio.app.ui.theme.SistemaFondo
import pe.condominio.app.ui.theme.SistemaTexto
import pe.condominio.app.ui.theme.TextoPrincipal
import pe.condominio.app.ui.theme.TextoSecundario
import pe.condominio.app.ui.theme.WhatsAppVerde
import pe.condominio.app.ui.theme.WhatsAppVerde

@Composable
fun AppCard(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp, pressedElevation = 4.dp),
    ) {
        Column(modifier = Modifier.padding(16.dp), content = content)
    }
}

@Composable
fun ScreenHeader(
    titulo: String,
    subtitulo: String? = null,
    icono: ImageVector? = null,
) {
    val shape = RoundedCornerShape(18.dp)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(Brush.linearGradient(listOf(DegradadoInicio, PrimarioOscuro, DegradadoFin)))
            .border(
                width = 1.dp,
                brush = Brush.linearGradient(
                    colors = listOf(
                        LuminanciaCian.copy(alpha = 0.65f),
                        Color.Transparent,
                        LuminanciaIndigo.copy(alpha = 0.65f),
                    ),
                ),
                shape = shape,
            )
            .padding(horizontal = 18.dp, vertical = 18.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (icono != null) {
                DuotoneIconBadge(
                    icono = icono,
                    primaryColor = Color.White,
                    containerColor = LuminanciaCian.copy(alpha = 0.28f),
                    tamano = 46.dp,
                    iconTamano = 26.dp,
                )
                Spacer(Modifier.width(12.dp))
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = titulo,
                    style = MaterialTheme.typography.headlineMedium,
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                )
                if (!subtitulo.isNullOrBlank()) {
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = subtitulo,
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.White.copy(alpha = 0.84f),
                    )
                }
            }
        }
    }
}

@Composable
fun FormCard(titulo: String, content: @Composable ColumnScope.() -> Unit) {
    AppCard {
        Text(
            text = titulo,
            style = MaterialTheme.typography.titleMedium,
            color = TextoPrincipal,
            fontWeight = FontWeight.Bold,
        )
        Spacer(Modifier.height(10.dp))
        content()
    }
}

@Composable
fun KpiCard(
    titulo: String,
    valor: Int,
    modifier: Modifier = Modifier,
    icono: ImageVector = Icons.Rounded.Info,
    acento: Color = Primario,
) {
    AppCard(modifier = modifier) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(acento.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icono,
                    contentDescription = null,
                    tint = acento,
                    modifier = Modifier.size(22.dp),
                )
            }
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = titulo,
                    style = MaterialTheme.typography.bodySmall,
                    color = TextoSecundario,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = valor.toString(),
                    style = MaterialTheme.typography.headlineMedium,
                    color = TextoPrincipal,
                    fontWeight = FontWeight.ExtraBold,
                )
            }
        }
    }
}

@Composable
private fun PillBase(
    texto: String,
    fondo: Color,
    colorTexto: Color,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .background(fondo)
            .padding(horizontal = 10.dp, vertical = 3.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = texto,
            color = colorTexto,
            style = MaterialTheme.typography.labelMedium,
            maxLines = 1,
        )
    }
}

enum class EstadoPill { OK, PENDIENTE, CANCELADO, NEUTRAL }

fun estadoPillDe(texto: String): EstadoPill = when {
    Regex(
        "Pagado|Entregado|Confirmada|Registrada|Resuelta|Finalizado|Retirado|Disponible|Vigente|Limpio y conforme",
        RegexOption.IGNORE_CASE,
    ).containsMatchIn(texto) -> EstadoPill.OK

    Regex(
        "Pendiente|Recibido|Abierta|En curso|Programado|En edificio|Se está terminando|Ocupado|Regular|Por confirmar|En coordinación",
        RegexOption.IGNORE_CASE,
    ).containsMatchIn(texto) -> EstadoPill.PENDIENTE

    Regex(
        "Cancelada|Cancelado|Desactivado|Vencido|Por pedir|Malo|Incompleto",
        RegexOption.IGNORE_CASE,
    ).containsMatchIn(texto) -> EstadoPill.CANCELADO

    else -> EstadoPill.NEUTRAL
}

@Composable
fun StatusPill(texto: String, tipo: EstadoPill = estadoPillDe(texto)) {
    val (fondo, colorTexto) = when (tipo) {
        EstadoPill.OK -> ExitoFondo to ExitoTexto
        EstadoPill.PENDIENTE -> PendienteFondo to PendienteTexto
        EstadoPill.CANCELADO -> ErrorFondo to ErrorTexto
        EstadoPill.NEUTRAL -> SistemaFondo to SistemaTexto
    }
    PillBase(texto = texto, fondo = fondo, colorTexto = colorTexto)
}

/** Insignia de rol: admin (rojo), conserje (ámbar), propietario (verde), sistema (azul). */
@Composable
fun RoleBadge(rolKey: String) {
    val clave = rolKey.lowercase()
    val (fondo, colorTexto) = when (clave) {
        "admin" -> AdminFondo to AdminTexto
        "conserje" -> ConserjeFondo to ConserjeTexto
        "propietario" -> PropietarioFondo to PropietarioTexto
        else -> SistemaFondo to SistemaTexto
    }
    PillBase(texto = clave, fondo = fondo, colorTexto = colorTexto)
}

/** Insignia tipo píldora con ícono duotono (fondo degradado 2 capas + borde luminoso). */
@Composable
fun DuotoneIconBadge(
    icono: ImageVector,
    primaryColor: Color = LuminanciaCian,
    containerColor: Color = LuminanciaCian.copy(alpha = 0.22f),
    tamano: Dp = 48.dp,
    iconTamano: Dp = 24.dp,
) {
    val shape = RoundedCornerShape(16.dp)
    Box(
        modifier = Modifier
            .size(tamano)
            .clip(shape)
            .background(containerColor)
            .drawWithContent {
                drawContent()
                drawRoundRect(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            primaryColor.copy(alpha = 0.45f),
                            primaryColor.copy(alpha = 0.14f),
                            Color.Transparent,
                        ),
                        center = Offset(size.width / 2f, size.height * 0.42f),
                        radius = size.maxDimension * 0.9f,
                    ),
                    size = size,
                    cornerRadius = CornerRadius(16.dp.toPx()),
                )
            },
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icono,
            contentDescription = null,
            tint = primaryColor,
            modifier = Modifier.size(iconTamano),
        )
    }
}

/** Avatar circular con degradado suave e iniciales del texto (o ícono si se provee). */
@Composable
fun AvatarIniciales(
    texto: String = "",
    icono: ImageVector? = null,
    tamano: Dp = 48.dp,
    acento: Color = Primario,
) {
    val iniciales = texto.trim().take(2).uppercase().ifBlank { "?" }
    val shape = CircleShape
    Box(
        modifier = Modifier
            .size(tamano)
            .clip(shape)
            .background(
                Brush.linearGradient(
                    listOf(
                        acento.copy(alpha = 0.22f),
                        acento.copy(alpha = 0.05f),
                    ),
                ),
            )
            .drawWithContent {
                drawContent()
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            acento.copy(alpha = 0.35f),
                            Color.Transparent,
                        ),
                        center = Offset(size.width * 0.5f, size.height * 0.35f),
                        radius = size.maxDimension * 0.7f,
                    ),
                )
            },
        contentAlignment = Alignment.Center,
    ) {
        if (icono != null) {
            Icon(
                imageVector = icono,
                contentDescription = null,
                tint = acento,
                modifier = Modifier.size(tamano / 2f),
            )
        } else {
            Text(
                text = iniciales,
                color = acento,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
            )
        }
    }
}

/** Chip tipo pastel con etiqueta de rubro (Gas / Agua, Bodega, Restaurante, etc.). */
@Composable
fun ChipEtiqueta(
    texto: String,
    seleccionado: Boolean = false,
    modifier: Modifier = Modifier,
) {
    val colorFondo = if (seleccionado) AcentoAmbarFondo else Color.White.copy(alpha = 0.94f)
    val colorTexto = if (seleccionado) AcentoAmbar else TextoPrincipal
    val shape = RoundedCornerShape(20.dp)
    Box(
        modifier = modifier
            .height(32.dp)
            .clip(shape)
            .background(colorFondo)
            .border(1.dp, AcentoAmbarFondo, shape)
            .padding(horizontal = 10.dp, vertical = 2.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = texto,
            color = colorTexto,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/** Fila de dos botones de acción rápida (WhatsApp / Llamar) al estilo resort boutique. */
@Composable
fun BotonAccionRapida(
    whatsappOnClick: () -> Unit,
    llamarOnClick: () -> Unit,
    whatsappColor: Color = WhatsAppVerde,
    llamarColor: Color = Primario,
) {
    val shape = RoundedCornerShape(20.dp)
    Row(
        modifier = Modifier.fillMaxWidth().height(52.dp).clip(shape),
        horizontalArrangement = Arrangement.spacedBy(0.dp),
    ) {
        Box(
            modifier = Modifier.weight(1f).clip(shape).background(whatsappColor),
            contentAlignment = Alignment.Center,
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Chat,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(22.dp),
                )
                Text(
                    text = "WhatsApp",
                    color = Color.White,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                )
            }
        }
        .clickable(onClick = whatsappOnClick)

        Box(
            modifier = Modifier.weight(1f).clip(shape).background(llamarColor),
            contentAlignment = Alignment.Center,
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Call,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(22.dp),
                )
                Text(
                    text = "Llamar",
                    color = Color.White,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                )
            }
        }
        .clickable(onClick = llamarOnClick)
    }
}

@Composable
fun PrimaryButton(
    texto: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val interactionSource = remember { MutableInteractionSource() }
    Button(
        onClick = onClick,
        enabled = enabled,
        interactionSource = interactionSource,
        modifier = modifier
            .height(48.dp)
            .glowPress(
                interactionSource = interactionSource,
                glowColor = LuminanciaCian,
                cornerRadius = 10.dp,
                enabled = enabled,
            ),
        shape = RoundedCornerShape(10.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = Primario,
            contentColor = Color.White,
            disabledContainerColor = Primario.copy(alpha = 0.35f),
            disabledContentColor = Color.White.copy(alpha = 0.85f),
        ),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 0.dp),
    ) {
        Text(
            text = texto,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
        )
    }
}

@Composable
fun SecondaryButton(
    texto: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val interactionSource = remember { MutableInteractionSource() }
    OutlinedButton(
        onClick = onClick,
        enabled = enabled,
        interactionSource = interactionSource,
        modifier = modifier
            .height(48.dp)
            .glowPress(
                interactionSource = interactionSource,
                glowColor = LuminanciaCian,
                cornerRadius = 10.dp,
                enabled = enabled,
            ),
        shape = RoundedCornerShape(10.dp),
        colors = ButtonDefaults.outlinedButtonColors(
            containerColor = Color.White,
            contentColor = TextoPrincipal,
            disabledContentColor = TextoSecundario,
        ),
        border = BorderStroke(1.dp, Borde),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 0.dp),
    ) {
        Text(
            text = texto,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
        )
    }
}

@Composable
fun SmallPrimaryButton(
    texto: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val interactionSource = remember { MutableInteractionSource() }
    Button(
        onClick = onClick,
        enabled = enabled,
        interactionSource = interactionSource,
        modifier = modifier
            .height(40.dp)
            .glowPress(
                interactionSource = interactionSource,
                glowColor = LuminanciaCian,
                cornerRadius = 10.dp,
                enabled = enabled,
            ),
        shape = RoundedCornerShape(10.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = Primario,
            contentColor = Color.White,
            disabledContainerColor = Primario.copy(alpha = 0.35f),
        ),
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
    ) {
        Text(
            text = texto,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
        )
    }
}

@Composable
fun SmallSecondaryButton(
    texto: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val interactionSource = remember { MutableInteractionSource() }
    OutlinedButton(
        onClick = onClick,
        enabled = enabled,
        interactionSource = interactionSource,
        modifier = modifier
            .height(40.dp)
            .glowPress(
                interactionSource = interactionSource,
                glowColor = LuminanciaCian,
                cornerRadius = 10.dp,
                enabled = enabled,
            ),
        shape = RoundedCornerShape(10.dp),
        colors = ButtonDefaults.outlinedButtonColors(
            containerColor = Color.White,
            contentColor = TextoPrincipal,
        ),
        border = BorderStroke(1.dp, Borde),
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
    ) {
        Text(
            text = texto,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
        )
    }
}

@Composable
fun AppTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    placeholder: String? = null,
    enabled: Boolean = true,
    singleLine: Boolean = true,
    minLines: Int = 1,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    isError: Boolean = false,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        placeholder = placeholder?.let { texto -> { Text(texto, color = TextoSecundario.copy(alpha = 0.7f)) } },
        modifier = modifier,
        enabled = enabled,
        singleLine = singleLine,
        minLines = minLines,
        keyboardOptions = keyboardOptions,
        visualTransformation = visualTransformation,
        isError = isError,
        shape = RoundedCornerShape(10.dp),
        textStyle = MaterialTheme.typography.bodyLarge.copy(color = TextoPrincipal),
        colors = OutlinedTextFieldDefaults.colors(
            focusedTextColor = TextoPrincipal,
            unfocusedTextColor = TextoPrincipal,
            disabledTextColor = TextoPrincipal.copy(alpha = 0.65f),
            focusedContainerColor = Color.White,
            unfocusedContainerColor = Color.White,
            disabledContainerColor = Color.White.copy(alpha = 0.6f),
            focusedBorderColor = Primario,
            unfocusedBorderColor = Borde,
            disabledBorderColor = Borde,
            errorBorderColor = Error,
            focusedLabelColor = Primario,
            unfocusedLabelColor = TextoSecundario,
            disabledLabelColor = TextoSecundario.copy(alpha = 0.7f),
            cursorColor = Primario,
        ),
    )
}

@Composable
fun SelectorField(
    label: String,
    selected: String,
    options: List<String>,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    var expanded by remember { mutableStateOf(false) }

    Column(modifier = modifier) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = TextoSecundario,
        )
        Spacer(Modifier.height(4.dp))
        Box {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(if (enabled) Color.White else Color.White.copy(alpha = 0.6f))
                    .border(1.dp, Borde, RoundedCornerShape(10.dp))
                    .clickable(enabled = enabled) { expanded = true }
                    .padding(horizontal = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = selected,
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.bodyLarge,
                    color = if (enabled) TextoPrincipal else TextoSecundario,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Icon(
                    imageVector = Icons.Rounded.ArrowDropDown,
                    contentDescription = "Desplegable",
                    tint = TextoSecundario,
                )
            }
            DropdownMenu(
                expanded = expanded,
                onDismissRequest = { expanded = false },
                containerColor = Color.White,
            ) {
                options.forEach { opcion ->
                    DropdownMenuItem(
                        text = { Text(opcion, color = TextoPrincipal) },
                        onClick = {
                            onSelect(opcion)
                            expanded = false
                        },
                    )
                }
            }
        }
    }
}

@Composable
fun EmptyState(
    texto: String,
    icono: ImageVector = Icons.Rounded.Info,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier.size(54.dp).clip(RoundedCornerShape(12.dp)).background(Color.White),
            contentAlignment = Alignment.Center,
        ) {
            AvatarIniciales(icono = icono, tamano = 28.dp)
        }
        Spacer(Modifier.height(10.dp))
        Text(
            text = texto,
            style = MaterialTheme.typography.bodyMedium,
            color = TextoSecundario,
            textAlign = TextAlign.Center,
        )
    }
}

/** Fila simple etiqueta/valor para tarjetas de detalle. */
@Composable
fun DetailRow(etiqueta: String, valor: String) {
    Row(modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp)) {
        Text(
            text = etiqueta,
            style = MaterialTheme.typography.bodySmall,
            color = TextoSecundario,
            modifier = Modifier.width(92.dp),
        )
        Text(
            text = valor,
            style = MaterialTheme.typography.bodyMedium,
            color = TextoPrincipal,
            modifier = Modifier.weight(1f),
        )
    }
}
