package pe.condominio.app.ui.screens

import android.widget.Toast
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Construction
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
import pe.condominio.app.ui.components.AdminFab
import pe.condominio.app.ui.components.AdminFormSheet
import pe.condominio.app.ui.components.AdminGridCard
import pe.condominio.app.ui.components.AppCard
import pe.condominio.app.ui.components.AppTextField
import pe.condominio.app.ui.components.DetailPagerSheet
import pe.condominio.app.ui.components.DetailRow
import pe.condominio.app.ui.components.DetailSeccion
import pe.condominio.app.ui.components.DetailTitulo
import pe.condominio.app.ui.components.EmptyState
import pe.condominio.app.ui.components.EstadoPill
import pe.condominio.app.ui.components.FotoPickerButtons
import pe.condominio.app.ui.components.FotoThumb
import pe.condominio.app.ui.components.LightboxDialog
import pe.condominio.app.ui.components.PrimaryButton
import pe.condominio.app.ui.components.ScreenHeader
import pe.condominio.app.ui.components.SelectorField
import pe.condominio.app.ui.components.SmallPrimaryButton
import pe.condominio.app.ui.components.SmallSecondaryButton
import pe.condominio.app.ui.components.StatusPill
import pe.condominio.app.ui.components.rememberFotoPicker
import pe.condominio.app.ui.theme.TextoSecundario

