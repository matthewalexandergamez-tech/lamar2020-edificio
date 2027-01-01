package pe.condominio.app.ui.components

import android.content.Context
import android.graphics.Color as AndroidColor
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import org.osmdroid.tileprovider.MapTileProviderBasic
import org.osmdroid.tileprovider.tilesource.OnlineTileSourceBase
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.MapTileIndex
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.TilesOverlay
import pe.condominio.app.ui.theme.Borde
import pe.condominio.app.ui.theme.TextoPrincipal

private const val ESRI_BASE = "https://server.arcgisonline.com/ArcGIS/rest/services/"

/**
 * Fuente de teselas gratuita de Esri (sin API key). Esri usa el orden z/y/x,
 * por eso se arma la URL manualmente en lugar de usar XYTileSource (z/x/y).
 */
private class EsriTileSource(
    name: String,
    servicio: String,
    maxZoom: Int = 19,
) : OnlineTileSourceBase(
    name,
    0,
    maxZoom,
    256,
    "",
    arrayOf("$ESRI_BASE$servicio/MapServer/tile/"),
    "Tiles © Esri — Source: Esri, Maxar, Earthstar Geographics, and the GIS User Community",
) {
    override fun getTileURLString(pMapTileIndex: Long): String {
        val z = MapTileIndex.getZoom(pMapTileIndex)
        val y = MapTileIndex.getY(pMapTileIndex)
        val x = MapTileIndex.getX(pMapTileIndex)
        return baseUrl + z + "/" + y + "/" + x
    }
}

/** Imagen satelital Esri World Imagery (máximo zoom nativo 19). */
val TILE_SOURCE_SATELITE: OnlineTileSourceBase = EsriTileSource(
    name = "EsriWorldImagery",
    servicio = "World_Imagery",
)

private val TILE_SOURCE_CALLES: OnlineTileSourceBase = EsriTileSource(
    name = "EsriReferenceTransportation",
    servicio = "Reference/World_Transportation",
)

private val TILE_SOURCE_LUGARES: OnlineTileSourceBase = EsriTileSource(
    name = "EsriReferencePlaces",
    servicio = "Reference/World_Boundaries_and_Places",
)

/**
 * Alterna un MapView de OSMDroid entre el mapa de calles (OpenStreetMap) y
 * la capa satelital de Esri con etiquetas y vías superpuestas. Conserva el
 * centro y el zoom actuales del mapa.
 */
class CapaMapaSatelite(context: Context, private val mapView: MapView) {
    private val appContext = context.applicationContext
    private val overlaysEtiquetas: List<TilesOverlay> = listOf(
        crearOverlay(appContext, TILE_SOURCE_CALLES),
        crearOverlay(appContext, TILE_SOURCE_LUGARES),
    )
    private var satelite = false

    val esSatelite: Boolean get() = satelite

    fun setSatelite(activar: Boolean) {
        satelite = activar
        mapView.setTileSource(if (activar) TILE_SOURCE_SATELITE else TileSourceFactory.MAPNIK)
        overlaysEtiquetas.forEach { overlay ->
            if (activar) {
                if (!mapView.overlays.contains(overlay)) mapView.overlays.add(0, overlay)
            } else {
                mapView.overlays.remove(overlay)
            }
        }
        mapView.invalidate()
    }

    fun alternar(): Boolean {
        setSatelite(!satelite)
        return satelite
    }

    fun liberar() {
        overlaysEtiquetas.forEach { overlay ->
            mapView.overlays.remove(overlay)
            overlay.onDetach(mapView)
        }
    }

    private companion object {
        fun crearOverlay(context: Context, source: OnlineTileSourceBase): TilesOverlay {
            val provider = MapTileProviderBasic(context, source)
            return TilesOverlay(provider, context).apply {
                loadingBackgroundColor = AndroidColor.TRANSPARENT
                loadingLineColor = AndroidColor.TRANSPARENT
            }
        }
    }
}

/** Chip flotante para alternar entre la capa satelital y el mapa de calles. */
@Composable
fun BotonCapaMapa(
    satelite: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .shadow(3.dp, RoundedCornerShape(50))
            .clip(RoundedCornerShape(50))
            .background(Color.White.copy(alpha = 0.95f))
            .border(1.dp, Borde, RoundedCornerShape(50))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = if (satelite) "🗺️ Mapa" else "🛰️ Satélite",
            style = MaterialTheme.typography.labelMedium,
            color = TextoPrincipal,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
        )
    }
}
