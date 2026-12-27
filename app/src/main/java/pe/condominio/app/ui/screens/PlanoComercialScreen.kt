package pe.condominio.app.ui.screens

import android.annotation.SuppressLint
import android.content.Intent
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.webkit.JavascriptInterface
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Toast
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import org.json.JSONArray
import org.json.JSONObject
import pe.condominio.app.data.model.AppData
import pe.condominio.app.data.model.Catalogos
import pe.condominio.app.data.model.Directorio
import pe.condominio.app.data.model.TipoDirectorio
import pe.condominio.app.data.model.Usuario
import pe.condominio.app.domain.localesComerciales
import pe.condominio.app.domain.puedeGestionarLocalesComerciales
import pe.condominio.app.ui.CondominioViewModel
import pe.condominio.app.ui.components.AdminFormSheet
import pe.condominio.app.ui.components.AppCard
import pe.condominio.app.ui.components.AppTextField
import pe.condominio.app.ui.components.DetailPagerSheet
import pe.condominio.app.ui.components.DetailRow
import pe.condominio.app.ui.components.DetailSeccion
import pe.condominio.app.ui.components.DetailTitulo
import pe.condominio.app.ui.components.EmptyState
import pe.condominio.app.ui.components.PrimaryButton
import pe.condominio.app.ui.components.ScreenHeader
import pe.condominio.app.ui.components.SelectorField
import pe.condominio.app.ui.components.SmallPrimaryButton
import pe.condominio.app.ui.components.SmallSecondaryButton
import pe.condominio.app.ui.theme.TextoPrincipal
import pe.condominio.app.ui.theme.TextoSecundario
import java.util.Locale

private const val RUBRO_TODOS = "TODOS"

private fun etiquetaRubro(codigo: String): String =
    Catalogos.rubrosComerciales.firstOrNull { it.first == codigo }?.second ?: codigo.ifBlank { "Sin rubro" }

/**
 * Plano comercial interactivo de Punta Hermosa (Leaflet + OpenStreetMap sobre WebView,
 * sin API keys de pago), centrado en el edificio. Incluye chips por rubro, lista
 * sincronizada, ficha con "Cómo llegar" y edición de locales para conserjería.
 */
