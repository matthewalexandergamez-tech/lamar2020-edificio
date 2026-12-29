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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Gavel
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
import pe.condominio.app.data.model.ArticuloReglamento
import pe.condominio.app.data.model.Usuario
import pe.condominio.app.domain.puedeGestionarReglamento
import pe.condominio.app.domain.reglamentoVisible
import pe.condominio.app.ui.CondominioViewModel
import pe.condominio.app.ui.components.AppCard
import pe.condominio.app.ui.components.AppTextField
import pe.condominio.app.ui.components.EmptyState
import pe.condominio.app.ui.components.FormCard
import pe.condominio.app.ui.components.PrimaryButton
import pe.condominio.app.ui.components.ScreenHeader
import pe.condominio.app.ui.components.SmallSecondaryButton
import pe.condominio.app.ui.theme.TextoPrincipal
import pe.condominio.app.ui.theme.TextoSecundario

@Composable
fun ReglamentoScreen(data: AppData, sesion: Usuario, viewModel: CondominioViewModel) {
    val context = LocalContext.current
    val puedeGestionar = sesion.rol.puedeGestionarReglamento()
    val articulos = remember(data.reglamento) { data.reglamentoVisible() }
    val secciones = remember(articulos) { articulos.groupBy { it.seccion.ifBlank { "General" } } }

    var editingId by rememberSaveable { mutableStateOf(0L) }
    var seccion by rememberSaveable { mutableStateOf("Convivencia general") }
    var titulo by rememberSaveable { mutableStateOf("") }
    var contenido by rememberSaveable { mutableStateOf("") }

    fun limpiar() {
        editingId = 0L
        seccion = "Convivencia general"
        titulo = ""
        contenido = ""
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            ScreenHeader(
                titulo = "Reglamento y políticas de convivencia",
                icono = Icons.Rounded.Gavel,
                subtitulo = "Secciones y artículos vigentes del edificio. Solo conserjería puede agregar, editar o eliminar artículos.",
            )
        }

        if (puedeGestionar) {
            item {
                FormCard(
                    if (editingId == 0L) "Agregar artículo al reglamento" else "Editar artículo",
                ) {
                    AppTextField(
                        value = seccion,
                        onValueChange = { seccion = it },
                        label = "Sección *",
                        placeholder = "Ej. Convivencia general",
                    )
                    Spacer(Modifier.height(12.dp))
                    AppTextField(
                        value = titulo,
                        onValueChange = { titulo = it },
                        label = "Título del artículo *",
                        placeholder = "Ej. Artículo 7 · Uso de la lavandería",
                    )
                    Spacer(Modifier.height(12.dp))
                    AppTextField(
                        value = contenido,
                        onValueChange = { contenido = it },
                        label = "Contenido *",
                        singleLine = false,
                        minLines = 3,
                    )
                    Spacer(Modifier.height(14.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        PrimaryButton(
                            texto = if (editingId == 0L) "Publicar artículo" else "Guardar cambios",
                            onClick = {
                                val articulo = ArticuloReglamento(
                                    id = editingId,
                                    seccion = seccion.trim().ifBlank { "General" },
                                    titulo = titulo.trim(),
                                    contenido = contenido.trim(),
                                    orden = articulos.firstOrNull { it.id == editingId }?.orden ?: 0,
                                )
                                viewModel.guardarArticuloReglamento(articulo) { ok ->
                                    if (ok) {
                                        Toast.makeText(context, "Reglamento guardado", Toast.LENGTH_SHORT).show()
                                        limpiar()
                                    } else {
                                        Toast.makeText(context, "No se pudo guardar el artículo", Toast.LENGTH_SHORT).show()
                                    }
                                }
                            },
                            modifier = Modifier.weight(1f),
                            enabled = titulo.isNotBlank() && contenido.isNotBlank(),
                        )
                        if (editingId != 0L) {
                            SmallSecondaryButton(
                                texto = "Cancelar",
                                onClick = { limpiar() },
                            )
                        }
                    }
                }
            }
        }

        if (articulos.isEmpty()) {
            item {
                AppCard {
                    EmptyState("Aún no hay artículos registrados.", icono = Icons.Rounded.Gavel)
                }
            }
        }

        secciones.forEach { (nombreSeccion, lista) ->
            item(key = "sec-$nombreSeccion") {
                Text(
                    text = nombreSeccion,
                    style = MaterialTheme.typography.titleMedium,
                    color = TextoPrincipal,
                    fontWeight = FontWeight.Bold,
                )
            }
            items(lista, key = { it.id }) { articulo ->
                AppCard {
                    Text(
                        text = articulo.titulo,
                        style = MaterialTheme.typography.titleSmall,
                        color = TextoPrincipal,
                        fontWeight = FontWeight.Bold,
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = articulo.contenido,
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextoPrincipal,
                    )
                    if (articulo.actualizado.isNotBlank()) {
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "Actualizado: ${articulo.actualizado}",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextoSecundario,
                        )
                    }
                    if (puedeGestionar) {
                        Spacer(Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            SmallSecondaryButton(
                                texto = "Editar",
                                onClick = {
                                    editingId = articulo.id
                                    seccion = articulo.seccion
                                    titulo = articulo.titulo
                                    contenido = articulo.contenido
                                },
                            )
                            SmallSecondaryButton(
                                texto = "Eliminar",
                                onClick = {
                                    viewModel.eliminarArticuloReglamento(articulo.id) { ok ->
                                        Toast.makeText(
                                            context,
                                            if (ok) "Artículo eliminado" else "No se pudo eliminar el artículo",
                                            Toast.LENGTH_SHORT,
                                        ).show()
                                        if (ok && editingId == articulo.id) limpiar()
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
