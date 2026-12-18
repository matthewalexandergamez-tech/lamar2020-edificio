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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Email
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
import androidx.compose.ui.unit.dp
import pe.condominio.app.data.model.AppData
import pe.condominio.app.data.model.EstadoPaquete
import pe.condominio.app.data.model.FotoIncidencia
import pe.condominio.app.data.model.Paquete
import pe.condominio.app.data.model.Rol
import pe.condominio.app.data.model.TipoPaquete
import pe.condominio.app.data.model.Usuario
import pe.condominio.app.domain.destinatariosDe
import pe.condominio.app.domain.paquetesVisibles
import pe.condominio.app.domain.puedeConfirmarRecepcionPaquete
import pe.condominio.app.domain.puedeGestionarPaquetes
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
import pe.condominio.app.ui.components.StatusPill
import pe.condominio.app.ui.components.rememberFotoPicker
import pe.condominio.app.ui.theme.TextoSecundario

@Composable
fun PaquetesScreen(data: AppData, sesion: Usuario, viewModel: CondominioViewModel) {
    val context = LocalContext.current
    val puedeGestionar = sesion.rol.puedeGestionarPaquetes()
    val puedeConfirmar = sesion.rol.puedeConfirmarRecepcionPaquete()
    val paquetes = data.paquetesVisibles(sesion).sortedByDescending { it.id }
    val departamentos = remember(data.departamentos) { data.departamentos.map { it.numero } }

    var mostrarFormulario by rememberSaveable { mutableStateOf(false) }
    var detalleId by remember { mutableStateOf<Long?>(null) }
    var lightbox by remember { mutableStateOf<String?>(null) }

    // Formulario de registro (solo admin / conserje)
    var depto by rememberSaveable { mutableStateOf(departamentos.firstOrNull() ?: "101") }
    var tipoLabel by rememberSaveable { mutableStateOf("") }
    var destinatario by rememberSaveable { mutableStateOf("") }
    var remitente by rememberSaveable { mutableStateOf("") }
    var descripcion by rememberSaveable { mutableStateOf("") }
    var foto by remember { mutableStateOf<FotoIncidencia?>(null) }

    val picker = rememberFotoPicker(viewModel) { nueva -> foto = nueva }
    val tipoElegido = TipoPaquete.entries.firstOrNull { it.label == tipoLabel }

    fun limpiarFormulario() {
        tipoLabel = ""
        destinatario = ""
        remitente = ""
        descripcion = ""
        foto = null
    }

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
                    titulo = "Paquetes y correspondencia",
                    subtitulo = when (sesion.rol) {
                        Rol.PROPIETARIO, Rol.INQUILINO ->
                            "Toca una tarjeta para ver el detalle y confirmar la recepción de tus envíos."
                        else ->
                            "Registra cada envío con su tipo y destinatario. El residente confirma recepción y conserjería registra la entrega."
                    },
                )
            }

            if (paquetes.isEmpty()) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    AppCard { EmptyState("Sin paquetes.") }
                }
            }

            itemsIndexed(paquetes, key = { _, paquete -> paquete.id }) { _, paquete ->
                val (estadoTexto, estadoTipo) = when {
                    paquete.estado == EstadoPaquete.ENTREGADO -> "Entregado" to EstadoPill.OK
                    paquete.confirmadoPorResidente -> "Recibido · Confirmado" to EstadoPill.OK
                    else -> "Recibido" to EstadoPill.PENDIENTE
                }
                AdminGridCard(
                    titulo = "Depto. ${paquete.depto}",
                    subtitulo = "${paquete.tipo.label} · ${paquete.destinatario.ifBlank { "Sin destinatario" }}",
                    detalle = paquete.remitente,
                    fecha = paquete.fecha,
                    estado = estadoTexto,
                    estadoTipo = estadoTipo,
                    fotoArchivo = paquete.foto?.archivo,
                    icono = Icons.Filled.Email,
                    onClick = { detalleId = paquete.id },
                )
            }
        }

        if (puedeGestionar) {
            AdminFab(
                texto = "Paquete",
                onClick = {
                    if (depto !in departamentos) depto = departamentos.firstOrNull() ?: "101"
                    if (destinatario.isBlank()) {
                        destinatario = data.destinatariosDe(depto).firstOrNull().orEmpty()
                    }
                    mostrarFormulario = true
                },
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 18.dp, bottom = 18.dp),
            )
        }
    }

    if (mostrarFormulario && puedeGestionar) {
        val destinatarios = data.destinatariosDe(depto)
        AdminFormSheet(
            titulo = "Registrar paquete o correspondencia",
            onDismiss = { mostrarFormulario = false },
        ) {
            SelectorField(
                label = "Tipo de envío *",
                selected = tipoLabel.ifBlank { "Selecciona el tipo" },
                options = TipoPaquete.entries.map { it.label },
                onSelect = { tipoLabel = it },
            )
            Spacer(Modifier.height(12.dp))
            SelectorField(
                label = "Departamento",
                selected = depto,
                options = departamentos,
                onSelect = { elegido ->
                    depto = elegido
                    destinatario = data.destinatariosDe(elegido).firstOrNull().orEmpty()
                },
            )
            Spacer(Modifier.height(12.dp))
            SelectorField(
                label = "Destinatario (integrante o inquilino vigente) *",
                selected = destinatario.ifBlank {
                    if (destinatarios.isEmpty()) "Sin residentes registrados" else "Selecciona destinatario"
                },
                options = destinatarios,
                onSelect = { destinatario = it },
                enabled = destinatarios.isNotEmpty(),
            )
            if (destinatarios.isEmpty()) {
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "El padrón del Depto. $depto no tiene integrantes activos. Agrégalos en Padrón para poder registrar el envío.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextoSecundario,
                )
            }
            Spacer(Modifier.height(12.dp))
            AppTextField(
                value = remitente,
                onValueChange = { remitente = it },
                label = "Remitente / empresa *",
                placeholder = "Ej. Amazon, Serpost",
            )
            Spacer(Modifier.height(12.dp))
            AppTextField(
                value = descripcion,
                onValueChange = { descripcion = it },
                label = "Descripción (opcional)",
                placeholder = "Ej. Caja mediana",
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
            Spacer(Modifier.height(16.dp))
            PrimaryButton(
                texto = "Registrar envío",
                onClick = {
                    val tipo = tipoElegido ?: return@PrimaryButton
                    viewModel.registrarPaquete(depto, tipo, destinatario, remitente, descripcion, foto) { ok ->
                        if (ok) {
                            limpiarFormulario()
                            mostrarFormulario = false
                            Toast.makeText(context, "Envío registrado", Toast.LENGTH_SHORT).show()
                        } else {
                            Toast.makeText(
                                context,
                                "No se pudo registrar. Revisa tipo, destinatario y remitente.",
                                Toast.LENGTH_SHORT,
                            ).show()
                        }
                    }
                },
                modifier = Modifier.fillMaxWidth(),
                enabled = tipoElegido != null && destinatario.isNotBlank() &&
                    remitente.isNotBlank() && !picker.procesando,
            )
            Spacer(Modifier.height(8.dp))
        }
    }

    val indiceDetalle = detalleId?.let { id -> paquetes.indexOfFirst { it.id == id } } ?: -1
    if (indiceDetalle >= 0) {
        DetailPagerSheet(
            titulo = "Detalle del envío",
            itemCount = paquetes.size,
            initialIndex = indiceDetalle,
            onDismiss = { detalleId = null },
        ) { indice ->
            val paquete = paquetes.getOrNull(indice) ?: return@DetailPagerSheet
            DetallePaquete(
                paquete = paquete,
                sesion = sesion,
                puedeGestionar = puedeGestionar,
                puedeConfirmar = puedeConfirmar && paquete.depto == sesion.depto,
                onLightbox = { lightbox = it },
                onEntregar = {
                    viewModel.entregarPaquete(paquete.id) { ok ->
                        Toast.makeText(
                            context,
                            if (ok) "Entrega registrada (Conserjería)" else "No se pudo registrar la entrega",
                            Toast.LENGTH_SHORT,
                        ).show()
                    }
                },
                onConfirmar = {
                    viewModel.confirmarRecepcionPaquete(paquete.id) { ok ->
                        Toast.makeText(
                            context,
                            if (ok) "Recepción confirmada" else "No se pudo confirmar la recepción",
                            Toast.LENGTH_SHORT,
                        ).show()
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
private fun DetallePaquete(
    paquete: Paquete,
    sesion: Usuario,
    puedeGestionar: Boolean,
    puedeConfirmar: Boolean,
    onLightbox: (String) -> Unit,
    onEntregar: () -> Unit,
    onConfirmar: () -> Unit,
) {
    val estadoTexto = when {
        paquete.estado == EstadoPaquete.ENTREGADO -> "Entregado"
        paquete.confirmadoPorResidente -> "Confirmado por residente"
        else -> "Recibido en conserjería"
    }
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        DetailTitulo(
            texto = "${paquete.tipo.label} · Depto. ${paquete.depto}",
            modifier = Modifier.weight(1f),
        )
        StatusPill(texto = estadoTexto)
    }
    Spacer(Modifier.height(10.dp))
    paquete.foto?.let { foto ->
        FotoThumb(
            archivo = foto.archivo,
            tamano = 170.dp,
            modifier = Modifier.fillMaxWidth(),
            onClick = { onLightbox(foto.archivo) },
        )
        Spacer(Modifier.height(10.dp))
    }
    DetailRow("Tipo", paquete.tipo.label)
    DetailRow("Destinatario", paquete.destinatario.ifBlank { "—" })
    DetailRow("Remitente", paquete.remitente)
    if (paquete.descripcion.isNotBlank()) DetailRow("Descripción", paquete.descripcion)
    DetailRow("Recibido", paquete.fecha)
    DetailRow("Registrado por", paquete.registradoPor.ifBlank { "—" })

    DetailSeccion("Doble confirmación")
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "1. Recepción del residente",
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                color = pe.condominio.app.ui.theme.TextoPrincipal,
            )
            Text(
                text = if (paquete.confirmadoPorResidente) {
                    "Confirmada por ${paquete.confirmadoPorNombre.ifBlank { "residente" }}" +
                        (paquete.fechaConfirmacion?.let { " · $it" } ?: "")
                } else {
                    "Pendiente de confirmación"
                },
                style = MaterialTheme.typography.bodySmall,
                color = TextoSecundario,
            )
        }
        StatusPill(
            texto = if (paquete.confirmadoPorResidente) "Confirmada" else "Pendiente",
        )
    }
    Spacer(Modifier.height(8.dp))
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "2. Entrega física (Conserjería)",
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                color = pe.condominio.app.ui.theme.TextoPrincipal,
            )
            Text(
                text = if (paquete.estado == EstadoPaquete.ENTREGADO) {
                    "Entregado el ${paquete.entregadoEl ?: "—"}"
                } else {
                    "Pendiente de entrega"
                },
                style = MaterialTheme.typography.bodySmall,
                color = TextoSecundario,
            )
        }
        StatusPill(
            texto = if (paquete.estado == EstadoPaquete.ENTREGADO) "Entregado" else "Recibido",
        )
    }

    Spacer(Modifier.height(16.dp))
    if (puedeConfirmar && !paquete.confirmadoPorResidente) {
        PrimaryButton(
            texto = "Confirmar recepción",
            onClick = onConfirmar,
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = "Como residente del Depto. ${paquete.depto} confirmas que recibiste este envío.",
            style = MaterialTheme.typography.bodySmall,
            color = TextoSecundario,
        )
        Spacer(Modifier.height(10.dp))
    }
    if (puedeGestionar && paquete.estado == EstadoPaquete.RECIBIDO) {
        PrimaryButton(
            texto = "Entregado (Conserjería)",
            onClick = onEntregar,
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = "Registra la entrega física con fecha y hora. ${sesion.rol.label.replaceFirstChar { it.uppercase() }} la conserva en el historial.",
            style = MaterialTheme.typography.bodySmall,
            color = TextoSecundario,
        )
    }
}