@Composable
fun InventarioScreen(data: AppData, sesion: Usuario, viewModel: CondominioViewModel) {
    val context = LocalContext.current
    if (!sesion.rol.puedeGestionarInventario()) {
        Box(modifier = Modifier.fillMaxSize().padding(14.dp)) {
            AppCard {
                EmptyState(
                    "El inventario es un módulo privado de conserjería.",
                    icono = Icons.Rounded.Construction,
                )
            }
        }
        return
    }

    var soloPorPedir by rememberSaveable { mutableStateOf(false) }
    var detalleId by remember { mutableStateOf<Long?>(null) }
    var mostrarFormulario by rememberSaveable { mutableStateOf(false) }
    var lightbox by remember { mutableStateOf<String?>(null) }

    var editandoId by remember { mutableStateOf<Long?>(null) }
    var nombre by rememberSaveable { mutableStateOf("") }
    var categoria by rememberSaveable { mutableStateOf(CategoriaInventario.HERRAMIENTAS_EQUIPOS) }
    var cantidad by rememberSaveable { mutableStateOf("1") }
    var estadoFisico by rememberSaveable { mutableStateOf(EstadoFisico.BUENO) }
    var estadoReposicion by rememberSaveable { mutableStateOf(EstadoReposicion.DISPONIBLE) }
    var notas by rememberSaveable { mutableStateOf("") }
    var foto by remember { mutableStateOf<FotoIncidencia?>(null) }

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

    fun abrirEdicion(item: InventarioItem) {
        editandoId = item.id
        nombre = item.nombre
        categoria = item.categoria
        cantidad = item.cantidad.toString()
        estadoFisico = item.estadoFisico
        estadoReposicion = item.estadoReposicion
        notas = item.notas
        foto = item.foto
        mostrarFormulario = true
    }

    val items = data.inventario
        .filter { !soloPorPedir || it.estadoReposicion == EstadoReposicion.POR_PEDIR }
        .sortedWith(compareBy<InventarioItem> { it.categoria.ordinal }.thenBy { it.nombre })

    Box(modifier = Modifier.fillMaxSize()) {
        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 8.dp, bottom = 96.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                ScreenHeader(
                    titulo = "Inventario de conserjería",
                    icono = Icons.Rounded.Construction,
                    subtitulo = "Herramientas, insumos y repuestos. Toca una tarjeta para ver el detalle, editar o eliminar. Módulo privado del conserje.",
                )
            }

            item(span = { GridItemSpan(maxLineSpan) }) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    if (!soloPorPedir) {
                        SmallPrimaryButton(
                            texto = "Todos (${data.inventario.size})",
                            onClick = { soloPorPedir = false },
                            modifier = Modifier.weight(1f),
                        )
                    } else {
                        SmallSecondaryButton(
                            texto = "Todos (${data.inventario.size})",
                            onClick = { soloPorPedir = false },
                            modifier = Modifier.weight(1f),
                        )
                    }
                    val porPedir = data.inventario.count { it.estadoReposicion == EstadoReposicion.POR_PEDIR }
                    if (soloPorPedir) {
                        SmallPrimaryButton(
                            texto = "Por pedir ($porPedir)",
                            onClick = { soloPorPedir = true },
                            modifier = Modifier.weight(1f),
                        )
                    } else {
                        SmallSecondaryButton(
                            texto = "Por pedir ($porPedir)",
                            onClick = { soloPorPedir = true },
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }

            if (items.isEmpty()) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    AppCard {
                        EmptyState(
                            if (soloPorPedir) "No hay ítems por pedir." else "Inventario vacío. Usa + Ítem para agregar.",
                            icono = Icons.Rounded.Construction,
                        )
                    }
                }
            }

            itemsIndexed(items, key = { _, item -> item.id }) { _, item ->
                val (estadoTexto, estadoTipo) = when (item.estadoReposicion) {
                    EstadoReposicion.DISPONIBLE -> item.estadoReposicion.label to EstadoPill.OK
                    EstadoReposicion.SE_ESTA_TERMINANDO -> item.estadoReposicion.label to EstadoPill.PENDIENTE
                    EstadoReposicion.POR_PEDIR -> item.estadoReposicion.label to EstadoPill.CANCELADO
                }
                AdminGridCard(
                    titulo = item.nombre,
                    subtitulo = item.categoria.label,
                    detalle = "Cant.: ${item.cantidad} · ${item.estadoFisico.label}",
                    estado = estadoTexto,
                    estadoTipo = estadoTipo,
                    fotoArchivo = item.foto?.archivo,
                    icono = Icons.Rounded.Construction,
                    resaltado = item.estadoReposicion == EstadoReposicion.POR_PEDIR,
                    onClick = { detalleId = item.id },
                )
            }
        }

        AdminFab(
            texto = "Ítem",
            onClick = {
                limpiarFormulario()
                mostrarFormulario = true
            },
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 18.dp, bottom = 18.dp),
        )
    }

    if (mostrarFormulario) {
        AdminFormSheet(
            titulo = if (editandoId == null) "Agregar ítem al inventario" else "Editar ítem",
            onDismiss = { mostrarFormulario = false },
        ) {
            AppTextField(
                value = nombre,
                onValueChange = { nombre = it },
                label = "Nombre del ítem *",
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
                    Spacer(Modifier.height(8.dp))
                    SmallSecondaryButton(
                        texto = "Quitar foto",
                        onClick = { foto = null },
                        modifier = Modifier.padding(start = 10.dp),
                    )
                }
            }
            Spacer(Modifier.height(16.dp))
            PrimaryButton(
                texto = if (editandoId == null) "Guardar ítem" else "Actualizar ítem",
                onClick = {
                    val item = InventarioItem(
                        id = editandoId ?: 0L,
                        nombre = nombre.trim(),
                        categoria = categoria,
                        cantidad = cantidad.trim().toIntOrNull()?.coerceAtLeast(0) ?: 0,
                        estadoFisico = estadoFisico,
                        estadoReposicion = estadoReposicion,
                        foto = foto,
                        notas = notas.trim(),
                    )
                    viewModel.guardarInventario(item) { ok ->
                        if (ok) {
                            Toast.makeText(context, "Ítem guardado", Toast.LENGTH_SHORT).show()
                            mostrarFormulario = false
                            limpiarFormulario()
                        } else {
                            Toast.makeText(context, "No se pudo guardar el ítem", Toast.LENGTH_SHORT).show()
                        }
                    }
                },
                enabled = nombre.isNotBlank() && !picker.procesando,
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(8.dp))
        }
    }

    val indiceDetalle = detalleId?.let { id -> items.indexOfFirst { it.id == id } } ?: -1
    if (indiceDetalle >= 0) {
        DetailPagerSheet(
            titulo = "Detalle del ítem",
            itemCount = items.size,
            initialIndex = indiceDetalle,
            onDismiss = { detalleId = null },
        ) { indice ->
            val item = items.getOrNull(indice) ?: return@DetailPagerSheet
            DetalleInventario(
                item = item,
                onLightbox = { lightbox = it },
                onEditar = {
                    detalleId = null
                    abrirEdicion(item)
                },
                onEliminar = {
                    viewModel.eliminarInventario(item.id) { ok ->
                        Toast.makeText(
                            context,
                            if (ok) "Ítem eliminado" else "No se pudo eliminar",
                            Toast.LENGTH_SHORT,
                        ).show()
                        if (ok) detalleId = null
                    }
                },
            )
        }
    }

    lightbox?.let { archivo ->
        LightboxDialog(archivo = archivo, onDismiss = { lightbox = null })
    }
}

@Composable
private fun DetalleInventario(
    item: InventarioItem,
    onLightbox: (String) -> Unit,
    onEditar: () -> Unit,
    onEliminar: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        DetailTitulo(texto = item.nombre, modifier = Modifier.weight(1f))
        StatusPill(item.estadoReposicion.label)
    }
    Spacer(Modifier.height(8.dp))
    item.foto?.let { foto ->
        FotoThumb(
            archivo = foto.archivo,
            tamano = 150.dp,
            modifier = Modifier.fillMaxWidth(),
            onClick = { onLightbox(foto.archivo) },
        )
        Spacer(Modifier.height(8.dp))
    }
    DetailRow("Categoría", item.categoria.label)
    DetailRow("Cantidad", item.cantidad.toString())
    DetailRow("Estado físico", item.estadoFisico.label)
    DetailRow("Reposición", item.estadoReposicion.label)
    if (item.notas.isNotBlank()) DetailRow("Notas", item.notas)

    DetailSeccion("Gestión")
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        SmallPrimaryButton(
            texto = "Editar",
            onClick = onEditar,
            modifier = Modifier.weight(1f),
        )
        SmallSecondaryButton(
            texto = "Eliminar",
            onClick = onEliminar,
            modifier = Modifier.weight(1f),
        )
    }
    Spacer(Modifier.height(8.dp))
}
