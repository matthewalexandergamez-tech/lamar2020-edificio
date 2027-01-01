package pe.condominio.app.ui.components

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.MotionEvent
import android.view.ViewGroup
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import org.osmdroid.config.Configuration
import org.osmdroid.events.MapListener
import org.osmdroid.events.ScrollEvent
import org.osmdroid.events.ZoomEvent
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.CustomZoomButtonsController
import org.osmdroid.views.MapView
import pe.condominio.app.data.model.Catalogos
import pe.condominio.app.ui.theme.Borde
import pe.condominio.app.ui.theme.Primario
import pe.condominio.app.ui.theme.TextoPrincipal
import pe.condominio.app.ui.theme.TextoSecundario
import java.util.Locale

private const val USER_AGENT_SELECTOR = "LaMar2020Edificio/1.0"

/**
 * Crea el MapView del selector de ubicación con gestos táctiles fluidos.
 * El mapa se centra en las coordenadas recibidas (o en La Mar 2020 si son nulas).
 */
private fun crearMapViewUbicacion(context: Context, lat: Double, lng: Double): MapView {
    Configuration.getInstance().apply {
        load(
            context.applicationContext,
            android.preference.PreferenceManager.getDefaultSharedPreferences(context.applicationContext),
        )
        userAgentValue = USER_AGENT_SELECTOR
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
        controller.setZoom(17.0)
        controller.setCenter(GeoPoint(lat, lng))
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
 * Selector interactivo de ubicación: mapa OSMDroid con un pin fijo en el centro.
 * Al arrastrar el mapa, las coordenadas del centro se muestran en tiempo real y
 * se confirman con "Aceptar ubicación".
 */
@Composable
fun UbicacionPickerDialog(
    latInicial: Double?,
    lngInicial: Double?,
    onDismiss: () -> Unit,
    onAceptar: (latitud: Double, longitud: Double) -> Unit,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val lat0 = latInicial ?: Catalogos.EDIFICIO_LAT
    val lng0 = lngInicial ?: Catalogos.EDIFICIO_LNG

    val seleccion = remember { mutableStateOf(GeoPoint(lat0, lng0)) }
    val mapView = remember { crearMapViewUbicacion(context, lat0, lng0) }
    val capaSatelite = remember(mapView) { CapaMapaSatelite(context, mapView) }
    val handlerGps = remember { Handler(Looper.getMainLooper()) }
    var gpsCargando by remember { mutableStateOf(false) }
    var satelite by remember { mutableStateOf(false) }
    var activo by remember { mutableStateOf(true) }

    fun actualizarDesdeCentro() {
        val centro = mapView.mapCenter
        seleccion.value = GeoPoint(centro.latitude, centro.longitude)
    }

    fun centrarEn(lat: Double, lng: Double) {
        val punto = GeoPoint(lat, lng)
        seleccion.value = punto
        mapView.controller.setCenter(punto)
        mapView.controller.setZoom(17.0)
        mapView.invalidate()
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
            activo = false
            handlerGps.removeCallbacksAndMessages(null)
            lifecycleOwner.lifecycle.removeObserver(observer)
            capaSatelite.liberar()
            mapView.onPause()
            mapView.onDetach()
        }
    }

    DisposableEffect(mapView) {
        val listener = object : MapListener {
            override fun onScroll(event: ScrollEvent): Boolean {
                actualizarDesdeCentro()
                return false
            }

            override fun onZoom(event: ZoomEvent): Boolean {
                actualizarDesdeCentro()
                return false
            }
        }
        mapView.addMapListener(listener)
        onDispose { mapView.removeMapListener(listener) }
    }

    fun buscarUbicacion() {
        val lm = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager
        if (lm == null) {
            gpsCargando = false
            Toast.makeText(context, "La ubicación no está disponible en este dispositivo.", Toast.LENGTH_SHORT).show()
            return
        }
        val fine = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) ==
            PackageManager.PERMISSION_GRANTED
        val coarse = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) ==
            PackageManager.PERMISSION_GRANTED
        val proveedores = buildList {
            if (fine && lm.isProviderEnabled(LocationManager.GPS_PROVIDER)) add(LocationManager.GPS_PROVIDER)
            if ((fine || coarse) && lm.isProviderEnabled(LocationManager.NETWORK_PROVIDER)) {
                add(LocationManager.NETWORK_PROVIDER)
            }
        }
        val proveedor = proveedores.firstOrNull()
        if (proveedor == null) {
            gpsCargando = false
            Toast.makeText(context, "Activa la ubicación (GPS) del teléfono e inténtalo de nuevo.", Toast.LENGTH_SHORT).show()
            return
        }
        gpsCargando = true
        handlerGps.removeCallbacksAndMessages(null)
        val respaldo = Runnable {
            if (!activo || !gpsCargando) return@Runnable
            gpsCargando = false
            val ultima = proveedores
                .mapNotNull { p -> runCatching { lm.getLastKnownLocation(p) }.getOrNull() }
                .maxByOrNull { it.time }
            if (ultima != null) {
                centrarEn(ultima.latitude, ultima.longitude)
            } else {
                Toast.makeText(
                    context,
                    "No se pudo obtener la ubicación. Inténtalo cerca de una ventana.",
                    Toast.LENGTH_SHORT,
                ).show()
            }
        }
        handlerGps.postDelayed(respaldo, 12_000L)
        val listener = object : LocationListener {
            override fun onLocationChanged(location: Location) {
                if (!activo) return
                handlerGps.removeCallbacks(respaldo)
                gpsCargando = false
                centrarEn(location.latitude, location.longitude)
            }

            override fun onProviderEnabled(provider: String) = Unit

            override fun onProviderDisabled(provider: String) = Unit

            @Deprecated("Deprecated en Android")
            override fun onStatusChanged(provider: String?, status: Int, extras: Bundle?) = Unit
        }
        try {
            @Suppress("DEPRECATION")
            lm.requestSingleUpdate(proveedor, listener, Looper.getMainLooper())
        } catch (_: SecurityException) {
            handlerGps.removeCallbacks(respaldo)
            gpsCargando = false
            Toast.makeText(context, "Permiso de ubicación denegado.", Toast.LENGTH_SHORT).show()
        } catch (_: Exception) {
            handlerGps.removeCallbacks(respaldo)
            gpsCargando = false
            Toast.makeText(context, "No se pudo obtener la ubicación actual.", Toast.LENGTH_SHORT).show()
        }
    }

    val permisosUbicacion = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions(),
    ) { resultado ->
        val concedido = resultado[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            resultado[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (concedido) {
            buscarUbicacion()
        } else {
            Toast.makeText(context, "Permiso de ubicación denegado.", Toast.LENGTH_SHORT).show()
        }
    }

    fun pedirUbicacion() {
        val fine = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) ==
            PackageManager.PERMISSION_GRANTED
        val coarse = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) ==
            PackageManager.PERMISSION_GRANTED
        if (fine || coarse) {
            buscarUbicacion()
        } else {
            permisosUbicacion.launch(
                arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION,
                ),
            )
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false,
        ),
    ) {
        Surface(
            modifier = Modifier
                .fillMaxSize()
                .systemBarsPadding(),
            color = Color.White,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Elegir ubicación en el mapa",
                            style = MaterialTheme.typography.titleMedium,
                            color = TextoPrincipal,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = "Arrastra el mapa hasta ubicar el pin en el centro.",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextoSecundario,
                        )
                    }
                    IconButton(onClick = onDismiss, modifier = Modifier.size(40.dp)) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Cerrar selector de ubicación",
                            tint = TextoPrincipal,
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .clip(RoundedCornerShape(18.dp))
                        .border(1.dp, Borde, RoundedCornerShape(18.dp))
                        .background(Color(0xFFE8EFFC)),
                ) {
                    AndroidView(
                        modifier = Modifier.fillMaxSize(),
                        factory = {
                            (mapView.parent as? ViewGroup)?.removeView(mapView)
                            mapView
                        },
                        update = { map -> map.invalidate() },
                    )
                    // Pin fijo: la punta inferior coincide con el centro exacto del mapa.
                    Icon(
                        imageVector = Icons.Rounded.LocationOn,
                        contentDescription = "Pin de ubicación",
                        tint = Primario,
                        modifier = Modifier
                            .align(Alignment.Center)
                            .offset(y = (-24).dp)
                            .size(48.dp)
                            .shadow(6.dp, RoundedCornerShape(24.dp)),
                    )
                    BotonCapaMapa(
                        satelite = satelite,
                        onClick = { satelite = capaSatelite.alternar() },
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(10.dp),
                    )
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .shadow(4.dp, RoundedCornerShape(18.dp))
                        .background(Color.White, RoundedCornerShape(18.dp))
                        .border(1.dp, Borde, RoundedCornerShape(18.dp))
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(
                        text = String.format(
                            Locale.US,
                            "Lat: %.6f, Lng: %.6f",
                            seleccion.value.latitude,
                            seleccion.value.longitude,
                        ),
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextoPrincipal,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    SmallSecondaryButton(
                        texto = if (gpsCargando) "Obteniendo ubicación…" else "📍 Usar mi ubicación GPS actual",
                        onClick = { if (!gpsCargando) pedirUbicacion() },
                        modifier = Modifier.fillMaxWidth(),
                        enabled = !gpsCargando,
                    )
                    PrimaryButton(
                        texto = "Aceptar ubicación",
                        onClick = {
                            val centro = mapView.mapCenter
                            onAceptar(centro.latitude, centro.longitude)
                        },
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Spacer(Modifier.height(2.dp))
                }
            }
        }
    }
}
