package pe.condominio.app.ui.screens

import android.widget.Toast
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.List
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import pe.condominio.app.data.model.AppData
import pe.condominio.app.data.model.EstadoAcceso
import pe.condominio.app.data.model.EstadoCompra
import pe.condominio.app.data.model.EstadoGasto
import pe.condominio.app.data.model.EstadoIncidencia
import pe.condominio.app.data.model.EstadoPaquete
import pe.condominio.app.data.model.EstadoReposicion
import pe.condominio.app.data.model.EstadoReserva
import pe.condominio.app.data.model.EstadoSolicitud
import pe.condominio.app.data.model.Inquilino
import pe.condominio.app.data.model.Rol
import pe.condominio.app.data.model.Usuario
import pe.condominio.app.domain.inquilinosVisibles
import pe.condominio.app.domain.medidoresVisibles
import pe.condominio.app.domain.vigente
import pe.condominio.app.ui.CondominioViewModel
import pe.condominio.app.ui.components.AdminFormSheet
import pe.condominio.app.ui.components.AppCard
import pe.condominio.app.ui.components.AppTextField
import pe.condominio.app.ui.components.EmptyState
import pe.condominio.app.ui.components.EstadoPill
import pe.condominio.app.ui.components.KpiCard
import pe.condominio.app.ui.components.PrimaryButton
import pe.condominio.app.ui.components.ScreenHeader
import pe.condominio.app.ui.components.SmallSecondaryButton
import pe.condominio.app.ui.components.StatusPill
import pe.condominio.app.ui.navigation.AppDestination
import pe.condominio.app.ui.theme.AcentoAmbar
import pe.condominio.app.ui.theme.AcentoAmbarFondo
import pe.condominio.app.ui.theme.AcentoAzul
import pe.condominio.app.ui.theme.AcentoAzulFondo
import pe.condominio.app.ui.theme.AcentoCeleste
import pe.condominio.app.ui.theme.AcentoCelesteFondo
import pe.condominio.app.ui.theme.AcentoRosa
import pe.condominio.app.ui.theme.AcentoRosaFondo
import pe.condominio.app.ui.theme.AcentoVerde
import pe.condominio.app.ui.theme.AcentoVerdeFondo
import pe.condominio.app.ui.theme.AcentoVioleta
import pe.condominio.app.ui.theme.AcentoVioletaFondo
import pe.condominio.app.ui.theme.Borde
import pe.condominio.app.ui.theme.TextoPrincipal
import pe.condominio.app.ui.theme.TextoSecundario
import pe.condominio.app.util.Fechas

private data class KpiVisual(
    val titulo: String,
    val valor: Int,
    val icono: ImageVector,
    val acento: Color,
)

private data class AcentoPastel(
    val fondo: Color,
    val icono: Color,
)

private val acentosPastel = listOf(
    AcentoPastel(AcentoAzulFondo, AcentoAzul),
    AcentoPastel(AcentoVerdeFondo, AcentoVerde),
    AcentoPastel(AcentoAmbarFondo, AcentoAmbar),
    AcentoPastel(AcentoRosaFondo, AcentoRosa),
    AcentoPastel(AcentoVioletaFondo, AcentoVioleta),
    AcentoPastel(AcentoCelesteFondo, AcentoCeleste),
)

