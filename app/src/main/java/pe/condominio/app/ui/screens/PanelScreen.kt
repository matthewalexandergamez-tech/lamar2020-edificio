package pe.condominio.app.ui.screens

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.widget.Toast
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.snapping.SnapPosition
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Construction
import androidx.compose.material.icons.rounded.DateRange
import androidx.compose.material.icons.rounded.HowToReg
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.OutdoorGrill
import androidx.compose.material.icons.rounded.ReportProblem
import androidx.compose.material.icons.rounded.ShoppingCart
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.delay
import pe.condominio.app.R
import pe.condominio.app.data.model.AppData
import pe.condominio.app.ui.components.AvatarPerfil
import pe.condominio.app.data.model.EstadoAcceso
import pe.condominio.app.data.model.EstadoChecklist
import pe.condominio.app.data.model.EstadoCompra
import pe.condominio.app.data.model.EstadoDano
import pe.condominio.app.data.model.EstadoGasto
import pe.condominio.app.data.model.EstadoIncidencia
import pe.condominio.app.data.model.EstadoPaquete
import pe.condominio.app.data.model.EstadoReposicion
import pe.condominio.app.data.model.EstadoReserva
import pe.condominio.app.data.model.EstadoSolicitudReposicion
import pe.condominio.app.data.model.Inquilino
import pe.condominio.app.data.model.Rol
import pe.condominio.app.data.model.TipoCompra
import pe.condominio.app.data.model.TipoMedidor
import pe.condominio.app.data.model.Usuario
import pe.condominio.app.domain.enPeriodo
import pe.condominio.app.domain.escalaHeroTarjeta
import pe.condominio.app.domain.formatearMonto
import pe.condominio.app.domain.gastosVisibles
import pe.condominio.app.domain.incidenciasVisibles
import pe.condominio.app.domain.inquilinosVisibles
import pe.condominio.app.domain.inventarioVisible
import pe.condominio.app.domain.medidoresVisibles
import pe.condominio.app.domain.monedasLavanderiaVisibles
import pe.condominio.app.domain.paquetesVisibles
import pe.condominio.app.domain.periodoCorte
import pe.condominio.app.domain.reservasVisibles
import pe.condominio.app.domain.solicitudesReposicionVisibles
import pe.condominio.app.domain.visitasVisibles
import pe.condominio.app.domain.vigente
import pe.condominio.app.ui.CondominioViewModel
import pe.condominio.app.ui.components.AdminFormSheet
import pe.condominio.app.ui.components.AppCard
import pe.condominio.app.ui.components.AppTextField
import pe.condominio.app.ui.components.EmptyState
import pe.condominio.app.ui.components.EstadoPill
import pe.condominio.app.ui.components.PrimaryButton
import pe.condominio.app.ui.components.RoleBadge
import pe.condominio.app.ui.components.SmallSecondaryButton
import pe.condominio.app.ui.components.StatusPill
import pe.condominio.app.ui.components.glowClickable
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
import pe.condominio.app.ui.theme.Error
import pe.condominio.app.ui.theme.HeroMarinoFin
import pe.condominio.app.ui.theme.HeroMarinoInicio
import pe.condominio.app.ui.theme.HeroMarinoMedio
import pe.condominio.app.ui.theme.LuminanciaAmbar
import pe.condominio.app.ui.theme.LuminanciaCian
import pe.condominio.app.ui.theme.LuminanciaIndigo
import pe.condominio.app.ui.theme.TextoPrincipal
import pe.condominio.app.ui.theme.TextoSecundario
import pe.condominio.app.util.Fechas
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.Locale

private data class AcentoVital(
    val fondo: Color,
    val fin: Color,
    val icono: Color,
)

private val PastelAzul = AcentoVital(AcentoAzulFondo, Color(0xFFBFDBFE), AcentoAzul)
private val PastelVerde = AcentoVital(AcentoVerdeFondo, Color(0xFFBBF7D0), AcentoVerde)
private val PastelAmbar = AcentoVital(AcentoAmbarFondo, Color(0xFFFDE68A), AcentoAmbar)
private val PastelRosa = AcentoVital(AcentoRosaFondo, Color(0xFFFBCFE8), AcentoRosa)
private val PastelVioleta = AcentoVital(AcentoVioletaFondo, Color(0xFFDDD6FE), AcentoVioleta)
private val PastelCeleste = AcentoVital(AcentoCelesteFondo, Color(0xFFBAE6FD), AcentoCeleste)

