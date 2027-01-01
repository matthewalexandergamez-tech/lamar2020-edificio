package pe.condominio.app.ui.screens

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.BlurMaskFilter
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.net.Uri
import android.view.MotionEvent
import android.view.ViewGroup
import android.widget.Toast
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import org.osmdroid.config.Configuration
import org.osmdroid.events.MapEventsReceiver
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.CustomZoomButtonsController
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.MapEventsOverlay
import org.osmdroid.views.overlay.Marker
import pe.condominio.app.data.model.AppData
import pe.condominio.app.data.model.Catalogos
import pe.condominio.app.data.model.Directorio
import pe.condominio.app.data.model.TipoDirectorio
import pe.condominio.app.data.model.Usuario
import pe.condominio.app.domain.distanciaAlEdificio
import pe.condominio.app.domain.formatearDistancia
import pe.condominio.app.domain.localesComerciales
import pe.condominio.app.domain.puedeGestionarLocalesComerciales
import pe.condominio.app.ui.CondominioViewModel
import pe.condominio.app.ui.components.AdminFormSheet
import pe.condominio.app.ui.components.AppCard
import pe.condominio.app.ui.components.AppTextField
import pe.condominio.app.ui.components.BotonCapaMapa
import pe.condominio.app.ui.components.CapaMapaSatelite
import pe.condominio.app.ui.components.DetailPagerSheet
import pe.condominio.app.ui.components.DetailRow
import pe.condominio.app.ui.components.DetailSeccion
import pe.condominio.app.ui.components.DetailTitulo
import pe.condominio.app.ui.components.EmptyState
import pe.condominio.app.ui.components.FotoBanner
import pe.condominio.app.ui.components.GlassFilterChip
import pe.condominio.app.ui.components.LightboxDialog
import pe.condominio.app.ui.components.PrimaryButton
import pe.condominio.app.ui.components.ScreenHeader
import pe.condominio.app.ui.components.SelectorField
import pe.condominio.app.ui.components.SmallPrimaryButton
import pe.condominio.app.ui.components.SmallSecondaryButton
import pe.condominio.app.ui.components.UbicacionPickerDialog
import pe.condominio.app.ui.theme.AzulSuave
import pe.condominio.app.ui.theme.Borde
import pe.condominio.app.ui.theme.PrimarioOscuro
import pe.condominio.app.ui.theme.TextoPrincipal
import pe.condominio.app.ui.theme.TextoSecundario
import pe.condominio.app.util.CoordenadasGoogle
import java.util.Locale

private const val RUBRO_TODOS = "TODOS"
private const val USER_AGENT_MAPA = "LaMar2020Edificio/1.0"

private fun etiquetaRubro(codigo: String): String =
    Catalogos.rubrosComerciales.firstOrNull { it.first == codigo }?.second ?: codigo.ifBlank { "Sin rubro" }

/** Color de La Mar 2020 (Azul Noche) para diferenciarlo de los rubros comerciales. */
private val colorEdificio: Int = 0xFF0F172A.toInt()

/** Color del pin según el rubro del local comercial. */
private fun colorRubro(codigo: String): Int = when (codigo) {
    "COMIDA_RESTAURANTES" -> 0xFFE8590C.toInt()
    "ABASTOS_BODEGAS" -> 0xFF0E8A5F.toInt()
    "FARMACIAS" -> 0xFFC2255C.toInt()
    "FERRETERIAS" -> 0xFF6B4FBB.toInt()
    "GAS_AGUA" -> 0xFF1971C2.toInt()
    else -> 0xFF64748B.toInt()
}

/**
 * Dibuja un marcador circular moderno con borde blanco, brillo y sombra difusa.
 * El bitmap se marca con la densidad de la pantalla para que su tamaño sea constante en dp.
 * [escala] permite destacar el marcador del edificio frente a los pines de los rubros.
 */