@Composable
fun DashboardScreen(
    data: AppData,
    sesion: Usuario,
    viewModel: CondominioViewModel,
    onNavigate: (AppDestination) -> Unit,
) {
    val context = LocalContext.current
    val kpis: List<KpiVisual> = when (sesion.rol) {
        Rol.PROPIETARIO -> listOf(
            KpiVisual(
                "Mis paquetes por recoger",
                data.paquetes.count { it.depto == sesion.depto && it.estado == EstadoPaquete.RECIBIDO },
                Icons.Filled.Email,
                AcentoAzul,
            ),
            KpiVisual(
                "Mis cuotas pendientes",
                data.gastos.count { it.depto == sesion.depto && it.estado == EstadoGasto.PENDIENTE },
                Icons.Filled.ShoppingCart,
                AcentoAmbar,
            ),
            KpiVisual(
                "Mis reservas",
                data.reservas.count { it.depto == sesion.depto },
                Icons.Filled.DateRange,
                AcentoVerde,
            ),
            KpiVisual(
                "Mis lecturas de agua",
                data.medidoresVisibles(sesion).size,
                Icons.Filled.Settings,
                AcentoCeleste,
            ),
        )

        Rol.INQUILINO -> listOf(
            KpiVisual(
                "Mis paquetes por recoger",
                data.paquetes.count { it.depto == sesion.depto && it.estado == EstadoPaquete.RECIBIDO },
                Icons.Filled.Email,
                AcentoAzul,
            ),
            KpiVisual(
                "Accesos en el edificio",
                data.visitas.count { it.depto == sesion.depto && it.estado == EstadoAcceso.EN_EDIFICIO },
                Icons.Filled.Person,
                AcentoVerde,
            ),
            KpiVisual(
                "Mis reservas",
                data.reservas.count { it.depto == sesion.depto },
                Icons.Filled.DateRange,
                AcentoAmbar,
            ),
            KpiVisual(
                "Anuncios",
                data.anuncios.size,
                Icons.Filled.Notifications,
                AcentoVioleta,
            ),
        )

        Rol.CONSERJE -> listOf(
            KpiVisual(
                "Paquetes por recoger",
                data.paquetes.count { it.estado == EstadoPaquete.RECIBIDO },
                Icons.Filled.Email,
                AcentoAzul,
            ),
            KpiVisual(
                "Personas en el edificio",
                data.visitas.count { it.estado == EstadoAcceso.EN_EDIFICIO },
                Icons.Filled.Person,
                AcentoVerde,
            ),
            KpiVisual(
                "Entregas pendientes",
                data.reservas.count { it.estado == EstadoReserva.CONFIRMADA && it.estadoEntrega == null },
                Icons.Filled.DateRange,
                AcentoAmbar,
            ),
            KpiVisual(
                "Ítems por pedir",
                data.inventario.count { it.estadoReposicion == EstadoReposicion.POR_PEDIR },
                Icons.Filled.List,
                AcentoRosa,
            ),
            KpiVisual(
                "Solicitudes por atender",
                data.solicitudesServicio.count { it.estado != EstadoSolicitud.FINALIZADO },
                Icons.Filled.Build,
                AcentoVioleta,
            ),
            KpiVisual(
                "Reembolsos por pagar",
                data.compras.count { it.estado == EstadoCompra.POR_PAGAR },
                Icons.Filled.ShoppingCart,
                AcentoCeleste,
            ),
        )

        Rol.ADMIN -> listOf(
            KpiVisual(
                "Paquetes por recoger",
                data.paquetes.count { it.estado == EstadoPaquete.RECIBIDO },
                Icons.Filled.Email,
                AcentoAzul,
            ),
            KpiVisual(
                "Cuotas pendientes",
                data.gastos.count { it.estado == EstadoGasto.PENDIENTE },
                Icons.Filled.ShoppingCart,
                AcentoAmbar,
            ),
            KpiVisual(
                "Reservas por confirmar",
                data.reservas.count { it.estado == EstadoReserva.PENDIENTE },
                Icons.Filled.DateRange,
                AcentoVerde,
            ),
            KpiVisual(
                "Incidencias pendientes",
                data.incidencias.count { it.estado == EstadoIncidencia.PENDIENTE },
                Icons.Filled.Warning,
                AcentoRosa,
            ),
            KpiVisual(
                "Solicitudes de servicio",
                data.solicitudesServicio.count { it.estado != EstadoSolicitud.FINALIZADO },
                Icons.Filled.Build,
                AcentoVioleta,
            ),
            KpiVisual(
                "Pagos por completar",
                data.compras.count { it.estado == EstadoCompra.POR_PAGAR },
                Icons.Filled.CheckCircle,
                AcentoCeleste,
            ),
        )
    }

    val atajos: List<AppDestination> = atajosPara(sesion.rol)
    val ultimosAnuncios = data.anuncios.sortedByDescending { it.id }.take(3)
    val esPropietario = sesion.rol == Rol.PROPIETARIO
    val misInquilinos = if (esPropietario) {
        data.inquilinosVisibles(sesion)
            .filter { it.depto == sesion.depto }
            .sortedByDescending { it.id }
    } else {
        emptyList()
    }

    var mostrarFormInquilino by rememberSaveable { mutableStateOf(false) }
    var inqNombre by rememberSaveable { mutableStateOf("") }
    var inqEmail by rememberSaveable { mutableStateOf("") }
    var inqPassword by rememberSaveable { mutableStateOf("") }
    var inqTelefono by rememberSaveable { mutableStateOf("") }
    var inqWhatsapp by rememberSaveable { mutableStateOf("") }
    var inqInicio by rememberSaveable { mutableStateOf(Fechas.hoy()) }
    var inqFin by rememberSaveable { mutableStateOf(Fechas.hoyMasDias(30)) }
    var inqRecomendaciones by rememberSaveable { mutableStateOf("") }

    fun abrirInquilino() {
        inqNombre = ""
        inqEmail = ""
        inqPassword = ""
        inqTelefono = ""
        inqWhatsapp = ""
        inqInicio = Fechas.hoy()
        inqFin = Fechas.hoyMasDias(30)
        inqRecomendaciones = ""
        mostrarFormInquilino = true
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            ScreenHeader(
                titulo = "Panel de control",
                subtitulo = "Bienvenido/a, ${sesion.nombre} · Rol: ${sesion.rol.label}",
            )
        }

        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .animateContentSize(),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                kpis.chunked(2).forEach { fila ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        fila.forEach { kpi ->
                            KpiCard(
                                titulo = kpi.titulo,
                                valor = kpi.valor,
                                icono = kpi.icono,
                                acento = kpi.acento,
                                modifier = Modifier.weight(1f),
                            )
                        }
                        if (fila.size == 1) Spacer(Modifier.weight(1f))
                    }
                }
            }
        }

        item {
            AppCard(modifier = Modifier.animateContentSize()) {
                Text(
                    text = "Accesos rápidos",
                    style = MaterialTheme.typography.titleMedium,
                    color = TextoPrincipal,
                    fontWeight = FontWeight.Bold,
                )
                Spacer(Modifier.height(10.dp))
                atajos.chunked(3).forEachIndexed { indiceFila, fila ->
                    if (indiceFila > 0) Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        fila.forEachIndexed { indice, destino ->
                            val acento = acentosPastel[(indiceFila * 3 + indice) % acentosPastel.size]
                            AtajoCard(
                                destino = destino,
                                acento = acento,
                                onClick = { onNavigate(destino) },
                                modifier = Modifier.weight(1f),
                            )
                        }
                        repeat(3 - fila.size) { Spacer(Modifier.weight(1f)) }
                    }
                }
            }
        }

        if (esPropietario) {
            item {
                AppCard(modifier = Modifier.animateContentSize()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(AcentoVioletaFondo),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Person,
                                contentDescription = null,
                                tint = AcentoVioleta,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Mi Inquilino",
                                style = MaterialTheme.typography.titleMedium,
                                color = TextoPrincipal,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                text = "Acceso temporal de tu departamento ${sesion.depto ?: ""}".trim(),
                                style = MaterialTheme.typography.bodySmall,
                                color = TextoSecundario,
                            )
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    if (misInquilinos.isEmpty()) {
                        EmptyState(
                            texto = "Aún no registras un inquilino temporal. Crea su acceso con fecha de inicio y fin.",
                            icono = Icons.Filled.Person,
                        )
                    } else {
                        misInquilinos.forEachIndexed { indice, inquilino ->
                            if (indice > 0) {
                                HorizontalDivider(
                                    color = Borde,
                                    modifier = Modifier.padding(vertical = 10.dp),
                                )
                            }
                            InquilinoResumen(
                                inquilino = inquilino,
                                onDesactivar = {
                                    viewModel.desactivarInquilino(inquilino.id) { ok ->
                                        Toast.makeText(
                                            context,
                                            if (ok) "Acceso del inquilino desactivado" else "No se pudo desactivar",
                                            Toast.LENGTH_SHORT,
                                        ).show()
                                    }
                                },
                            )
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    PrimaryButton(
                        texto = "＋ Registrar inquilino temporal",
                        onClick = { abrirInquilino() },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }

        item {
            AppCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = "Últimos anuncios",
                        style = MaterialTheme.typography.titleMedium,
                        color = TextoPrincipal,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f),
                    )
                    SmallSecondaryButton(
                        texto = "Ver todos",
                        onClick = { onNavigate(AppDestination.ANUNCIOS) },
                    )
                }
                if (ultimosAnuncios.isEmpty()) {
                    Spacer(Modifier.height(8.dp))
                    EmptyState("Sin anuncios por ahora.", icono = Icons.Filled.Notifications)
                } else {
                    ultimosAnuncios.forEachIndexed { indice, anuncio ->
                        if (indice > 0) {
                            HorizontalDivider(
                                color = Borde,
                                modifier = Modifier.padding(vertical = 10.dp),
                            )
                        } else {
                            Spacer(Modifier.height(8.dp))
                        }
                        Text(
                            text = anuncio.titulo,
                            style = MaterialTheme.typography.bodyLarge,
                            color = TextoPrincipal,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = anuncio.fecha,
                            style = MaterialTheme.typography.bodySmall,
                            color = TextoSecundario,
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = anuncio.texto,
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextoPrincipal,
                        )
                    }
                }
            }
        }
    }

    if (mostrarFormInquilino && esPropietario) {
        AdminFormSheet(
            titulo = "Registrar inquilino temporal",
            onDismiss = { mostrarFormInquilino = false },
        ) {
            Text(
                text = "El inquilino accede con su correo y contraseña hasta la fecha fin. Al vencer o desactivarlo, pierde el acceso.",
                style = MaterialTheme.typography.bodySmall,
                color = TextoSecundario,
            )
            Spacer(Modifier.height(10.dp))
            Text(
                text = "Departamento: ${sesion.depto ?: "—"}",
                style = MaterialTheme.typography.bodyMedium,
                color = TextoPrincipal,
                fontWeight = FontWeight.SemiBold,
            )
            Spacer(Modifier.height(12.dp))
            AppTextField(
                value = inqNombre,
                onValueChange = { inqNombre = it },
                label = "Nombre del inquilino *",
            )
            Spacer(Modifier.height(12.dp))
            AppTextField(
                value = inqEmail,
                onValueChange = { inqEmail = it },
                label = "Correo *",
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
            )
            Spacer(Modifier.height(12.dp))
            AppTextField(
                value = inqPassword,
                onValueChange = { inqPassword = it },
                label = "Contraseña temporal *",
                placeholder = "Mínimo 6 caracteres",
            )
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                AppTextField(
                    value = inqTelefono,
                    onValueChange = { inqTelefono = it },
                    label = "Teléfono",
                    modifier = Modifier.weight(1f),
                )
                AppTextField(
                    value = inqWhatsapp,
                    onValueChange = { inqWhatsapp = it },
                    label = "WhatsApp",
                    modifier = Modifier.weight(1f),
                )
            }
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                AppTextField(
                    value = inqInicio,
                    onValueChange = { inqInicio = it },
                    label = "Fecha inicio",
                    placeholder = "AAAA-MM-DD",
                    modifier = Modifier.weight(1f),
                )
                AppTextField(
                    value = inqFin,
                    onValueChange = { inqFin = it },
                    label = "Fecha fin",
                    placeholder = "AAAA-MM-DD",
                    modifier = Modifier.weight(1f),
                )
            }
            Spacer(Modifier.height(12.dp))
            AppTextField(
                value = inqRecomendaciones,
                onValueChange = { inqRecomendaciones = it },
                label = "Recomendaciones para Conserjería",
                singleLine = false,
                minLines = 2,
            )
            Spacer(Modifier.height(16.dp))
            PrimaryButton(
                texto = "Crear cuenta temporal",
                onClick = {
                    val inquilino = Inquilino(
                        id = 0L,
                        depto = sesion.depto.orEmpty(),
                        nombre = inqNombre,
                        email = inqEmail,
                        password = inqPassword,
                        telefono = inqTelefono,
                        whatsapp = inqWhatsapp,
                        fechaInicio = inqInicio.trim(),
                        fechaFin = inqFin.trim(),
                        recomendaciones = inqRecomendaciones,
                    )
                    viewModel.crearInquilino(inquilino) { ok ->
                        if (ok) {
                            Toast.makeText(context, "Inquilino temporal creado", Toast.LENGTH_SHORT).show()
                            mostrarFormInquilino = false
                        } else {
                            Toast.makeText(
                                context,
                                "No se pudo crear. Revisa fechas, correo, contraseña (6+) o si ya existe la cuenta.",
                                Toast.LENGTH_LONG,
                            ).show()
                        }
                    }
                },
                modifier = Modifier.fillMaxWidth(),
                enabled = inqNombre.isNotBlank() && inqEmail.isNotBlank() &&
                    inqPassword.length >= 6 && Fechas.esFechaValida(inqInicio) &&
                    Fechas.esFechaValida(inqFin) && inqFin >= inqInicio,
            )
            Spacer(Modifier.height(8.dp))
        }
    }
}

