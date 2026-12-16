package pe.condominio.app.ui.screens

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import pe.condominio.app.data.model.AppData
import pe.condominio.app.data.model.EstadoIncidencia
import pe.condominio.app.data.model.FotoIncidencia
import pe.condominio.app.data.model.Usuario
import pe.condominio.app.domain.puedeResolverIncidencias
import pe.condominio.app.ui.CondominioViewModel
import pe.condominio.app.ui.components.AppCard
import pe.condominio.app.ui.components.AppTextField
import pe.condominio.app.ui.components.EmptyState
import pe.condominio.app.ui.components.FormCard
import pe.condominio.app.ui.components.FotoThumb
import pe.condominio.app.ui.components.LightboxDialog
import pe.condominio.app.ui.components.PrimaryButton
import pe.condominio.app.ui.components.ScreenHeader
import pe.condominio.app.ui.components.SecondaryButton
import pe.condominio.app.ui.components.SmallPrimaryButton
import pe.condominio.app.ui.components.SmallSecondaryButton
import pe.condominio.app.ui.components.StatusPill
import pe.condominio.app.ui.theme.Primario
import pe.condominio.app.ui.theme.TextoPrincipal
import pe.condominio.app.ui.theme.TextoSecundario
import pe.condominio.app.util.PhotoManager
import java.io.File

/** -1 = la foto se está agregando a la nueva incidencia del formulario. */
private const val DESTINO_NUEVA = -1L

