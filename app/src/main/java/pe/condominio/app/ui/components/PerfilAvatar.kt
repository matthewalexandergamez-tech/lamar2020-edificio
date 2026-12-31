package pe.condominio.app.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import pe.condominio.app.ui.theme.AzulSuave
import pe.condominio.app.ui.theme.Primario
import pe.condominio.app.util.PhotoManager

/**
 * Avatar del usuario: muestra la foto de perfil descargada en la caché local
 * (filesDir/photos) y, si no existe, cae a las iniciales con degradado.
 */
@Composable
fun AvatarPerfil(
    nombre: String,
    fotoArchivo: String?,
    version: Long = 0L,
    tamano: Dp = 48.dp,
    modifier: Modifier = Modifier,
    borde: Color? = Color.White.copy(alpha = 0.55f),
    acento: Color = Primario,
) {
    val context = LocalContext.current
    val muestra = remember(fotoArchivo, version, tamano) {
        fotoArchivo?.let {
            val maximo = (tamano.value * 3).toInt().coerceIn(128, 512)
            PhotoManager.cargarMiniatura(context, it, maximo)
        }
    }
    if (muestra != null) {
        var mod = modifier
            .size(tamano)
            .clip(CircleShape)
            .background(AzulSuave)
        if (borde != null) {
            mod = mod.border(1.5.dp, borde, CircleShape)
        }
        Image(
            bitmap = muestra.asImageBitmap(),
            contentDescription = "Foto de perfil",
            contentScale = ContentScale.Crop,
            modifier = mod,
        )
    } else {
        AvatarIniciales(texto = nombre, tamano = tamano, acento = acento, modifier = modifier)
    }
}