@SuppressLint("SetJavaScriptEnabled")
@Composable
fun PlanoComercialScreen(data: AppData, sesion: Usuario, viewModel: CondominioViewModel) {
    val context = LocalContext.current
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

    var mapaListo by remember { mutableStateOf(false) }
    var webViewRef by remember { mutableStateOf<WebView?>(null) }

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
        mostrarFormulario = true
    }

    val alTocarMapa by rememberUpdatedState<(Double, Double) -> Unit> { lat, lng ->
        latitud = String.format(Locale.US, "%.6f", lat)
        longitud = String.format(Locale.US, "%.6f", lng)
        seleccionandoMapa = false
        mostrarFormulario = true
    }
    val alTocarMarcador by rememberUpdatedState<(Long) -> Unit> { id ->
        detalleId = id
    }

    val bridge = remember {
        object {
            @JavascriptInterface
            fun onMapClick(lat: Double, lng: Double) {
                Handler(Looper.getMainLooper()).post { alTocarMapa(lat, lng) }
            }

            @JavascriptInterface
            fun onMarkerClick(id: Double) {
                Handler(Looper.getMainLooper()).post { alTocarMarcador(id.toLong()) }
            }
        }
    }

    val html = remember {
        """
        <!DOCTYPE html>
        <html>
        <head>
          <meta name="viewport" content="width=device-width, initial-scale=1.0, maximum-scale=1.0, user-scalable=no" />
          <link rel="stylesheet" href="https://unpkg.com/leaflet@1.9.4/dist/leaflet.css" />
          <script src="https://unpkg.com/leaflet@1.9.4/dist/leaflet.js"></script>
          <style>
            html, body, #map { height: 100%; margin: 0; padding: 0; background: #E9EFF7; }
            .leaflet-control-attribution { font-size: 9px; }
          </style>
        </head>
        <body>
          <div id="map"></div>
          <script>
            var EDIFICIO = [${Catalogos.EDIFICIO_LAT}, ${Catalogos.EDIFICIO_LNG}];
            var map = L.map('map', { zoomControl: true }).setView(EDIFICIO, 15);
            L.tileLayer('https://tile.openstreetmap.org/{z}/{x}/{y}.png', {
              maxZoom: 19,
              attribution: '&copy; OpenStreetMap'
            }).addTo(map);
            L.circleMarker(EDIFICIO, {
              radius: 8, color: '#1F4FD8', fillColor: '#1F4FD8', fillOpacity: 1, weight: 2
            }).addTo(map).bindPopup('${Catalogos.EDIFICIO_NOMBRE}');
            var markers = [];
            var markerById = {};
            var modoSeleccion = false;
            function setModoSeleccion(activo) {
              modoSeleccion = !!activo;
              document.getElementById('map').style.cursor = modoSeleccion ? 'crosshair' : '';
            }
            map.on('click', function (e) {
              if (modoSeleccion && window.AndroidMap) {
                window.AndroidMap.onMapClick(e.latlng.lat, e.latlng.lng);
              }
            });
            function setLocales(json) {
              markers.forEach(function (m) { map.removeLayer(m); });
              markers = [];
              markerById = {};
              var arr = [];
              try { arr = JSON.parse(json); } catch (e) { arr = []; }
              arr.forEach(function (loc) {
                var m = L.circleMarker([loc.lat, loc.lng], {
                  radius: 7, color: '#0B6E4F', fillColor: '#0E8A5F', fillOpacity: 0.95, weight: 2
                }).addTo(map);
                m.bindTooltip(loc.nombre, { direction: 'top', offset: [0, -6] });
                m.on('click', function () {
                  if (window.AndroidMap) window.AndroidMap.onMarkerClick(loc.id);
                });
                markers.push(m);
                markerById[loc.id] = m;
              });
            }
            function enfocarLocal(id) {
              var m = markerById[id];
              if (m) {
                map.setView(m.getLatLng(), 17);
                m.openTooltip();
              }
            }
          </script>
        </body>
        </html>
        """.trimIndent()
    }

    DisposableEffect(Unit) {
        onDispose {
            webViewRef?.removeJavascriptInterface("AndroidMap")
            webViewRef?.destroy()
            webViewRef = null
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Box(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
            ScreenHeader(
                titulo = "Plano comercial de Punta Hermosa",
                subtitulo = "Mapa interactivo con los locales cerca del edificio. Filtra por rubro, toca un local y usa " +
                    "«Cómo llegar (Ver ruta)».",
            )
        }

        if (seleccionandoMapa) {
            AppCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 4.dp),
            ) {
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

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 14.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            val opciones = listOf(RUBRO_TODOS to "TODOS") + Catalogos.rubrosComerciales
            opciones.forEach { (codigo, etiqueta) ->
                if (filtro == codigo) {
                    SmallPrimaryButton(texto = etiqueta, onClick = {})
                } else {
                    SmallSecondaryButton(
                        texto = etiqueta,
                        onClick = { filtro = codigo },
                    )
                }
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(260.dp)
                .padding(horizontal = 14.dp, vertical = 4.dp),
        ) {
            AndroidView(
                modifier = Modifier.fillMaxSize(),
                factory = { ctx ->
                    WebView(ctx).apply {
                        settings.javaScriptEnabled = true
                        settings.domStorageEnabled = true
                        setBackgroundColor(android.graphics.Color.TRANSPARENT)
                        webViewClient = object : WebViewClient() {
                            override fun onPageFinished(view: WebView?, url: String?) {
                                super.onPageFinished(view, url)
                                mapaListo = true
                            }
                        }
                        addJavascriptInterface(bridge, "AndroidMap")
                        loadDataWithBaseURL("https://localhost/", html, "text/html", "utf-8", null)
                        webViewRef = this
                    }
                },
                update = { webView ->
                    webViewRef = webView
                },
            )
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = "${filtrados.size} local(es) · ${etiquetaRubro(filtro)}",
                style = MaterialTheme.typography.bodySmall,
                color = TextoSecundario,
                modifier = Modifier.weight(1f),
            )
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

        LaunchedEffect(mapaListo, filtrados, seleccionandoMapa) {
            if (!mapaListo) return@LaunchedEffect
            val arr = JSONArray()
            filtrados.forEach { local ->
                val lat = local.latitud ?: return@forEach
                val lng = local.longitud ?: return@forEach
                arr.put(
                    JSONObject().apply {
                        put("id", local.id)
                        put("nombre", local.nombre)
                        put("lat", lat)
                        put("lng", lng)
                    },
                )
            }
            val json = JSONObject.quote(arr.toString())
            webViewRef?.evaluateJavascript(
                "setModoSeleccion($seleccionandoMapa); setLocales($json);",
                null,
            )
        }

        LaunchedEffect(detalleId, mapaListo) {
            val id = detalleId ?: return@LaunchedEffect
            if (!mapaListo) return@LaunchedEffect
            webViewRef?.evaluateJavascript("enfocarLocal($id);", null)
        }

        if (filtrados.isEmpty()) {
            Box(modifier = Modifier.padding(16.dp)) {
                AppCard { EmptyState("No hay locales comerciales para este rubro.") }
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 4.dp, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                items(filtrados, key = { it.id }) { local ->
                    AppCard {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Text(
                                text = local.nombre,
                                style = MaterialTheme.typography.titleSmall,
                                color = TextoPrincipal,
                                fontWeight = FontWeight.Bold,
                            )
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
                            Spacer(Modifier.height(8.dp))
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
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                AppTextField(
                    value = latitud,
                    onValueChange = { latitud = it },
                    label = "Latitud *",
                    placeholder = "-12.333500",
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.weight(1f),
                )
                AppTextField(
                    value = longitud,
                    onValueChange = { longitud = it },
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
                puedeGestionar = puedeGestionar,
                onComoLlegar = { lat, lng ->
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
                                context.startActivity(
                                    Intent(Intent.ACTION_VIEW, Uri.parse("https://google.com")),
                                )
                            } catch (_: Exception) {
                                Toast.makeText(context, "No se pudo abrir la ruta", Toast.LENGTH_SHORT).show()
                            }
                        }
                    }
                },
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

@Composable
private fun DetalleLocalComercial(
    local: Directorio,
    puedeGestionar: Boolean,
    onComoLlegar: (Double, Double) -> Unit,
    onEditar: () -> Unit,
    onEliminar: () -> Unit,
) {
    DetailTitulo(texto = local.nombre)
    Spacer(Modifier.height(8.dp))
    DetailRow("Rubro", etiquetaRubro(local.rubro))
    DetailRow("Categoría", local.categoria)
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
        texto = "Cómo llegar (Ver ruta)",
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
}