private fun crearPinMarcador(context: Context, colorHex: Int, escala: Float = 1f): Drawable {
    val density = context.resources.displayMetrics.density
    val diametro = (32f * escala * density).coerceAtLeast(24f)
    val margenSombra = 7f * density
    val lado = (diametro + margenSombra * 2f).toInt().coerceAtLeast(1)
    val bitmap = Bitmap.createBitmap(lado, lado, Bitmap.Config.ARGB_8888)
    bitmap.density = context.resources.displayMetrics.densityDpi
    val canvas = Canvas(bitmap)
    val cx = lado / 2f
    val cy = lado / 2f
    val radio = diametro / 2f

    // Sombra difusa debajo del marcador
    val sombra = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        this.color = 0x99000000.toInt()
        style = Paint.Style.FILL
        maskFilter = BlurMaskFilter(4.5f * density, BlurMaskFilter.Blur.NORMAL)
    }
    canvas.drawCircle(cx, cy + 1.5f * density, radio + 0.6f * density, sombra)

    // Borde blanco
    canvas.drawCircle(
        cx,
        cy,
        radio,
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.WHITE
            style = Paint.Style.FILL
        },
    )

    // Relleno de color
    val radioColor = radio - 2.5f * density
    canvas.drawCircle(
        cx,
        cy,
        radioColor,
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = colorHex
        style = Paint.Style.FILL
        },
    )

    // Brillo superior y punto blanco central
    canvas.drawCircle(
        cx - radioColor * 0.28f,
        cy - radioColor * 0.30f,
        radioColor * 0.42f,
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0x40FFFFFF
            style = Paint.Style.FILL
        },
    )
    canvas.drawCircle(
        cx,
        cy,
        radioColor * 0.30f,
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.WHITE
            style = Paint.Style.FILL
        },
    )
    return BitmapDrawable(context.resources, bitmap)
}

/** Abre la navegación GPS del teléfono; si no hay app de mapas, abre Google Maps en el navegador. */
private fun abrirRutaGps(context: Context, lat: Double, lng: Double) {
    val gmm = Intent(Intent.ACTION_VIEW, Uri.parse("google.navigation:q=$lat,$lng"))
    try {
        context.startActivity(gmm)
    } catch (_: Exception) {
        try {
            context.startActivity(
                Intent(
                    Intent.ACTION_VIEW,
                    Uri.parse("https://www.google.com/maps/dir/?api=1&destination=$lat,$lng"),
                ),
            )
        } catch (_: Exception) {
            try {
                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://google.com")))
            } catch (_: Exception) {
                Toast.makeText(context, "No se pudo abrir la ruta", Toast.LENGTH_SHORT).show()
            }
        }
    }
}

private class EstadoMapa {
    var marcadorEdificio: Marker? = null
    var overlayEventos: MapEventsOverlay? = null
    var marcadoresLocales: List<Marker> = emptyList()
    var claveLocales: String = ""
}

/** Crea la única instancia de MapView (osmdroid) con todos los ajustes de fluidez y gestos. */
private fun crearMapView(context: Context): MapView {
    Configuration.getInstance().apply {
        load(
            context.applicationContext,
            android.preference.PreferenceManager.getDefaultSharedPreferences(context.applicationContext),
        )
        userAgentValue = USER_AGENT_MAPA
        tileDownloadThreads = 6.toShort()
        tileFileSystemThreads = 4.toShort()
    }
    return MapView(context).apply {
        setTileSource(TileSourceFactory.MAPNIK)
        setMultiTouchControls(true)
        zoomController.setVisibility(CustomZoomButtonsController.Visibility.NEVER)
        setMinZoomLevel(13.0)
        setMaxZoomLevel(20.0)
        isTilesScaledToDpi = true
        controller.setZoom(16.0)
        controller.setCenter(GeoPoint(Catalogos.EDIFICIO_LAT, Catalogos.EDIFICIO_LNG))
        // Los gestos del mapa (arrastre, pellizco con 2 dedos) no deben ser interceptados
        // por el contenedor de Compose / drawer lateral.
        setOnTouchListener { view, event ->
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN,
                MotionEvent.ACTION_MOVE,
                -> view.parent?.requestDisallowInterceptTouchEvent(true)

                MotionEvent.ACTION_UP,
                MotionEvent.ACTION_CANCEL,
                -> view.parent?.requestDisallowInterceptTouchEvent(false)
            }
            false
        }
    }
}