private val acentosPastel = listOf(
    PastelAzul,
    PastelVerde,
    PastelAmbar,
    PastelRosa,
    PastelVioleta,
    PastelCeleste,
)

private data class VitalCardData(
    val titulo: String,
    val valor: String,
    val detalle: String,
    val icono: ImageVector,
    val acento: AcentoVital,
    val onClick: () -> Unit,
)

private data class AccionVital(
    val destino: AppDestination,
    val titulo: String,
    val badge: Int = 0,
)

@Composable
fun PanelScreen(
    data: AppData,
    sesion: Usuario,
    viewModel: CondominioViewModel,
    onNavigate: (AppDestination) -> Unit,
    onOpenMenu: () -> Unit,
) {
    val context = LocalContext.current
    val view = LocalView.current

    // El hero ocupa también la barra de estado: iconos claros sobre el azul marino.
    DisposableEffect(Unit) {
        val ventana = view.context.buscarActividad()?.window
        val controlador = ventana?.let { WindowCompat.getInsetsController(it, view) }
        controlador?.isAppearanceLightStatusBars = false
        onDispose {
            controlador?.isAppearanceLightStatusBars = true
        }
    }

    val hoy = remember { Fechas.hoy() }
    val ahora = remember { Fechas.ahora() }
    val corte = remember(hoy) { periodoCorte() }
    val privado by viewModel.privado.collectAsStateWithLifecycle()

    // Reloj local solo mientras hay una rutina activa (conserje).
    var ahoraMs by remember { mutableLongStateOf(System.currentTimeMillis()) }
    val hayTareaActiva = privado.tareas.any { it.enCurso }
    LaunchedEffect(hayTareaActiva) {
        while (hayTareaActiva) {
            ahoraMs = System.currentTimeMillis()
            delay(1000L)
        }
    }

    val esPropietario = sesion.rol == Rol.PROPIETARIO
    val misInquilinos = if (esPropietario) {
        data.inquilinosVisibles(sesion)
            .filter { it.depto == sesion.depto }
            .sortedByDescending { it.id }
    } else {
        emptyList()
    }
    val inquilinosVigentes = misInquilinos.filter { it.vigente() }
    val inquilinoVigente = inquilinosVigentes.firstOrNull()

    /* ===== Datos para las tarjetas vitales y accesos rápidos ===== */
    val paquetesPendientesEdificio = data.paquetes.count { it.estado == EstadoPaquete.RECIBIDO }
    val paquetesPendientesPropios = data.paquetesVisibles(sesion)
        .count { it.estado == EstadoPaquete.RECIBIDO }
    val visitasDentro = data.visitas.count { it.estado == EstadoAcceso.EN_EDIFICIO }
    val visitasProgramadasPropias = data.visitasVisibles(sesion)
        .count { it.estado == EstadoAcceso.PROGRAMADO }
    val reservasPendientes = data.reservas.count { it.estado == EstadoReserva.PENDIENTE }
    val reservasPropias = data.reservasVisibles(sesion)
        .count { it.estado != EstadoReserva.CANCELADA }
    val incidenciasAbiertas = data.incidencias.count { it.estado != EstadoIncidencia.RESUELTO }
    val incidenciasPropiasAbiertas = data.incidenciasVisibles(sesion)
        .count { it.estado != EstadoIncidencia.RESUELTO }
    val danosPorRevisar = data.reportesDanos.count { it.estado == EstadoDano.REPORTADO }
    val reembolsosPorPagar = data.compras.filter {
        it.estado == EstadoCompra.POR_PAGAR && it.tipo == TipoCompra.REEMBOLSO_CONSERJE
    }
    val comprasPorPagarAdmin = data.compras.count { it.estado == EstadoCompra.POR_PAGAR }
    val gastosPendientesAdmin = data.gastos.count { it.estado == EstadoGasto.PENDIENTE }
    val gastosPendientesPropios = data.gastosVisibles(sesion)
        .count { it.estado == EstadoGasto.PENDIENTE }
    val inventarioPorPedir = data.inventarioVisible(sesion)
        .count { it.estadoReposicion == EstadoReposicion.POR_PEDIR }
    val solicitudesReposicionPendientes = data.solicitudesReposicionVisibles(sesion)
        .count { it.estado == EstadoSolicitudReposicion.PENDIENTE }
    val checklistPendientes = data.checklistRegistros
        .filter { it.estado == EstadoChecklist.EN_CURSO }
        .sumOf { registro -> registro.items.count { !it.hecho } }
    val monedasCiclo = data.monedasLavanderiaVisibles(sesion)
        .enPeriodo(corte)
        .filter { !it.liquidado }
        .sumOf { it.cantidad }

    val tareaActiva = privado.tareas.firstOrNull { it.enCurso }
    val segundosRutina = tareaActiva?.let { tarea ->
        val transcurrido = tarea.inicioMs?.let { inicio ->
            ((ahoraMs - inicio) / 1000L).coerceAtLeast(0L)
        } ?: 0L
        tarea.acumuladoSeg + transcurrido
    } ?: 0L
    val alarmaProxima = privado.alarmas
        .filter { it.activa && it.disparaEl >= ahora }
        .minByOrNull { it.disparaEl }
    val alarmaValor = alarmaProxima?.let { alarma ->
        val objetivo = Fechas.parseFechaHora(alarma.disparaEl)
        if (objetivo == null) {
            "—"
        } else {
            val minutos = Duration.between(Instant.now(), objetivo).toMinutes()
            when {
                minutos <= 0L -> "Ahora"
                minutos < 60L -> "$minutos min"
                minutos < 1440L -> "${minutos / 60} h"
                else -> "${minutos / 1440} d"
            }
        }
    } ?: "—"
    val alarmaDetalle = alarmaProxima?.titulo
        ?.takeIf { it.isNotBlank() }
        ?: "Llave de paso / cisterna"
    val alarmasVigentes = privado.alarmas.count { it.activa && it.disparaEl >= ahora }
    val tareasActivas = privado.tareas.count { it.enCurso }

    val lecturasAguaPropias = data.medidoresVisibles(sesion)
        .filter { it.tipo == TipoMedidor.AGUA_DEPTO && it.depto == sesion.depto }
    val ultimoPeriodoAgua = lecturasAguaPropias.maxOfOrNull { it.periodo }
    val consumoAgua = lecturasAguaPropias
        .filter { it.periodo == ultimoPeriodoAgua }
        .sumOf { it.lecturaActual - (it.lecturaAnterior ?: it.lecturaActual) }
    val consumoAguaTexto = if (ultimoPeriodoAgua == null) {
        "—"
    } else {
        String.format(Locale.US, "%.1f", consumoAgua)
    }

    /* ===== Formulario de inquilino temporal (propietario) ===== */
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

    /* ===== Tarjetas del carrusel horizontal según el rol ===== */
    val vitales: List<VitalCardData> = when (sesion.rol) {
        Rol.CONSERJE -> listOf(
            VitalCardData(
                titulo = "Paquetes pendientes",
                valor = paquetesPendientesEdificio.toString(),
                detalle = if (paquetesPendientesEdificio == 0) "Todo entregado" else "Recibidos por entregar",
                icono = Icons.Rounded.Inventory2,
                acento = PastelAzul,
                onClick = { onNavigate(AppDestination.PAQUETES) },
            ),
            VitalCardData(
                titulo = "Personas dentro ahora",
                valor = visitasDentro.toString(),
                detalle = "En el edificio ahora",
                icono = Icons.Rounded.HowToReg,
                acento = PastelVerde,
                onClick = { onNavigate(AppDestination.VISITAS) },
            ),
            VitalCardData(
                titulo = "Próxima alarma",
                valor = alarmaValor,
                detalle = alarmaDetalle,
                icono = Icons.Rounded.NotificationsActive,
                acento = PastelAmbar,
                onClick = { onNavigate(AppDestination.MANTENIMIENTOS) },
            ),
            VitalCardData(
                titulo = "Rutina activa",
                valor = if (tareaActiva == null) "—" else formatearCronometro(segundosRutina),
                detalle = tareaActiva?.nombre ?: "Sin rutina activa",
                icono = Icons.Rounded.Timer,
                acento = PastelVioleta,
                onClick = { onNavigate(AppDestination.RUTINAS) },
            ),
            VitalCardData(
                titulo = "Monedas del ciclo",
                valor = monedasCiclo.toString(),
                detalle = "Lavandería · hasta el día 12",
                icono = Icons.Rounded.MonetizationOn,
                acento = PastelCeleste,
                onClick = { onNavigate(AppDestination.MEDIDORES) },
            ),
        )

        Rol.ADMIN -> listOf(
            VitalCardData(
                titulo = "Reembolsos por pagar",
                valor = reembolsosPorPagar.size.toString(),
                detalle = if (reembolsosPorPagar.isEmpty()) {
                    "Todo al día"
                } else {
                    "S/ ${formatearMonto(reembolsosPorPagar.sumOf { it.monto })} pendientes"
                },
                icono = Icons.Rounded.ShoppingCart,
                acento = PastelAzul,
                onClick = { onNavigate(AppDestination.COMPRAS) },
            ),
            VitalCardData(
                titulo = "Reposición inventario",
                valor = solicitudesReposicionPendientes.toString(),
                detalle = if (solicitudesReposicionPendientes == 0) {
                    "Sin solicitudes del conserje"
                } else {
                    "Solicitudes pendientes del conserje"
                },
                icono = Icons.Rounded.Construction,
                acento = PastelAmbar,
                onClick = { onNavigate(AppDestination.COMPRAS) },
            ),
            VitalCardData(
                titulo = "Reservas parrilla",
                valor = reservasPendientes.toString(),
                detalle = "Pendientes de confirmar",
                icono = Icons.Rounded.OutdoorGrill,
                acento = PastelVerde,
                onClick = { onNavigate(AppDestination.RESERVAS) },
            ),
            VitalCardData(
                titulo = "Incidencias abiertas",
                valor = incidenciasAbiertas.toString(),
                detalle = "Pendientes y en revisión",
                icono = Icons.Rounded.ReportProblem,
                acento = PastelRosa,
                onClick = { onNavigate(AppDestination.INCIDENCIAS) },
            ),
            VitalCardData(
                titulo = "Daños por revisar",
                valor = danosPorRevisar.toString(),
                detalle = "Luminarias y objetos",
                icono = Icons.Rounded.Lightbulb,
                acento = PastelAmbar,
                onClick = { onNavigate(AppDestination.DANOS) },
            ),
        )

        Rol.PROPIETARIO -> listOf(
            VitalCardData(
                titulo = "Paquetes por recoger",
                valor = paquetesPendientesPropios.toString(),
                detalle = "En conserjería",
                icono = Icons.Rounded.Inventory2,
                acento = PastelAzul,
                onClick = { onNavigate(AppDestination.PAQUETES) },
            ),
            VitalCardData(
                titulo = "Visitas programadas",
                valor = visitasProgramadasPropias.toString(),
                detalle = "Para tu departamento",
                icono = Icons.Rounded.HowToReg,
                acento = PastelVerde,
                onClick = { onNavigate(AppDestination.VISITAS) },
            ),
            VitalCardData(
                titulo = "Consumo ciclo día 12",
                valor = consumoAguaTexto,
                detalle = when {
                    ultimoPeriodoAgua == null -> "Sin lecturas de agua"
                    else -> "m³ · agua del depto"
                },
                icono = Icons.Rounded.WaterDrop,
                acento = PastelCeleste,
                onClick = { onNavigate(AppDestination.MEDIDORES) },
            ),
            VitalCardData(
                titulo = "Inquilino",
                valor = inquilinosVigentes.size.toString(),
                detalle = inquilinoVigente?.nombre ?: "Sin inquilino vigente",
                icono = Icons.Rounded.HowToReg,
                acento = PastelVioleta,
                onClick = { abrirInquilino() },
            ),
        )

        Rol.INQUILINO -> listOf(
            VitalCardData(
                titulo = "Paquetes por recoger",
                valor = paquetesPendientesPropios.toString(),
                detalle = "En conserjería",
                icono = Icons.Rounded.Inventory2,
                acento = PastelAzul,
                onClick = { onNavigate(AppDestination.PAQUETES) },
            ),
            VitalCardData(
                titulo = "Visitas programadas",
                valor = visitasProgramadasPropias.toString(),
                detalle = "Para tu departamento",
                icono = Icons.Rounded.HowToReg,
                acento = PastelVerde,
                onClick = { onNavigate(AppDestination.VISITAS) },
            ),
            VitalCardData(
                titulo = "Consumo ciclo día 12",
                valor = "—",
                detalle = "Solo propietario",
                icono = Icons.Rounded.WaterDrop,
                acento = PastelCeleste,
                onClick = { onNavigate(AppDestination.REGLAMENTO) },
            ),
            VitalCardData(
                titulo = "Parrilla / Azotea",
                valor = reservasPropias.toString(),
                detalle = "Tus reservas registradas",
                icono = Icons.Rounded.OutdoorGrill,
                acento = PastelAmbar,
                onClick = { onNavigate(AppDestination.RESERVAS) },
            ),
        )
    }

    /* ===== Accesos vitales (cuadrícula de 2 columnas) ===== */
    val acciones: List<AccionVital> = when (sesion.rol) {
        Rol.ADMIN -> listOf(
            AccionVital(AppDestination.PAQUETES, "Paquetes", paquetesPendientesEdificio),
            AccionVital(AppDestination.INCIDENCIAS, "Incidencias", incidenciasAbiertas),
            AccionVital(AppDestination.RESERVAS, "Reservas", reservasPendientes),
            AccionVital(AppDestination.DANOS, "Daños y luminarias", danosPorRevisar),
            AccionVital(AppDestination.GASTOS, "Gastos y cuotas", gastosPendientesAdmin),
            AccionVital(
                AppDestination.COMPRAS,
                "Compras y reembolsos",
                comprasPorPagarAdmin + solicitudesReposicionPendientes,
            ),
            AccionVital(AppDestination.MEDIDORES, "Medidores"),
            AccionVital(AppDestination.PADRON, "Padrón y residentes"),
        )

        Rol.CONSERJE -> listOf(
            AccionVital(AppDestination.PAQUETES, "Paquetes", paquetesPendientesEdificio),
            AccionVital(AppDestination.VISITAS, "Accesos y visitas", visitasDentro),
            AccionVital(AppDestination.CHECKLIST, "Checklist diario", checklistPendientes),
            AccionVital(AppDestination.MEDIDORES, "Medidores y lavandería", monedasCiclo),
            AccionVital(AppDestination.MANTENIMIENTOS, "Mantenimientos y alarmas", alarmasVigentes),
            AccionVital(AppDestination.RUTINAS, "Mis rutinas", tareasActivas),
            AccionVital(AppDestination.INVENTARIO, "Inventario", inventarioPorPedir),
            AccionVital(AppDestination.MANTENIMIENTOS_TECNICOS, "Mant. técnicos"),
        )

        Rol.PROPIETARIO -> listOf(
            AccionVital(AppDestination.PAQUETES, "Paquetes", paquetesPendientesPropios),
            AccionVital(AppDestination.VISITAS, "Accesos y visitas", visitasProgramadasPropias),
            AccionVital(AppDestination.RESERVAS, "Reservas", reservasPropias),
            AccionVital(AppDestination.GASTOS, "Gastos y cuotas", gastosPendientesPropios),
            AccionVital(AppDestination.MEDIDORES, "Medidores"),
            AccionVital(AppDestination.INCIDENCIAS, "Incidencias", incidenciasPropiasAbiertas),
            AccionVital(AppDestination.DIRECTORIO, "Directorio y servicios"),
            AccionVital(AppDestination.PLANO_COMERCIAL, "Plano comercial"),
        )

        Rol.INQUILINO -> listOf(
            AccionVital(AppDestination.PAQUETES, "Paquetes", paquetesPendientesPropios),
            AccionVital(AppDestination.VISITAS, "Accesos y visitas", visitasProgramadasPropias),
            AccionVital(AppDestination.RESERVAS, "Reservas", reservasPropias),
            AccionVital(AppDestination.ANUNCIOS, "Anuncios", data.anuncios.size),
            AccionVital(AppDestination.DIRECTORIO, "Directorio y servicios"),
            AccionVital(AppDestination.PLANO_COMERCIAL, "Plano comercial"),
        )
    }

    val ultimosAnuncios = data.anuncios.sortedByDescending { it.id }.take(3)

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item(key = "hero") {
            PanelHero(
                sesion = sesion,
                vitales = vitales,
                onOpenMenu = onOpenMenu,
                onOpenPerfil = { onNavigate(AppDestination.PERFIL) },
            )
        }

        item(key = "accesos") {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .padding(top = 2.dp),
            ) {
                Text(
                    text = "Accesos vitales",
                    style = MaterialTheme.typography.titleLarge,
                    color = TextoPrincipal,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = "Tus acciones más usadas, a un toque de distancia.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextoSecundario,
                )
                Spacer(Modifier.height(10.dp))
                acciones.chunked(2).forEachIndexed { indiceFila, fila ->
                    if (indiceFila > 0) Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        fila.forEachIndexed { indice, accion ->
                            val acento = acentosPastel[(indiceFila * 2 + indice) % acentosPastel.size]
                            AccionVitalCard(
                                accion = accion,
                                acento = acento,
                                onClick = { onNavigate(accion.destino) },
                                modifier = Modifier.weight(1f),
                            )
                        }
                        if (fila.size == 1) Spacer(Modifier.weight(1f))
                    }
                }
            }
        }

        if (esPropietario) {
            item(key = "inquilino") {
                AppCard(
                    modifier = Modifier
                        .padding(horizontal = 16.dp)
                        .animateContentSize(),
                ) {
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
                                imageVector = Icons.Rounded.HowToReg,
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
                            icono = Icons.Rounded.HowToReg,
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

        item(key = "anuncios") {
            AppCard(modifier = Modifier.padding(horizontal = 16.dp)) {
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
                    EmptyState("Sin anuncios por ahora.", icono = Icons.Rounded.Campaign)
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

@Composable
private fun PanelHero(
    sesion: Usuario,
    vitales: List<VitalCardData>,
    onOpenMenu: () -> Unit,
    onOpenPerfil: () -> Unit,
) {
    val saludo = remember { saludoSegunHora(LocalTime.now().hour) }
    val fecha = remember { fechaActualLarga() }
    val listState = rememberLazyListState()
    val flingBehavior = rememberSnapFlingBehavior(
        lazyListState = listState,
        snapPosition = SnapPosition.Start,
    )

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(bottomStart = 28.dp, bottomEnd = 28.dp))
            .background(
                Brush.linearGradient(
                    colors = listOf(HeroMarinoInicio, HeroMarinoMedio, HeroMarinoFin),
                ),
            )
            .statusBarsPadding(),
    ) {
        Column(
            modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 14.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Image(
                    painter = painterResource(R.drawable.logo_edificio),
                    contentDescription = "Logo de La Mar 2020",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(56.dp)
                        .shadow(6.dp, RoundedCornerShape(18.dp))
                        .clip(RoundedCornerShape(18.dp))
                        .border(
                            width = 1.5.dp,
                            color = Color.White.copy(alpha = 0.28f),
                            shape = RoundedCornerShape(18.dp),
                        ),
                )
                Spacer(Modifier.width(14.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "$saludo,",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color(0xFFBAE6FD),
                        fontWeight = FontWeight.Medium,
                    )
                    Text(
                        text = sesion.nombre,
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontSize = 22.sp,
                            lineHeight = 26.sp,
                        ),
                        color = Color.White,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Spacer(Modifier.width(8.dp))
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .clickable(onClick = onOpenPerfil),
                    contentAlignment = Alignment.Center,
                ) {
                    AvatarPerfil(
                        nombre = sesion.nombre,
                        fotoArchivo = sesion.fotoArchivo,
                        version = sesion.fotoVersion,
                        tamano = 40.dp,
                        borde = Color.White.copy(alpha = 0.5f),
                        acento = Color(0xFF7DD3FC),
                    )
                }
                Spacer(Modifier.width(6.dp))
                IconButton(
                    onClick = onOpenMenu,
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.12f)),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Menu,
                        contentDescription = "Abrir menú",
                        tint = Color.White,
                        modifier = Modifier.size(22.dp),
                    )
                }
            }

            Spacer(Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DateRange,
                        contentDescription = null,
                        tint = Color.White.copy(alpha = 0.78f),
                        modifier = Modifier.size(15.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = fecha,
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.86f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                RoleBadge(sesion.rol.label)
            }

            Spacer(Modifier.height(10.dp))

            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(Color.White.copy(alpha = 0.14f))
                    .border(
                        width = 1.dp,
                        color = Color.White.copy(alpha = 0.18f),
                        shape = RoundedCornerShape(50),
                    )
                    .padding(horizontal = 10.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(Color(0xFF4ADE80)),
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = "En línea • La Mar 2020",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                )
            }
        }

        Spacer(Modifier.height(16.dp))

        LazyRow(
            state = listState,
            flingBehavior = flingBehavior,
            modifier = Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            itemsIndexed(vitales) { indice, vital ->
                val info = listState.layoutInfo.visibleItemsInfo
                    .firstOrNull { it.index == listState.firstVisibleItemIndex }
                val fraccion = if (info != null && info.size > 0) {
                    (listState.firstVisibleItemScrollOffset.toFloat() / info.size).coerceIn(0f, 1f)
                } else {
                    0f
                }
                val escala = escalaHeroTarjeta(
                    indice = indice,
                    primerVisible = listState.firstVisibleItemIndex,
                    fraccion = fraccion,
                )
                HeroVitalCard(vital = vital, escala = escala)
            }
        }

        HeroIndicadores(
            listState = listState,
            total = vitales.size,
            modifier = Modifier
                .align(Alignment.CenterHorizontally)
                .padding(bottom = 14.dp),
        )
    }
}