private fun atajosPara(rol: Rol): List<AppDestination> {
    val rutas = when (rol) {
        Rol.ADMIN -> listOf(
            AppDestination.PAQUETES,
            AppDestination.INCIDENCIAS,
            AppDestination.MEDIDORES,
            AppDestination.PADRON,
            AppDestination.GASTOS,
            AppDestination.BITACORA,
        )

        Rol.CONSERJE -> listOf(
            AppDestination.PAQUETES,
            AppDestination.VISITAS,
            AppDestination.CHECKLIST,
            AppDestination.MEDIDORES,
            AppDestination.INVENTARIO,
            AppDestination.MANTENIMIENTOS_TECNICOS,
        )

        Rol.PROPIETARIO -> listOf(
            AppDestination.PAQUETES,
            AppDestination.VISITAS,
            AppDestination.RESERVAS,
            AppDestination.GASTOS,
            AppDestination.MEDIDORES,
            AppDestination.PLANO_COMERCIAL,
        )

        Rol.INQUILINO -> listOf(
            AppDestination.PAQUETES,
            AppDestination.VISITAS,
            AppDestination.RESERVAS,
            AppDestination.ANUNCIOS,
            AppDestination.DIRECTORIO,
            AppDestination.PLANO_COMERCIAL,
        )
    }
    return rutas.filter { rol in it.roles }
}