/**
 * Plano comercial de Punta Hermosa con OpenStreetMap nativo (osmdroid, sin API keys),
 * centrado en el edificio. Incluye pines de colores por rubro, distancia desde el edificio,
 * ruta GPS, ficha del local y edición para conserjería.
 */
@Composable
fun PlanoComercialScreen(data: AppData, sesion: Usuario, viewModel: CondominioViewModel) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val puedeGestionar = sesion.rol.puedeGestionarLocalesComerciales()
    val todos = remember(data.directorio) { data.localesComerciales().sortedBy { it.nombre } }
    var filtro by rememberSaveable { mutableStateOf(RUBRO_TODOS) }
    val filtrados = remember(todos, filtro) {
        if (filtro == RUBRO_TODOS) todos else todos.filter { it.rubro == filtro }
    }

    var detalleId by remember { mutableStateOf<Long?>(null) }
    var mostrarFormulario by rememberSaveable { mutableStateOf(false) }
    var seleccionandoMapa by rememberSaveable { mutableStateOf(false) }
    var editingId by rememberSaveable { mutableStateOf(0L) }
    var nombre by rememberSaveable { mutableStateOf("") }
    var categoria by rememberSaveable { mutableStateOf(Catalogos.categoriasLocal.first()) }
    var rubroCodigo by rememberSaveable { mutableStateOf(Catalogos.rubrosComerciales.first().first) }
    var telefono by rememberSaveable { mutableStateOf("") }
    var whatsapp by rememberSaveable { mutableStateOf("") }
    var direccion by rememberSaveable { mutableStateOf("") }
    var notas by rememberSaveable { mutableStateOf("") }
    var latitud by rememberSaveable { mutableStateOf("") }
    var longitud by rememberSaveable { mutableStateOf("") }
    var coordsGoogle by rememberSaveable { mutableStateOf("") }
    var mostrarSelectorMapa by rememberSaveable { mutableStateOf(false) }
    var mapaSatelite by rememberSaveable { mutableStateOf(false) }

    val estadoMapa = remember { EstadoMapa() }
    val listState = rememberLazyListState()

    fun limpiarFormulario() {
        editingId = 0L
        nombre = ""
        categoria = Catalogos.categoriasLocal.first()
        rubroCodigo = Catalogos.rubrosComerciales.first().first
        telefono = ""
        whatsapp = ""
        direccion = ""
        notas = ""
        latitud = String.format(Locale.US, "%.6f", Catalogos.EDIFICIO_LAT)
        longitud = String.format(Locale.US, "%.6f", Catalogos.EDIFICIO_LNG)
        coordsGoogle = ""
        mostrarSelectorMapa = false
    }

    fun abrirNuevo() {
        limpiarFormulario()
        mostrarFormulario = true
    }

    fun abrirEdicion(local: Directorio) {
        editingId = local.id
        nombre = local.nombre
        categoria = local.categoria.ifBlank { Catalogos.categoriasLocal.first() }
        rubroCodigo = local.rubro.ifBlank { Catalogos.rubrosComerciales.first().first }
        telefono = local.telefono
        whatsapp = local.whatsapp
        direccion = local.direccion
        notas = local.notas
        latitud = local.latitud?.let { String.format(Locale.US, "%.6f", it) }.orEmpty()
        longitud = local.longitud?.let { String.format(Locale.US, "%.6f", it) }.orEmpty()
        coordsGoogle = ""
        mostrarSelectorMapa = false
        mostrarFormulario = true
    }

    val seleccionandoActual by rememberUpdatedState(seleccionandoMapa)
    val alTocarMapa by rememberUpdatedState<(Double, Double) -> Unit> { lat, lng ->
        latitud = String.format(Locale.US, "%.6f", lat)
        longitud = String.format(Locale.US, "%.6f", lng)
        coordsGoogle = ""
        seleccionandoMapa = false
        mostrarFormulario = true
    }

    // Una única instancia de MapView durante toda la estancia en la pantalla:
    // tocar marcadores o recomponer no recrea el mapa ni recarga las teselas.
    val mapView = remember(context) { crearMapView(context) }
    val capaSatelite = remember(context, mapView) { CapaMapaSatelite(context, mapView) }

    LaunchedEffect(mapView) {
        if (mapaSatelite) capaSatelite.setSatelite(true)
    }

    DisposableEffect(lifecycleOwner, mapView) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> mapView.onResume()
                Lifecycle.Event.ON_PAUSE -> mapView.onPause()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        if (lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) {
            mapView.onResume()
        }
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            capaSatelite.liberar()
            mapView.onPause()
            mapView.onDetach()
        }
    }

    LaunchedEffect(seleccionandoMapa) {
        if (seleccionandoMapa) {
            mapView.controller.animateTo(
                GeoPoint(Catalogos.EDIFICIO_LAT, Catalogos.EDIFICIO_LNG),
                17.0,
                450L,
            )
            listState.animateScrollToItem(2)
        }
    }

    LaunchedEffect(detalleId) {
        val id = detalleId ?: return@LaunchedEffect
        val local = todos.firstOrNull { it.id == id } ?: return@LaunchedEffect
        val lat = local.latitud ?: return@LaunchedEffect
        val lng = local.longitud ?: return@LaunchedEffect
        mapView.controller.animateTo(GeoPoint(lat, lng), 17.0, 450L)
    }

    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 8.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item {
            ScreenHeader(
                titulo = "Plano comercial de Punta Hermosa",
                icono = Icons.Rounded.Explore,
                subtitulo = "Mapa nativo con los locales cerca del edificio. Toca un pin o una tarjeta para ver " +
                    "la distancia y «Cómo llegar (GPS)».",
            )
        }

        if (seleccionandoMapa) {
            item {
                AppCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = "Toca el mapa para fijar la ubicación del local.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextoPrincipal,
                            modifier = Modifier.weight(1f),
                        )
                        SmallSecondaryButton(
                            texto = "Volver al formulario",
                            onClick = {
                                seleccionandoMapa = false
                                mostrarFormulario = true
                            },
                        )
                    }
                }
            }
        }

        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(340.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .border(1.dp, Borde, RoundedCornerShape(18.dp)),
            ) {
                AndroidView(
                    modifier = Modifier.fillMaxSize(),
                    factory = {
                        (mapView.parent as? ViewGroup)?.removeView(mapView)

                        if (estadoMapa.overlayEventos == null) {
                            val overlay = MapEventsOverlay(object : MapEventsReceiver {
                                override fun singleTapConfirmedHelper(p: GeoPoint): Boolean {
                                    if (seleccionandoActual) {
                                        alTocarMapa(p.latitude, p.longitude)
                                        return true
                                    }
                                    return false
                                }

                                override fun longPressHelper(p: GeoPoint): Boolean = false
                            })
                            mapView.overlays.add(overlay)
                            estadoMapa.overlayEventos = overlay
                        }

                        if (estadoMapa.marcadorEdificio == null) {
                            val edificio = Marker(mapView).apply {
                                position = GeoPoint(Catalogos.EDIFICIO_LAT, Catalogos.EDIFICIO_LNG)
                                setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER)
                                title = "La Mar 2020 — Aquí estás"
                                snippet = "Edificio La Mar 2020 · Punta Hermosa"
                                icon = crearPinMarcador(mapView.context, colorEdificio, escala = 1.28f)
                                setOnMarkerClickListener { marker, _ ->
                                    marker.showInfoWindow()
                                    true
                                }
                            }
                            mapView.overlays.add(edificio)
                            estadoMapa.marcadorEdificio = edificio
                        }

                        mapView
                    },
                    update = { map ->
                        val clave = filtrados.joinToString("|") {
                            "${it.id},${it.latitud},${it.longitud},${it.rubro}"
                        }
                        if (estadoMapa.claveLocales != clave) {
                            estadoMapa.claveLocales = clave
                            estadoMapa.marcadoresLocales.forEach { map.overlays.remove(it) }
                            val nuevos = filtrados.mapNotNull { local ->
                                val lat = local.latitud ?: return@mapNotNull null
                                val lng = local.longitud ?: return@mapNotNull null
                                Marker(map).apply {
                                    position = GeoPoint(lat, lng)
                                    setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER)
                                    title = local.nombre
                                    snippet = "${local.categoria} · ${etiquetaRubro(local.rubro)}"
                                    icon = crearPinMarcador(map.context, colorRubro(local.rubro))
                                    setOnMarkerClickListener { _, _ ->
                                        detalleId = local.id
                                        true
                                    }
                                }
                            }
                            estadoMapa.marcadoresLocales = nuevos
                            nuevos.forEach { map.overlays.add(it) }
                            map.invalidate()
                        }
                    },
                )

                Column(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(10.dp),
                    horizontalAlignment = Alignment.End,
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    BotonCapaMapa(
                        satelite = mapaSatelite,
                        onClick = { mapaSatelite = capaSatelite.alternar() },
                    )
                    BotonMapa(
                        texto = "+",
                        onClick = { mapView.controller.zoomIn() },
                        modifier = Modifier.size(42.dp),
                    )
                    BotonMapa(
                        texto = "−",
                        onClick = { mapView.controller.zoomOut() },
                        modifier = Modifier.size(42.dp),
                    )
                    BotonMapa(
                        texto = "Centrar",
                        onClick = {
                            mapView.controller.animateTo(
                                GeoPoint(Catalogos.EDIFICIO_LAT, Catalogos.EDIFICIO_LNG),
                                16.0,
                                450L,
                            )
                        },
                    )
                }
            }
        }

        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                val opciones = listOf(RUBRO_TODOS to "TODOS") + Catalogos.rubrosComerciales
                opciones.forEach { (codigo, etiqueta) ->
                    GlassFilterChip(
                        texto = etiqueta,
                        seleccionado = filtro == codigo,
                        onClick = { filtro = codigo },
                    )
                }
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                AnimatedContent(
                    targetState = filtro,
                    transitionSpec = {
                        (
                            fadeIn(animationSpec = tween(220)) +
                                scaleIn(initialScale = 0.96f, animationSpec = tween(220))
                            ) togetherWith (
                            fadeOut(animationSpec = tween(140)) +
                                scaleOut(targetScale = 1.02f, animationSpec = tween(140))
                            )
                    },
                    label = "planoFiltroResumen",
                    modifier = Modifier.weight(1f),
                ) { codigoFiltro ->
                    val cantidad = if (codigoFiltro == RUBRO_TODOS) {
                        todos.size
                    } else {
                        todos.count { it.rubro == codigoFiltro }
                    }
                    Text(
                        text = "$cantidad local(es) · ${etiquetaRubro(codigoFiltro)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextoSecundario,
                    )
                }
                if (puedeGestionar) {
                    SmallPrimaryButton(
                        texto = "＋ Nuevo local",
                        onClick = {
                            detalleId = null
                            abrirNuevo()
                        },
                    )
                }
            }
        }

        if (filtrados.isEmpty()) {
            item {
                AppCard {
                    EmptyState("No hay locales comerciales para este rubro.", icono = Icons.Rounded.Explore)
                }
            }
        } else {
            items(filtrados, key = { it.id }) { local ->
                val distancia = data.distanciaAlEdificio(local)
                AppCard {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(
                                text = local.nombre,
                                style = MaterialTheme.typography.titleSmall,
                                color = TextoPrincipal,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.weight(1f),
                            )
                            if (distancia != null) {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(50))
                                        .background(AzulSuave)
                                        .padding(horizontal = 10.dp, vertical = 4.dp),
                                ) {
                                    Text(
                                        text = "A ${formatearDistancia(distancia)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = PrimarioOscuro,
                                        fontWeight = FontWeight.SemiBold,
                                    )
                                }
                            }
                        }
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = "${local.categoria} · ${etiquetaRubro(local.rubro)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextoSecundario,
                        )
                        if (local.direccion.isNotBlank()) {
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = "📍 ${local.direccion}",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextoSecundario,
                            )
                        }
                        if (local.telefono.isNotBlank()) {
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = "📞 ${local.telefono}",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextoSecundario,
                            )
                        }
                        if (distancia != null) {
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = "Distancia desde La Mar 2020: ${formatearDistancia(distancia)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextoPrincipal,
                            )
                        }
                        Spacer(Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            SmallPrimaryButton(
                                texto = "Ver ficha",
                                onClick = { detalleId = local.id },
                                modifier = Modifier.weight(1f),
                            )
                            if (puedeGestionar) {
                                SmallSecondaryButton(
                                    texto = "Editar",
                                    onClick = {
                                        detalleId = null
                                        abrirEdicion(local)
                                    },
                                )
                            }
                        }
                        val lat = local.latitud
                        val lng = local.longitud
                        if (lat != null && lng != null) {
                            Spacer(Modifier.height(8.dp))
                            SmallSecondaryButton(
                                texto = "Cómo llegar (GPS)",
                                onClick = { abrirRutaGps(context, lat, lng) },
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }
                }
            }
        }
    }

    if (mostrarFormulario) {
        val opcionesCategoria = (Catalogos.categoriasLocal + categoria)
            .filter { it.isNotBlank() }
            .distinct()
        AdminFormSheet(
            titulo = if (editingId == 0L) "Agregar local comercial" else "Editar local comercial",
            onDismiss = {
                mostrarFormulario = false
                seleccionandoMapa = false
            },
        ) {
            AppTextField(
                value = nombre,
                onValueChange = { nombre = it },
                label = "Nombre del local *",
                placeholder = "Ej. Cevichería Puerto Azul",
            )
            Spacer(Modifier.height(12.dp))
            SelectorField(
                label = "Rubro *",
                selected = etiquetaRubro(rubroCodigo),
                options = Catalogos.rubrosComerciales.map { it.second },
                onSelect = { etiqueta ->
                    Catalogos.rubrosComerciales.firstOrNull { it.second == etiqueta }?.let {
                        rubroCodigo = it.first
                    }
                },
            )
            Spacer(Modifier.height(12.dp))
            SelectorField(
                label = "Categoría *",
                selected = categoria,
                options = opcionesCategoria,
                onSelect = { categoria = it },
            )
            Spacer(Modifier.height(12.dp))
            AppTextField(
                value = direccion,
                onValueChange = { direccion = it },
                label = "Dirección / referencia",
                placeholder = "Ej. Av. Del Mar 455, frente a la playa",
            )
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                AppTextField(
                    value = telefono,
                    onValueChange = { telefono = it },
                    label = "Teléfono",
                    placeholder = "987 654 321",
                    modifier = Modifier.weight(1f),
                )
                AppTextField(
                    value = whatsapp,
                    onValueChange = { whatsapp = it },
                    label = "WhatsApp",
                    placeholder = "51987654321",
                    modifier = Modifier.weight(1f),
                )
            }
            Spacer(Modifier.height(12.dp))
            AppTextField(
                value = notas,
                onValueChange = { notas = it },
                label = "Notas (horario, delivery…)",
                singleLine = false,
                minLines = 2,
            )
            Spacer(Modifier.height(12.dp))
            AppTextField(
                value = coordsGoogle,
                onValueChange = { valor ->
                    coordsGoogle = valor
                    CoordenadasGoogle.parsear(valor)?.let { c ->
                        latitud = CoordenadasGoogle.formatear(c.latitud)
                        longitud = CoordenadasGoogle.formatear(c.longitud)
                    }
                },
                label = "Pegar coordenadas de Google Maps",
                placeholder = "-12.333512, -76.824589 o enlace con @lat,lng",
            )
            Spacer(Modifier.height(12.dp))
            PrimaryButton(
                texto = "📍 Elegir ubicación en el mapa",
                onClick = { mostrarSelectorMapa = true },
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                AppTextField(
                    value = latitud,
                    onValueChange = { valor ->
                        val c = CoordenadasGoogle.parsear(valor)
                        if (c != null && (valor.contains(',') || valor.contains('@') ||
                                valor.contains("http") || valor.contains(' '))
                        ) {
                            latitud = CoordenadasGoogle.formatear(c.latitud)
                            longitud = CoordenadasGoogle.formatear(c.longitud)
                        } else {
                            latitud = valor
                        }
                    },
                    label = "Latitud *",
                    placeholder = "-12.333500",
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.weight(1f),
                )
                AppTextField(
                    value = longitud,
                    onValueChange = { valor ->
                        val c = CoordenadasGoogle.parsear(valor)
                        if (c != null && (valor.contains(',') || valor.contains('@') ||
                                valor.contains("http") || valor.contains(' '))
                        ) {
                            latitud = CoordenadasGoogle.formatear(c.latitud)
                            longitud = CoordenadasGoogle.formatear(c.longitud)
                        } else {
                            longitud = valor
                        }
                    },
                    label = "Longitud *",
                    placeholder = "-76.824500",
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.weight(1f),
                )
            }
            Spacer(Modifier.height(8.dp))
            SmallSecondaryButton(
                texto = "📍 Tocar el mapa para fijar ubicación",
                onClick = {
                    mostrarFormulario = false
                    seleccionandoMapa = true
                },
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(16.dp))
            PrimaryButton(
                texto = if (editingId == 0L) "Guardar local" else "Guardar cambios",
                onClick = {
                    val lat = latitud.trim().replace(',', '.').toDoubleOrNull()
                    val lng = longitud.trim().replace(',', '.').toDoubleOrNull()
                    if (lat == null || lng == null || lat !in -90.0..90.0 || lng !in -180.0..180.0) {
                        Toast.makeText(
                            context,
                            "Indica coordenadas válidas o toca el mapa para fijar la ubicación",
                            Toast.LENGTH_SHORT,
                        ).show()
                        return@PrimaryButton
                    }
                    val existente = data.directorio.firstOrNull { it.id == editingId }
                    val registro = Directorio(
                        id = editingId,
                        nombre = nombre.trim(),
                        categoria = categoria.trim().ifBlank { Catalogos.categoriasLocal.first() },
                        telefono = telefono.trim(),
                        whatsapp = whatsapp.trim(),
                        direccion = direccion.trim(),
                        notas = notas.trim(),
                        tipo = existente?.tipo ?: TipoDirectorio.LOCAL_DELIVERY,
                        activo = existente?.activo ?: true,
                        rubro = rubroCodigo,
                        latitud = lat,
                        longitud = lng,
                        foto = existente?.foto,
                    )
                    viewModel.guardarDirectorio(registro) { ok ->
                        if (ok) {
                            mostrarFormulario = false
                            Toast.makeText(context, "Local guardado en el plano", Toast.LENGTH_SHORT).show()
                        } else {
                            Toast.makeText(
                                context,
                                "No se pudo guardar. Revisa el nombre, rubro, categoría y coordenadas.",
                                Toast.LENGTH_SHORT,
                            ).show()
                        }
                    }
                },
                modifier = Modifier.fillMaxWidth(),
                enabled = nombre.isNotBlank() && categoria.isNotBlank() && rubroCodigo.isNotBlank(),
            )
            Spacer(Modifier.height(8.dp))
        }
    }

    if (mostrarSelectorMapa) {
        UbicacionPickerDialog(
            latInicial = latitud.trim().replace(',', '.').toDoubleOrNull()
                ?.takeIf { it in -90.0..90.0 },
            lngInicial = longitud.trim().replace(',', '.').toDoubleOrNull()
                ?.takeIf { it in -180.0..180.0 },
            onDismiss = { mostrarSelectorMapa = false },
            onAceptar = { lat, lng ->
                latitud = CoordenadasGoogle.formatear(lat)
                longitud = CoordenadasGoogle.formatear(lng)
                coordsGoogle = ""
                mostrarSelectorMapa = false
            },
        )
    }

    val indiceDetalle = detalleId?.let { id -> filtrados.indexOfFirst { it.id == id } } ?: -1
    if (indiceDetalle >= 0) {
        DetailPagerSheet(
            titulo = "Ficha del local",
            itemCount = filtrados.size,
            initialIndex = indiceDetalle,
            onDismiss = { detalleId = null },
        ) { indice ->
            val local = filtrados.getOrNull(indice) ?: return@DetailPagerSheet
            DetalleLocalComercial(
                local = local,
                distancia = data.distanciaAlEdificio(local),
                puedeGestionar = puedeGestionar,
                onComoLlegar = { lat, lng -> abrirRutaGps(context, lat, lng) },
                onEditar = {
                    detalleId = null
                    abrirEdicion(local)
                },
                onEliminar = {
                    viewModel.eliminarDirectorio(local.id) { ok ->
                        Toast.makeText(
                            context,
                            if (ok) "Local eliminado" else "No se pudo eliminar el local",
                            Toast.LENGTH_SHORT,
                        ).show()
                        if (ok) detalleId = null
                    }
                },
            )
        }
    }
}