private fun glowParaAcento(acento: AcentoVital): Color =
    if (acento == PastelAmbar) LuminanciaAmbar else LuminanciaCian

@Composable
private fun HeroIndicadores(
    listState: LazyListState,
    total: Int,
    modifier: Modifier = Modifier,
) {
    if (total <= 1) return
    val info = listState.layoutInfo.visibleItemsInfo
        .firstOrNull { it.index == listState.firstVisibleItemIndex }
    val fraccion = if (info != null && info.size > 0) {
        (listState.firstVisibleItemScrollOffset.toFloat() / info.size).coerceIn(0f, 1f)
    } else {
        0f
    }
    val activo = (listState.firstVisibleItemIndex + if (fraccion >= 0.5f) 1 else 0)
        .coerceIn(0, total - 1)
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        repeat(total) { indice ->
            val seleccionado = indice == activo
            val ancho by animateDpAsState(
                targetValue = if (seleccionado) 26.dp else 8.dp,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessMediumLow,
                ),
                label = "luminanceIndicadorAncho",
            )
            Box(
                modifier = Modifier
                    .width(ancho)
                    .height(8.dp)
                    .clip(RoundedCornerShape(50))
                    .then(
                        if (seleccionado) {
                            Modifier
                                .shadow(
                                    elevation = 4.dp,
                                    shape = RoundedCornerShape(50),
                                    clip = false,
                                    ambientColor = LuminanciaCian,
                                    spotColor = LuminanciaIndigo,
                                )
                                .background(
                                    Brush.horizontalGradient(
                                        listOf(LuminanciaCian, LuminanciaIndigo),
                                    ),
                                )
                        } else {
                            Modifier.background(Color.White.copy(alpha = 0.32f))
                        },
                    ),
            )
        }
    }
}

