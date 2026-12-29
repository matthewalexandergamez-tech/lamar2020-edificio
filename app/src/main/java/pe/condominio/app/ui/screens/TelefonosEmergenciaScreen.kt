package pe.condominio.app.ui.screens

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Emergency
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
import pe.condominio.app.data.model.Catalogos
import pe.condominio.app.data.model.TelefonoEmergencia
import pe.condominio.app.data.model.Usuario
import pe.condominio.app.domain.puedeGestionarTelefonosEmergencia
import pe.condominio.app.domain.telefonosEmergenciaVisibles
import pe.condominio.app.ui.CondominioViewModel
import pe.condominio.app.ui.components.AppCard
import pe.condominio.app.ui.components.AppTextField
import pe.condominio.app.ui.components.EmptyState
import pe.condominio.app.ui.components.EstadoPill
import pe.condominio.app.ui.components.FormCard
import pe.condominio.app.ui.components.PrimaryButton
import pe.condominio.app.ui.components.ScreenHeader
import pe.condominio.app.ui.components.SelectorField
import pe.condominio.app.ui.components.SmallPrimaryButton
import pe.condominio.app.ui.components.SmallSecondaryButton
import pe.condominio.app.ui.components.StatusPill
import pe.condominio.app.ui.theme.TextoPrincipal
import pe.condominio.app.ui.theme.TextoSecundario

