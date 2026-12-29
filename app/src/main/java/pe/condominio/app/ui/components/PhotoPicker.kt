package pe.condominio.app.ui.components

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import pe.condominio.app.data.model.FotoIncidencia
import pe.condominio.app.ui.CondominioViewModel
import pe.condominio.app.ui.theme.TextoSecundario
import pe.condominio.app.util.PhotoManager
import java.io.File

class FotoPickerState(
    val lanzarCamara: () -> Unit,
    val lanzarGaleria: () -> Unit,
    val procesando: Boolean,
)

/**
 * Cámara/galería con compresión usando PhotoManager.
 * La foto resultante queda en filesDir/photos y se entrega con [onFoto].
 */
@Composable
fun rememberFotoPicker(
    viewModel: CondominioViewModel,
    onFoto: (FotoIncidencia) -> Unit,
): FotoPickerState {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val onFotoActual by rememberUpdatedState(onFoto)
    var archivoCamaraPath by rememberSaveable { mutableStateOf<String?>(null) }
    var procesando by remember { mutableStateOf(false) }

    val launcherCamara = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture(),
    ) { exito ->
        val ruta = archivoCamaraPath
        archivoCamaraPath = null
        val archivo = ruta?.let { File(it) }
        if (exito && archivo != null) {
            scope.launch {
                procesando = true
                val foto = viewModel.crearFotoDesdeArchivo(archivo)
                procesando = false
                archivo.delete()
                if (foto != null) {
                    onFotoActual(foto)
                    Toast.makeText(context, "Foto agregada", Toast.LENGTH_SHORT).show()
                } else {
                    Toast.makeText(context, "No se pudo procesar la foto", Toast.LENGTH_SHORT).show()
                }
            }
        } else {
            archivo?.delete()
        }
    }

    val launcherGaleria = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        if (uri != null) {
            scope.launch {
                procesando = true
                val foto = viewModel.crearFotoDesdeUri(uri)
                procesando = false
                if (foto != null) {
                    onFotoActual(foto)
                    Toast.makeText(context, "Foto agregada", Toast.LENGTH_SHORT).show()
                } else {
                    Toast.makeText(context, "No se pudo procesar la foto", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    val lanzarCamara = {
        try {
            val archivo = PhotoManager.nuevoArchivoCamara(context)
            archivoCamaraPath = archivo.absolutePath
            launcherCamara.launch(PhotoManager.uriParaArchivo(context, archivo))
        } catch (_: Exception) {
            archivoCamaraPath = null
            Toast.makeText(context, "No se pudo abrir la cámara", Toast.LENGTH_SHORT).show()
        }
    }

    val lanzarGaleria = {
        try {
            launcherGaleria.launch(
                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
            )
        } catch (_: Exception) {
            Toast.makeText(context, "No se pudo abrir la galería", Toast.LENGTH_SHORT).show()
        }
    }

    return FotoPickerState(
        lanzarCamara = lanzarCamara,
        lanzarGaleria = lanzarGaleria,
        procesando = procesando,
    )
}

@Composable
fun FotoPickerButtons(picker: FotoPickerState) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        SmallSecondaryButton(
            texto = "📷 Tomar foto",
            onClick = picker.lanzarCamara,
            modifier = Modifier.weight(1f),
            enabled = !picker.procesando,
        )
        SmallSecondaryButton(
            texto = "🖼 Galería",
            onClick = picker.lanzarGaleria,
            modifier = Modifier.weight(1f),
            enabled = !picker.procesando,
        )
    }
    if (picker.procesando) {
        Text(
            text = "Procesando foto…",
            color = TextoSecundario,
            style = androidx.compose.material3.MaterialTheme.typography.bodySmall,
            modifier = Modifier.padding(top = 6.dp),
        )
    }
}

@Composable
fun FotosConQuitar(
    fotos: List<FotoIncidencia>,
    onQuitar: (FotoIncidencia) -> Unit,
    onAbrir: (String) -> Unit,
    modifier: Modifier = Modifier,
    tamano: Dp = 76.dp,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        fotos.forEach { foto ->
            Box {
                FotoThumb(
                    archivo = foto.archivo,
                    tamano = tamano,
                    onClick = { onAbrir(foto.archivo) },
                )
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(3.dp)
                        .size(22.dp)
                        .clip(RoundedCornerShape(50))
                        .background(Color(0xD916213A))
                        .clickable { onQuitar(foto) },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Quitar foto",
                        tint = Color.White,
                        modifier = Modifier.size(14.dp),
                    )
                }
            }
        }
    }
}