/** Botón flotante blanco (zoom +, − y Centrar) sobre el mapa. */
@Composable
private fun BotonMapa(
    texto: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .shadow(3.dp, RoundedCornerShape(50))
            .clip(RoundedCornerShape(50))
            .background(Color.White)
            .border(1.dp, Borde, RoundedCornerShape(50))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 6.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = texto,
            style = MaterialTheme.typography.labelLarge,
            color = TextoPrincipal,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
        )
    }
}

@Composable
private fun DetalleLocalComercial(
    local: Directorio,
    distancia: Double?,
    puedeGestionar: Boolean,
    onComoLlegar: (Double, Double) -> Unit,
    onEditar: () -> Unit,
    onEliminar: () -> Unit,
) {
    var fotoAmpliada by remember { mutableStateOf<String?>(null) }
    local.foto?.let { f ->
        FotoBanner(
            archivo = f.archivo,
            altura = 170.dp,
            onClick = { fotoAmpliada = f.archivo },
        )
        Spacer(Modifier.height(12.dp))
    }
    DetailTitulo(texto = local.nombre)
    Spacer(Modifier.height(8.dp))
    DetailRow("Rubro", etiquetaRubro(local.rubro))
    DetailRow("Categoría", local.categoria)
    if (distancia != null) DetailRow("Distancia", "${formatearDistancia(distancia)} desde La Mar 2020")
    if (local.direccion.isNotBlank()) DetailRow("Dirección / referencia", local.direccion)
    if (local.telefono.isNotBlank()) DetailRow("Teléfono", local.telefono)
    if (local.whatsapp.isNotBlank()) DetailRow("WhatsApp", local.whatsapp)
    if (local.notas.isNotBlank()) DetailRow("Notas", local.notas)
    local.latitud?.let { lat ->
        local.longitud?.let { lng ->
            DetailRow("Coordenadas", String.format(Locale.US, "%.6f, %.6f", lat, lng))
        }
    }

    DetailSeccion("Ruta")
    val lat = local.latitud
    val lng = local.longitud
    PrimaryButton(
        texto = "Cómo llegar (GPS)",
        onClick = { if (lat != null && lng != null) onComoLlegar(lat, lng) },
        modifier = Modifier.fillMaxWidth(),
        enabled = lat != null && lng != null,
    )
    Spacer(Modifier.height(6.dp))
    Text(
        text = "Abre la navegación GPS del teléfono. Si no hay app de mapas, abre Google Maps en el navegador.",
        style = MaterialTheme.typography.bodySmall,
        color = TextoSecundario,
    )

    if (puedeGestionar) {
        DetailSeccion("Gestión del local (Conserjería)")
        SmallPrimaryButton(
            texto = "Editar local",
            onClick = onEditar,
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.height(8.dp))
        SmallSecondaryButton(
            texto = "Eliminar local",
            onClick = onEliminar,
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.height(8.dp))
    }

    fotoAmpliada?.let { archivo ->
        LightboxDialog(archivo = archivo, onDismiss = { fotoAmpliada = null })
    }
}