@Composable
fun IncidenciasScreen(data: AppData, sesion: Usuario, viewModel: CondominioViewModel) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val esAdmin = sesion.rol.puedeResolverIncidencias()

    var titulo by rememberSaveable { mutableStateOf("") }
    var ubicacion by rememberSaveable { mutableStateOf("") }
    var fotosNuevas by remember { mutableStateOf(listOf<FotoIncidencia>()) }
    var procesando by remember { mutableStateOf(false) }
    var lightbox by remember { mutableStateOf<String?>(null) }

    // Destino de la próxima cámara/galería: -1 = nueva incidencia, >0 = id de incidencia existente.
    var camaraDestino by rememberSaveable { mutableStateOf(DESTINO_NUEVA) }
    var archivoCamaraPath by rememberSaveable { mutableStateOf<String?>(null) }
    var galeriaDestino by rememberSaveable { mutableStateOf(DESTINO_NUEVA) }

    val launcherCamara = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture(),
    ) { exito ->
        val ruta = archivoCamaraPath
        val archivo = ruta?.let { File(it) }
        val destino = camaraDestino
        archivoCamaraPath = null
        camaraDestino = DESTINO_NUEVA

        if (exito && archivo != null) {
            scope.launch {
                procesando = true
                val foto = viewModel.crearFotoDesdeArchivo(archivo)
                procesando = false
                if (foto != null) {
                    if (destino == DESTINO_NUEVA) {
                        fotosNuevas = fotosNuevas + foto
                        Toast.makeText(context, "Foto agregada", Toast.LENGTH_SHORT).show()
                    } else {
                        viewModel.agregarFotoIncidencia(destino, foto) { ok ->
                            Toast.makeText(
                                context,
                                if (ok) "Foto agregada a la incidencia" else "No se pudo subir la foto",
                                Toast.LENGTH_SHORT,
                            ).show()
                        }
                    }
                } else {
                    Toast.makeText(context, "No se pudo procesar la foto", Toast.LENGTH_SHORT).show()
                }
                archivo.delete()
            }
        } else {
            archivo?.delete()
        }
    }

    val launcherGaleria = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        val destino = galeriaDestino
        galeriaDestino = DESTINO_NUEVA
        if (uri != null) {
            scope.launch {
                procesando = true
                val foto = viewModel.crearFotoDesdeUri(uri)
                procesando = false
                if (foto != null) {
                    if (destino == DESTINO_NUEVA) {
                        fotosNuevas = fotosNuevas + foto
                        Toast.makeText(context, "Foto agregada", Toast.LENGTH_SHORT).show()
                    } else {
                        viewModel.agregarFotoIncidencia(destino, foto) { ok ->
                            Toast.makeText(
                                context,
                                if (ok) "Foto agregada a la incidencia" else "No se pudo subir la foto",
                                Toast.LENGTH_SHORT,
                            ).show()
                        }
                    }
                } else {
                    Toast.makeText(context, "No se pudo procesar la foto", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    val lanzarCamara: (Long) -> Unit = { destino ->
        try {
            val archivo = PhotoManager.nuevoArchivoCamara(context)
            archivoCamaraPath = archivo.absolutePath
            camaraDestino = destino
            launcherCamara.launch(PhotoManager.uriParaArchivo(context, archivo))
        } catch (_: Exception) {
            archivoCamaraPath = null
            camaraDestino = DESTINO_NUEVA
            Toast.makeText(context, "No se pudo abrir la cámara", Toast.LENGTH_SHORT).show()
        }
    }

    val lanzarGaleria: (Long) -> Unit = { destino ->
        try {
            galeriaDestino = destino
            launcherGaleria.launch(
                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
            )
        } catch (_: Exception) {
            galeriaDestino = DESTINO_NUEVA
            Toast.makeText(context, "No se pudo abrir la galería", Toast.LENGTH_SHORT).show()
        }
    }

    val incidencias = data.incidencias.sortedByDescending { it.id }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            ScreenHeader(
                titulo = "Incidencias",
                subtitulo = "Reporta problemas con evidencia fotográfica. Las fotos se borran a los 15 días.",
            )
        }

        item {
            FormCard("Reportar incidencia") {
                AppTextField(
                    value = titulo,
                    onValueChange = { titulo = it },
                    label = "Título",
                    placeholder = "Ej. Fuga de agua en pasillo",
                )
                Spacer(Modifier.height(12.dp))
                AppTextField(
                    value = ubicacion,
                    onValueChange = { ubicacion = it },
                    label = "Ubicación / departamento",
                    placeholder = "Ej. Común, 201, estacionamiento",
                )

                Spacer(Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    SmallSecondaryButton(
                        texto = "📷 Tomar foto",
                        onClick = { lanzarCamara(DESTINO_NUEVA) },
                        modifier = Modifier.weight(1f),
                        enabled = !procesando,
                    )
                    SmallSecondaryButton(
                        texto = "🖼 Galería",
                        onClick = { lanzarGaleria(DESTINO_NUEVA) },
                        modifier = Modifier.weight(1f),
                        enabled = !procesando,
                    )
                }

                if (procesando) {
                    Spacer(Modifier.height(8.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = Primario,
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "Procesando foto…",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextoSecundario,
                        )
                    }
                }

                if (fotosNuevas.isNotEmpty()) {
                    Spacer(Modifier.height(12.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        fotosNuevas.forEach { foto ->
                            Box {
                                FotoThumb(
                                    archivo = foto.archivo,
                                    tamano = 84.dp,
                                    onClick = { lightbox = foto.archivo },
                                )
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .padding(3.dp)
                                        .size(22.dp)
                                        .clip(RoundedCornerShape(50))
                                        .background(Color(0xD916213A))
                                        .clickable {
                                            fotosNuevas = fotosNuevas.filterNot { it.archivo == foto.archivo }
                                        },
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Close,
                                        contentDescription = "Quitar foto",
                                        tint = Color.White,
                                        modifier = Modifier.size(14.dp),
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(Modifier.height(14.dp))
                PrimaryButton(
                    texto = "Reportar incidencia",
                    onClick = {
                        viewModel.reportarIncidencia(titulo, ubicacion, fotosNuevas) { ok ->
                            if (ok) {
                                titulo = ""
                                ubicacion = ""
                                fotosNuevas = emptyList()
                                Toast.makeText(context, "Incidencia registrada", Toast.LENGTH_SHORT).show()
                            } else {
                                Toast.makeText(context, "No se pudo registrar la incidencia", Toast.LENGTH_SHORT).show()
                            }
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    enabled = titulo.isNotBlank() && !procesando,
                )
            }
        }

        if (incidencias.isEmpty()) {
            item { AppCard { EmptyState("Sin incidencias reportadas.") } }
        }

        items(incidencias, key = { it.id }) { incidencia ->
            AppCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = incidencia.titulo,
                            style = MaterialTheme.typography.titleMedium,
                            color = TextoPrincipal,
                            fontWeight = FontWeight.Bold,
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = "Ubicación: ${incidencia.depto}",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextoSecundario,
                        )
                    }
                    StatusPill(incidencia.estado.label)
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "Reportada: ${incidencia.fecha}",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextoSecundario,
                )

                Spacer(Modifier.height(10.dp))
                if (incidencia.fotos.isEmpty()) {
                    Text(
                        text = "Sin fotos.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextoSecundario,
                    )
                } else {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        incidencia.fotos.forEach { foto ->
                            FotoThumb(
                                archivo = foto.archivo,
                                tamano = 64.dp,
                                onClick = { lightbox = foto.archivo },
                            )
                        }
                    }
                }

                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    SmallSecondaryButton(
                        texto = "📷 Cámara",
                        onClick = { lanzarCamara(incidencia.id) },
                        modifier = Modifier.weight(1f),
                        enabled = !procesando,
                    )
                    SmallSecondaryButton(
                        texto = "🖼 Galería",
                        onClick = { lanzarGaleria(incidencia.id) },
                        modifier = Modifier.weight(1f),
                        enabled = !procesando,
                    )
                }

                if (esAdmin && incidencia.estado == EstadoIncidencia.ABIERTA) {
                    Spacer(Modifier.height(8.dp))
                    SmallPrimaryButton(
                        texto = "Resolver incidencia",
                        onClick = {
                            viewModel.resolverIncidencia(incidencia.id) { ok ->
                                Toast.makeText(
                                    context,
                                    if (ok) "Incidencia resuelta" else "No se pudo resolver la incidencia",
                                    Toast.LENGTH_SHORT,
                                ).show()
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }

        if (esAdmin) {
            item {
                SecondaryButton(
                    texto = "🧹 Purgar ahora fotos de más de 15 días",
                    onClick = {
                        viewModel.purgarFotosAhora { quitadas ->
                            val mensaje = if (quitadas > 0) {
                                "Se eliminaron $quitadas foto(s) antigua(s)"
                            } else {
                                "No hay fotos de más de 15 días"
                            }
                            Toast.makeText(context, mensaje, Toast.LENGTH_SHORT).show()
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }

    lightbox?.let { archivo ->
        LightboxDialog(archivo = archivo, onDismiss = { lightbox = null })
    }
}