@Composable
fun TelefonosEmergenciaScreen(data: AppData, sesion: Usuario, viewModel: CondominioViewModel) {
    val context = LocalContext.current
    val puedeGestionar = sesion.rol.puedeGestionarTelefonosEmergencia()
    val telefonos = remember(data.telefonosEmergencia) { data.telefonosEmergenciaVisibles() }

    var editingId by rememberSaveable { mutableStateOf(0L) }
    var nombre by rememberSaveable { mutableStateOf("") }
    var telefono by rememberSaveable { mutableStateOf("") }
    var categoria by rememberSaveable { mutableStateOf(Catalogos.categoriasEmergencia.first()) }
    var notas by rememberSaveable { mutableStateOf("") }

    fun limpiar() {
        editingId = 0L
        nombre = ""
        telefono = ""
        categoria = Catalogos.categoriasEmergencia.first()
        notas = ""
    }

    fun llamar(numero: String) {
        val limpio = numero.filter { it.isDigit() || it == '+' }
        if (limpio.isBlank()) {
            Toast.makeText(context, "Número no disponible", Toast.LENGTH_SHORT).show()
            return
        }
        try {
            context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:$limpio")))
        } catch (_: Exception) {
            Toast.makeText(context, "No se pudo abrir el marcador", Toast.LENGTH_SHORT).show()
        }
    }

    val categorias = remember(telefonos) {
        val presentes = telefonos.map { it.categoria.ifBlank { "Emergencia" } }.distinct()
        Catalogos.categoriasEmergencia.filter { it in presentes } +
            presentes.filter { it !in Catalogos.categoriasEmergencia }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            ScreenHeader(
                titulo = "Teléfonos de emergencia",
                icono = Icons.Rounded.Emergency,
                subtitulo = "Comisaría de Punta Hermosa, Serenazgo, Bomberos, Ambulancia/SAMU, Luz del Sur, Sedapal y contactos internos. " +
                    "Toca Llamar para abrir el marcador del teléfono.",
            )
        }

        if (puedeGestionar) {
            item {
                FormCard(if (editingId == 0L) "Agregar teléfono de emergencia" else "Editar teléfono") {
                    AppTextField(
                        value = nombre,
                        onValueChange = { nombre = it },
                        label = "Nombre / institución *",
                        placeholder = "Ej. Comisaría de Punta Hermosa",
                    )
                    Spacer(Modifier.height(12.dp))
                    AppTextField(
                        value = telefono,
                        onValueChange = { telefono = it },
                        label = "Teléfono *",
                        placeholder = "Ej. 105 o 987 654 000",
                    )
                    Spacer(Modifier.height(12.dp))
                    SelectorField(
                        label = "Categoría",
                        selected = categoria,
                        options = Catalogos.categoriasEmergencia,
                        onSelect = { categoria = it },
                    )
                    Spacer(Modifier.height(12.dp))
                    AppTextField(
                        value = notas,
                        onValueChange = { notas = it },
                        label = "Notas (opcional)",
                        placeholder = "Horario, referencia…",
                        singleLine = false,
                        minLines = 2,
                    )
                    Spacer(Modifier.height(14.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        PrimaryButton(
                            texto = if (editingId == 0L) "Agregar teléfono" else "Guardar cambios",
                            onClick = {
                                val nuevo = TelefonoEmergencia(
                                    id = editingId,
                                    nombre = nombre.trim(),
                                    telefono = telefono.trim(),
                                    categoria = categoria,
                                    notas = notas.trim(),
                                    orden = telefonos.firstOrNull { it.id == editingId }?.orden
                                        ?: ((telefonos.maxOfOrNull { it.orden } ?: 0) + 1),
                                )
                                viewModel.guardarTelefonoEmergencia(nuevo) { ok ->
                                    if (ok) {
                                        Toast.makeText(context, "Teléfono guardado", Toast.LENGTH_SHORT).show()
                                        limpiar()
                                    } else {
                                        Toast.makeText(context, "No se pudo guardar el teléfono", Toast.LENGTH_SHORT).show()
                                    }
                                }
                            },
                            enabled = nombre.isNotBlank() && telefono.isNotBlank(),
                            modifier = Modifier.weight(1f),
                        )
                        if (editingId != 0L) {
                            SmallSecondaryButton(texto = "Cancelar", onClick = { limpiar() })
                        }
                    }
                }
            }
        }

        if (telefonos.isEmpty()) {
            item {
                AppCard {
                    EmptyState(
                        "Aún no hay teléfonos de emergencia registrados.",
                        icono = Icons.Rounded.Emergency,
                    )
                }
            }
        }

        categorias.forEach { nombreCategoria ->
            val lista = telefonos.filter { it.categoria.ifBlank { "Emergencia" } == nombreCategoria }
            item(key = "cat-$nombreCategoria") {
                Text(
                    text = nombreCategoria,
                    style = MaterialTheme.typography.titleMedium,
                    color = TextoPrincipal,
                    fontWeight = FontWeight.Bold,
                )
            }
            items(lista, key = { it.id }) { item ->
                AppCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = item.nombre,
                                style = MaterialTheme.typography.titleSmall,
                                color = TextoPrincipal,
                                fontWeight = FontWeight.Bold,
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = item.telefono,
                                style = MaterialTheme.typography.bodyLarge,
                                color = TextoPrincipal,
                                fontWeight = FontWeight.SemiBold,
                            )
                            if (item.notas.isNotBlank()) {
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = item.notas,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextoSecundario,
                                )
                            }
                        }
                        StatusPill(texto = item.categoria, tipo = EstadoPill.NEUTRAL)
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        SmallPrimaryButton(
                            texto = "📞 Llamar",
                            onClick = { llamar(item.telefono) },
                            modifier = Modifier.weight(1f),
                        )
                        if (puedeGestionar) {
                            SmallSecondaryButton(
                                texto = "Editar",
                                onClick = {
                                    editingId = item.id
                                    nombre = item.nombre
                                    telefono = item.telefono
                                    categoria = item.categoria.ifBlank { Catalogos.categoriasEmergencia.first() }
                                    notas = item.notas
                                },
                            )
                            SmallSecondaryButton(
                                texto = "Eliminar",
                                onClick = {
                                    viewModel.eliminarTelefonoEmergencia(item.id) { ok ->
                                        Toast.makeText(
                                            context,
                                            if (ok) "Teléfono eliminado" else "No se pudo eliminar",
                                            Toast.LENGTH_SHORT,
                                        ).show()
                                        if (ok && editingId == item.id) limpiar()
                                    }
                                },
                            )
                        }
                    }
                }
            }
        }
    }
}
