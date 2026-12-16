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
import androidx.compose.foundation.text.KeyboardOptions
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import pe.condominio.app.data.model.AppData
import pe.condominio.app.data.model.CategoriaInventario
import pe.condominio.app.data.model.EstadoFisico
import pe.condominio.app.data.model.EstadoReposicion
import pe.condominio.app.data.model.FotoIncidencia
import pe.condominio.app.data.model.InventarioItem
import pe.condominio.app.data.model.Usuario
import pe.condominio.app.domain.puedeGestionarInventario
import pe.condominio.app.ui.CondominioViewModel
import pe.condominio.app.ui.components.AppCard
import pe.condominio.app.ui.components.AppTextField
import pe.condominio.app.ui.components.EmptyState
import pe.condominio.app.ui.components.EstadoPill
import pe.condominio.app.ui.components.FotoPickerButtons
import pe.condominio.app.ui.components.FotoThumb
import pe.condominio.app.ui.components.FormCard
import pe.condominio.app.ui.components.LightboxDialog
import pe.condominio.app.ui.components.PrimaryButton
import pe.condominio.app.ui.components.ScreenHeader
import pe.condominio.app.ui.components.SelectorField
import pe.condominio.app.ui.components.SmallPrimaryButton
import pe.condominio.app.ui.components.SmallSecondaryButton
import pe.condominio.app.ui.components.StatusPill
import pe.condominio.app.ui.components.rememberFotoPicker
import pe.condominio.app.ui.theme.TextoPrincipal
import pe.condominio.app.ui.theme.TextoSecundario