@Composable
private fun HeroVitalCard(vital: VitalCardData, escala: Float = 1f) {
    val shape = RoundedCornerShape(24.dp)
    val glowColor = glowParaAcento(vital.acento)
    Column(
        modifier = Modifier
            .width(215.dp)
            .height(152.dp)
            .graphicsLayer {
                scaleX = escala
                scaleY = escala
            }
            .shadow(
                elevation = 12.dp,
                shape = shape,
                clip = false,
                ambientColor = LuminanciaCian,
                spotColor = LuminanciaIndigo,
            )
            .clip(shape)
            .background(
                Brush.linearGradient(
                    colors = listOf(
                        Color(0xFF0B1730).copy(alpha = 0.86f),
                        Color(0xFF10325F).copy(alpha = 0.72f),
                        Color(0xFF1E3A8A).copy(alpha = 0.58f),
                    ),
                ),
            )
            .glowClickable(
                glowColor = glowColor,
                cornerRadius = 24.dp,
                onClick = vital.onClick,
            )
            .border(
                width = 1.4.dp,
                brush = Brush.linearGradient(
                    colors = listOf(
                        LuminanciaCian.copy(alpha = 0.9f),
                        LuminanciaCian.copy(alpha = 0.14f),
                        LuminanciaIndigo.copy(alpha = 0.85f),
                    ),
                ),
                shape = shape,
            )
            .padding(14.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(RoundedCornerShape(15.dp))
                    .background(
                        Brush.linearGradient(
                            colors = listOf(vital.acento.fondo, vital.acento.fin),
                        ),
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = vital.icono,
                    contentDescription = null,
                    tint = vital.acento.icono,
                    modifier = Modifier.size(22.dp),
                )
            }
            Spacer(Modifier.weight(1f))
            Icon(
                imageVector = Icons.Rounded.ChevronRight,
                contentDescription = null,
                tint = Color.White.copy(alpha = 0.68f),
                modifier = Modifier.size(20.dp),
            )
        }
        Spacer(Modifier.height(10.dp))
        Text(
            text = vital.titulo,
            style = MaterialTheme.typography.labelMedium,
            color = Color(0xFFBAE6FD).copy(alpha = 0.9f),
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = vital.valor,
            style = MaterialTheme.typography.headlineMedium.copy(
                fontSize = 30.sp,
                lineHeight = 34.sp,
            ),
            color = Color.White,
            fontWeight = FontWeight.ExtraBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            text = vital.detalle,
            style = MaterialTheme.typography.labelSmall,
            color = vital.acento.fin,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun AccionVitalCard(
    accion: AccionVital,
    acento: AcentoVital,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(20.dp)
    Column(
        modifier = modifier
            .height(112.dp)
            .shadow(3.dp, shape, clip = false)
            .clip(shape)
            .background(Color.White)
            .glowClickable(
                glowColor = glowParaAcento(acento),
                cornerRadius = 20.dp,
                onClick = onClick,
            )
            .border(1.dp, Borde.copy(alpha = 0.75f), shape)
            .padding(14.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top,
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(
                        Brush.linearGradient(
                            colors = listOf(acento.fondo, acento.fin),
                        ),
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = accion.destino.icon,
                    contentDescription = null,
                    tint = acento.icono,
                    modifier = Modifier.size(23.dp),
                )
            }
            if (accion.badge > 0) {
                val textoBadge = if (accion.badge > 99) "99+" else accion.badge.toString()
                Box(
                    modifier = Modifier
                        .defaultMinSize(minWidth = 24.dp, minHeight = 24.dp)
                        .clip(RoundedCornerShape(50))
                        .background(Error)
                        .padding(horizontal = 6.dp, vertical = 2.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = textoBadge,
                        color = Color.White,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                    )
                }
            }
        }
        Spacer(Modifier.weight(1f))
        Text(
            text = accion.titulo,
            style = MaterialTheme.typography.titleSmall.copy(lineHeight = 18.sp),
            color = TextoPrincipal,
            fontWeight = FontWeight.Bold,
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

private fun saludoSegunHora(hora: Int): String = when (hora) {
    in 5..11 -> "Buenos días"
    in 12..18 -> "Buenas tardes"
    else -> "Buenas noches"
}

private fun fechaActualLarga(): String {
    val locale = Locale.forLanguageTag("es-PE")
    val formateador = DateTimeFormatter.ofPattern("EEEE, d 'de' MMMM 'de' yyyy", locale)
    val texto = LocalDate.now().format(formateador)
    return texto.replaceFirstChar { letra ->
        if (letra.isLowerCase()) letra.titlecase(locale) else letra.toString()
    }
}

private fun formatearCronometro(segundos: Long): String {
    val total = segundos.coerceAtLeast(0L)
    val horas = total / 3600
    val minutos = (total % 3600) / 60
    val seg = total % 60
    return if (horas > 0) {
        String.format(Locale.US, "%d:%02d:%02d", horas, minutos, seg)
    } else {
        String.format(Locale.US, "%02d:%02d", minutos, seg)
    }
}

private tailrec fun Context.buscarActividad(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.buscarActividad()
    else -> null
}
