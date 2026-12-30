package pe.condominio.app.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import pe.condominio.app.ui.theme.AzulSuave
import pe.condominio.app.ui.theme.Borde
import pe.condominio.app.ui.theme.TextoSecundario
import pe.condominio.app.util.PhotoManager

@Composable
fun FotoThumb(
    archivo: String,
    modifier: Modifier = Modifier,
    tamano: Dp = 56.dp,
    onClick: () -> Unit = {},
) {
    val context = LocalContext.current
    val bitmap = remember(archivo) { PhotoManager.cargarMiniatura(context, archivo) }
    val shape = RoundedCornerShape(10.dp)

    Box(
        modifier = modifier
            .size(tamano)
            .clip(shape)
            .background(AzulSuave)
            .border(1.dp, Borde, shape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        if (bitmap != null) {
            Image(
                bitmap = bitmap.asImageBitmap(),
                contentDescription = "Foto de incidencia",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            Icon(
                imageVector = Icons.Rounded.Warning,
                contentDescription = "Foto no disponible",
                tint = TextoSecundario,
            )
        }
    }
}

/** Foto real de tarjeta: ancho completo, 120.dp de alto y esquinas de 14.dp. */
@Composable
fun FotoBanner(
    archivo: String,
    modifier: Modifier = Modifier,
    altura: Dp = 120.dp,
    onClick: () -> Unit = {},
) {
    val context = LocalContext.current
    val bitmap = remember(archivo) { PhotoManager.cargarMiniatura(context, archivo) }
    val shape = RoundedCornerShape(14.dp)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(altura)
            .clip(shape)
            .background(AzulSuave)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        if (bitmap != null) {
            Image(
                bitmap = bitmap.asImageBitmap(),
                contentDescription = "Foto del registro",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            Icon(
                imageVector = Icons.Rounded.Warning,
                contentDescription = "Foto no disponible",
                tint = TextoSecundario,
            )
        }
    }
}

@Composable
fun LightboxDialog(archivo: String, onDismiss: () -> Unit) {
    val context = LocalContext.current
    val bitmap = remember(archivo) { PhotoManager.cargarCompleta(context, archivo) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false,
        ),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xE6050F28))
                .clickable(onClick = onDismiss)
                .padding(20.dp),
            contentAlignment = Alignment.Center,
        ) {
            if (bitmap != null) {
                Image(
                    bitmap = bitmap.asImageBitmap(),
                    contentDescription = "Foto ampliada",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxSize(),
                )
            } else {
                Text(
                    text = "La foto ya no está disponible.",
                    color = Color.White,
                    style = MaterialTheme.typography.bodyLarge,
                )
            }
            IconButton(
                onClick = onDismiss,
                modifier = Modifier.align(Alignment.TopEnd),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = "Cerrar",
                    tint = Color.White,
                )
            }
        }
    }
}