@Composable
private fun AtajoCard(
    destino: AppDestination,
    acento: AcentoPastel,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(acento.fondo.copy(alpha = 0.55f))
            .clickable(onClick = onClick)
            .padding(horizontal = 6.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(Color.White),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = destino.icon,
                contentDescription = null,
                tint = acento.icono,
                modifier = Modifier.size(22.dp),
            )
        }
        Spacer(Modifier.height(8.dp))
        Text(
            text = destino.label,
            style = MaterialTheme.typography.labelSmall,
            color = TextoPrincipal,
            fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun InquilinoResumen(
    inquilino: Inquilino,
    onDesactivar: () -> Unit,
) {
    val activoHoy = inquilino.activo && inquilino.vigente()
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = inquilino.nombre,
                style = MaterialTheme.typography.titleSmall,
                color = TextoPrincipal,
                fontWeight = FontWeight.SemiBold,
            )
            Text(
                text = "${inquilino.fechaInicio} → ${inquilino.fechaFin} · ${inquilino.email}",
                style = MaterialTheme.typography.bodySmall,
                color = TextoSecundario,
            )
        }
        StatusPill(
            texto = when {
                !inquilino.activo -> "Desactivado"
                activoHoy -> "Vigente"
                else -> "Vencido"
            },
            tipo = if (activoHoy) EstadoPill.OK else EstadoPill.CANCELADO,
        )
    }
    if (inquilino.telefono.isNotBlank() || inquilino.whatsapp.isNotBlank()) {
        Spacer(Modifier.height(2.dp))
        Text(
            text = listOfNotNull(
                inquilino.telefono.takeIf { it.isNotBlank() }?.let { "📞 $it" },
                inquilino.whatsapp.takeIf { it.isNotBlank() }?.let { "💬 $it" },
            ).joinToString(" · "),
            style = MaterialTheme.typography.bodySmall,
            color = TextoSecundario,
        )
    }
    if (inquilino.recomendaciones.isNotBlank()) {
        Text(
            text = "Recomendaciones: ${inquilino.recomendaciones}",
            style = MaterialTheme.typography.bodySmall,
            color = TextoSecundario,
        )
    }
    if (inquilino.activo) {
        Spacer(Modifier.height(6.dp))
        SmallSecondaryButton(
            texto = "Desactivar acceso",
            onClick = onDesactivar,
        )
    }
}