@Composable
fun InventarioScreen(data: AppData, sesion: Usuario, viewModel: CondominioViewModel) {
    val context = LocalContext.current
    if (!sesion.rol.puedeGestionarInventario()) {
        AppCard(modifier = Modifier.fillMaxWidth()) { EmptyState("Solo conserjería y administración.") }
        return
    }

    var soloPorPedir by rememberSaveable { mutableStateOf(false) }
    var editandoId by remember { mutableStateOf<Long?>(null) }
    var nombre by rememberSaveable { mutableStateOf("") }
    var categoria by rememberSaveable { mutableStateOf(CategoriaInventario.HERRAMIENTAS_EQUIPOS) }
    var cantidad by rememberSaveable { mutableStateOf("1") }
    var estadoFisico by rememberSaveable { mutableStateOf(EstadoFisico.BUENO) }
    var estadoReposicion by rememberSaveable { mutableStateOf(EstadoReposicion.DISPONIBLE) }
    var notas by rememberSaveable { mutableStateOf("") }
    var foto by remember { mutableStateOf<FotoIncidencia?>(null) }
    var lightbox by remember { mutableStateOf<String?>(null) }

    val picker = rememberFotoPicker(viewModel) { nueva -> foto = nueva }

    fun limpiarFormulario() {
        editandoId = null
        nombre = ""
        categoria = CategoriaInventario.HERRAMIENTAS_EQUIPOS
        cantidad = "1"
        estadoFisico = EstadoFisico.BUENO
        estadoReposicion = EstadoReposicion.DISPONIBLE
        notas = ""
        foto = null
    }

    val items = data.inventario
        .filter { !soloPorPedir || it.estadoReposicion == EstadoReposicion.POR_PEDIR }
        .sortedWith(compareBy<InventarioItem> { it.categoria.ordinal }.thenBy { it.nombre })

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            ScreenHeader(
                titulo = "Inventario de conserjería",
                subtitulo = "Herramientas, insumos y repuestos. Controla estado físico y reposición.",
            )
        }

        item {
            FormCard(if (editandoId == null) "Agregar ítem" else "Editar ítem") {
                AppTextField(
                    value = nombre,
                    onValueChange = { nombre = it },
                    label = "Nombre del ítem",
                    placeholder = "Ej. Lejía 1 L",
                )
                Spacer(Modifier.height(12.dp))
                SelectorField(
                    label = "Categoría",
                    selected = categoria.label,
                    options = CategoriaInventario.entries.map { it.label },
                    onSelect = { elegido ->
                        categoria = CategoriaInventario.entries.firstOrNull { it.label == elegido }
                            ?: CategoriaInventario.HERRAMIENTAS_EQUIPOS
                    },
                )
                Spacer(Modifier.height(12.dp))
                AppTextField(
                    value = cantidad,
                    onValueChange = { cantidad = it },
                    label = "Cantidad",
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                )
                Spacer(Modifier.height(12.dp))
                SelectorField(
                    label = "Estado físico",
                    selected = estadoFisico.label,
                    options = EstadoFisico.entries.map { it.label },
                    onSelect = { elegido ->
                        estadoFisico = EstadoFisico.entries.firstOrNull { it.label == elegido }
                            ?: EstadoFisico.BUENO
                    },
                )
                Spacer(Modifier.height(12.dp))
                SelectorField(
                    label = "Reposición",
                    selected = estadoReposicion.label,
                    options = EstadoReposicion.entries.map { it.label },
                    onSelect = { elegido ->
                        estadoReposicion = EstadoReposicion.entries.firstOrNull { it.label == elegido }
                            ?: EstadoReposicion.DISPONIBLE
                    },
                )
                Spacer(Modifier.height(12.dp))
                AppTextField(
                    value = notas,
                    onValueChange = { notas = it },
                    label = "Notas",
                    singleLine = false,
                    minLines = 2,
                )
                Spacer(Modifier.height(12.dp))
                Text(
                    text = "Foto del ítem (opcional)",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextoSecundario,
                )
                Spacer(Modifier.height(6.dp))
                FotoPickerButtons(picker)
                if (foto != null) {
                    Spacer(Modifier.height(10.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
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
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    PrimaryButton(
                        texto = if (editandoId == null) "Guardar ítem" else "Actualizar ítem",
                        onClick = {
                            val item = InventarioItem(
                                id = editandoId ?: 0L,
                                nombre = nombre,
                                categoria = categoria,
                                cantidad = cantidad.trim().toIntOrNull()?.coerceAtLeast(0) ?: 0,
                                estadoFisico = estadoFisico,
                                estadoReposicion = estadoReposicion,
                                foto = foto,
                                notas = notas,
                            )
                            viewModel.guardarInventario(item) { ok ->
                                if (ok) {
                                    Toast.makeText(context, "Ítem guardado", Toast.LENGTH_SHORT).show()
                                    limpiarFormulario()
                                } else {
                                    Toast.makeText(context, "No se pudo guardar el ítem", Toast.LENGTH_SHORT).show()
                                }
                            }
                        },
                        enabled = nombre.isNotBlank() && !picker.procesando,
                        modifier = Modifier.weight(1f),
                    )
                    if (editandoId != null) {
                        SmallSecondaryButton(
                            texto = "Cancelar",
                            onClick = { limpiarFormulario() },
                        )
                    }
                }
            }
        }

        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (!soloPorPedir) {
                    SmallPrimaryButton(
                        texto = "Todos",
                        onClick = { soloPorPedir = false },
                        modifier = Modifier.weight(1f),
                    )
                } else {
                    SmallSecondaryButton(
                        texto = "Todos",
                        onClick = { soloPorPedir = false },
                        modifier = Modifier.weight(1f),
                    )
                }
                if (soloPorPedir) {
                    SmallPrimaryButton(
                        texto = "Por pedir",
                        onClick = { soloPorPedir = true },
                        modifier = Modifier.weight(1f),
                    )
                } else {
                    SmallSecondaryButton(
                        texto = "Por pedir",
                        onClick = { soloPorPedir = true },
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }

        if (items.isEmpty()) {
            item { AppCard { EmptyState(if (soloPorPedir) "No hay ítems por pedir." else "Inventario vacío.") } }
        }

        items(items, key = { it.id }) { item ->
            AppCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = item.nombre,
                            style = MaterialTheme.typography.titleMedium,
                            color = TextoPrincipal,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = item.categoria.label,
                            style = MaterialTheme.typography.bodySmall,
                            color = TextoSecundario,
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "Cantidad: ${item.cantidad}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextoPrincipal,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                    StatusPill(
                        texto = item.estadoReposicion.label,
                        tipo = when (item.estadoReposicion) {
                            EstadoReposicion.DISPONIBLE -> EstadoPill.OK
                            EstadoReposicion.SE_ESTA_TERMINANDO -> EstadoPill.PENDIENTE
                            EstadoReposicion.POR_PEDIR -> EstadoPill.CANCELADO
                        },
                    )
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "Estado físico: ${item.estadoFisico.label}",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextoSecundario,
                )
                if (item.notas.isNotBlank()) {
                    Text(
                        text = item.notas,
                        style = MaterialTheme.typography.bodySmall,
                        color = TextoSecundario,
                    )
                }
                if (item.foto != null) {
                    Spacer(Modifier.height(8.dp))
                    FotoThumb(
                        archivo = item.foto.archivo,
                        tamano = 76.dp,
                        onClick = { lightbox = item.foto.archivo },
                    )
                }
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SmallSecondaryButton(
                        texto = "Editar",
                        onClick = {
                            editandoId = item.id
                            nombre = item.nombre
                            categoria = item.categoria
                            cantidad = item.cantidad.toString()
                            estadoFisico = item.estadoFisico
                            estadoReposicion = item.estadoReposicion
                            notas = item.notas
                            foto = item.foto
                        },
                    )
                    SmallSecondaryButton(
                        texto = "Eliminar",
                        onClick = {
                            viewModel.eliminarInventario(item.id) { ok ->
                                Toast.makeText(
                                    context,
                                    if (ok) "Ítem eliminado" else "No se pudo eliminar",
                                    Toast.LENGTH_SHORT,
                                ).show()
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
