package pe.condominio.app.ui.screens

import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import pe.condominio.app.data.model.AppData
import pe.condominio.app.data.model.EstadoPaquete
import pe.condominio.app.data.model.FotoIncidencia
import pe.condominio.app.data.model.Rol
import pe.condominio.app.data.model.Usuario
import pe.condominio.app.domain.paquetesVisibles
import pe.condominio.app.domain.puedeGestionarPaquetes
import pe.condominio.app.ui.CondominioViewModel
import pe.condominio.app.ui.components.AppCard
import pe.condominio.app.ui.components.AppTextField
import pe.condominio.app.ui.components.EmptyState
import pe.condominio.app.ui.components.FotoPickerButtons
import pe.condominio.app.ui.components.FotoThumb
import pe.condominio.app.ui.components.FormCard
import pe.condominio.app.ui.components.LightboxDialog
import pe.condominio.app.ui.components.PrimaryButton
import pe.condominio.app.ui.components.ScreenHeader
import pe.condominio.app.ui.components.SelectorField
import pe.condominio.app.ui.components.SmallPrimaryButton
import pe.condominio.app.ui.components.StatusPill
import pe.condominio.app.ui.components.rememberFotoPicker
import pe.condominio.app.ui.theme.TextoPrincipal
import pe.condominio.app.ui.theme.TextoSecundario

@Composable
fun PaquetesScreen(data: AppData, sesion: Usuario, viewModel: CondominioViewModel) {
    val context = LocalContext.current
    val puedeGestionar = sesion.rol.puedeGestionarPaquetes()
    val paquetes = data.paquetesVisibles(sesion).sortedByDescending { it.id }
    val departamentos = remember(data.departamentos) { data.departamentos.map { it.numero } }

    var depto by rememberSaveable { mutableStateOf(departamentos.firstOrNull() ?: "101") }
    var remitente by rememberSaveable { mutableStateOf("") }
    var descripcion by rememberSaveable { mutableStateOf("") }
    var foto by remember { mutableStateOf<FotoIncidencia?>(null) }
    var lightbox by remember { mutableStateOf<String?>(null) }

    val picker = rememberFotoPicker(viewModel) { nueva -> foto = nueva }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            ScreenHeader(
                titulo = "Paquetes y correspondencia",
                subtitulo = when (sesion.rol) {
                    Rol.PROPIETARIO -> "Solo ves los paquetes de tu departamento."
                    Rol.INQUILINO -> "Ves los paquetes de tu departamento."
                    else -> "Registra cada paquete con foto de etiqueta y entrégalo al residente."
                },
            )
        }

        if (puedeGestionar) {
            item {
                FormCard("Registrar paquete") {
                    SelectorField(
                        label = "Departamento",
                        selected = depto,
                        options = departamentos,
                        onSelect = { depto = it },
                    )
                    Spacer(Modifier.height(12.dp))
                    AppTextField(
                        value = remitente,
                        onValueChange = { remitente = it },
                        label = "Remitente / empresa",
                    )
                    Spacer(Modifier.height(12.dp))
                    AppTextField(
                        value = descripcion,
                        onValueChange = { descripcion = it },
                        label = "Descripción",
                    )
                    Spacer(Modifier.height(12.dp))
                    Text(
                        text = "Foto del paquete / etiqueta (opcional)",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextoSecundario,
                    )
                    Spacer(Modifier.height(6.dp))
                    FotoPickerButtons(picker)
                    if (foto != null) {
                        Spacer(Modifier.height(10.dp))
                        Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                            FotoThumb(
                                archivo = foto!!.archivo,
                                tamano = 72.dp,
                                onClick = { lightbox = foto?.archivo },
                            )
                            Spacer(Modifier.size(8.dp))
                            IconButton(onClick = { foto = null }) {
                                Icon(Icons.Filled.Close, contentDescription = "Quitar foto")
                            }
                        }
                    }
                    Spacer(Modifier.height(14.dp))
                    PrimaryButton(
                        texto = "Guardar",
                        onClick = {
                            viewModel.registrarPaquete(depto, remitente, descripcion, foto) { ok ->
                                if (ok) {
                                    remitente = ""
                                    descripcion = ""
                                    foto = null
                                    Toast.makeText(context, "Paquete registrado", Toast.LENGTH_SHORT).show()
                                } else {
                                    Toast.makeText(context, "No se pudo registrar el paquete", Toast.LENGTH_SHORT).show()
                                }
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        enabled = remitente.isNotBlank() && descripcion.isNotBlank() && !picker.procesando,
                    )
                }
            }
        }

        if (paquetes.isEmpty()) {
            item { AppCard { EmptyState("Sin paquetes.") } }
        }

        items(paquetes, key = { it.id }) { paquete ->
            AppCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Depto. ${paquete.depto}",
                            style = MaterialTheme.typography.titleMedium,
                            color = TextoPrincipal,
                            fontWeight = FontWeight.Bold,
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = paquete.remitente,
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextoPrincipal,
                            fontWeight = FontWeight.SemiBold,
                        )
                        if (paquete.descripcion.isNotBlank()) {
                            Text(
                                text = paquete.descripcion,
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextoSecundario,
                            )
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = paquete.fecha,
                            style = MaterialTheme.typography.bodySmall,
                            color = TextoSecundario,
                        )
                        Text(
                            text = "Registrado por: ${paquete.registradoPor}",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextoSecundario,
                        )
                    }
                    StatusPill(paquete.estado.label)
                }
                paquete.foto?.let { fotoPaquete ->
                    Spacer(Modifier.height(10.dp))
                    FotoThumb(
                        archivo = fotoPaquete.archivo,
                        tamano = 80.dp,
                        onClick = { lightbox = fotoPaquete.archivo },
                    )
                }
                if (puedeGestionar && paquete.estado == EstadoPaquete.RECIBIDO) {
                    Spacer(Modifier.height(10.dp))
                    SmallPrimaryButton(
                        texto = "Entregar",
                        onClick = {
                            viewModel.entregarPaquete(paquete.id) { ok ->
                                if (ok) {
                                    Toast.makeText(context, "Paquete entregado", Toast.LENGTH_SHORT).show()
                                } else {
                                    Toast.makeText(context, "No se pudo actualizar el paquete", Toast.LENGTH_SHORT).show()
                                }
                            }
                        },
                    )
                }
            }
        }
    }

    lightbox?.let { archivo ->
        LightboxDialog(archivo = archivo, onDismiss = { lightbox = null })
    }
}
