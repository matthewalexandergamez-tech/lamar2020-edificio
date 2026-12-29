package pe.condominio.app.ui.screens

import android.widget.Toast
import androidx.compose.foundation.background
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.Mail
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import pe.condominio.app.data.model.AppData
import pe.condominio.app.data.model.CondicionPaquete
import pe.condominio.app.data.model.EstadoPaquete
import pe.condominio.app.data.model.FotoIncidencia
import pe.condominio.app.data.model.Paquete
import pe.condominio.app.data.model.Rol
import pe.condominio.app.data.model.TipoPaquete
import pe.condominio.app.data.model.Usuario
import pe.condominio.app.domain.contactoWhatsAppDe
import pe.condominio.app.domain.destinatariosDe
import pe.condominio.app.domain.mensajeAvisoPaquete
import pe.condominio.app.domain.paquetesVisibles
import pe.condominio.app.domain.puedeAutorizarRecojoPaquete
import pe.condominio.app.domain.puedeConfirmarRecepcionPaquete
import pe.condominio.app.domain.puedeGestionarPaquetes
import pe.condominio.app.domain.ultimas20
import pe.condominio.app.ui.CondominioViewModel
import pe.condominio.app.ui.components.AdminFab
import pe.condominio.app.ui.components.AdminFormSheet
import pe.condominio.app.ui.components.AppCard
import pe.condominio.app.ui.components.AppTextField
import pe.condominio.app.ui.components.AvatarIniciales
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
import pe.condominio.app.ui.components.WhatsAppButton
import pe.condominio.app.ui.components.rememberFotoPicker
import pe.condominio.app.ui.theme.AzulSuave
import pe.condominio.app.ui.theme.Borde
import pe.condominio.app.ui.theme.ExitoFondo
import pe.condominio.app.ui.theme.ExitoTexto
import pe.condominio.app.ui.theme.FondoApp
import pe.condominio.app.ui.theme.LuminanciaCian
import pe.condominio.app.ui.theme.PendienteFondo
import pe.condominio.app.ui.theme.PendienteTexto
import pe.condominio.app.ui.theme.Primario
import pe.condominio.app.ui.theme.TextoPrincipal
import pe.condominio.app.ui.theme.TextoSecundario
import pe.condominio.app.util.Fechas
import pe.condominio.app.util.WhatsApp

@Composable
fun PaquetesScreen(data: AppData, sesion: Usuario, viewModel: CondominioViewModel) {
    val context = LocalContext.current
    val puedeGestionar = sesion.rol.puedeGestionarPaquetes()
    val puedeConfirmar = sesion.rol.puedeConfirmarRecepcionPaquete()
    val paquetes = remember(data.paquetes, sesion) {
        val visibles = data.paquetesVisibles(sesion)
        if (sesion.rol == Rol.PROPIETARIO || sesion.rol == Rol.INQUILINO) {
            visibles.ultimas20()
        } else {
            visibles.sortedByDescending { it.id }
        }
    }
    val departamentos = remember(data.departamentos) { data.departamentos.map { it.numero } }

    var mostrarFormulario by rememberSaveable { mutableStateOf(false) }
    var detalleId by remember { mutableStateOf<Long?>(null) }
    var lightbox by remember { mutableStateOf<String?>(null) }

    // Formulario de registro (solo admin / conserje)
    var depto by rememberSaveable { mutableStateOf(departamentos.firstOrNull() ?: "101") }
    var tipoLabel by rememberSaveable { mutableStateOf("") }
    var condicionLabel by rememberSaveable { mutableStateOf("") }
    var destinatario by rememberSaveable { mutableStateOf("") }
    var remitente by rememberSaveable { mutableStateOf("") }
    var descripcion by rememberSaveable { mutableStateOf("") }
    var foto by remember { mutableStateOf<FotoIncidencia?>(null) }

    val picker = rememberFotoPicker(viewModel) { nueva -> foto = nueva }
    val tipoElegido = TipoPaquete.entries.firstOrNull { it.label == tipoLabel }
    val condicionElegida = CondicionPaquete.entries.firstOrNull { it.label == condicionLabel }

    fun limpiarFormulario() {
        tipoLabel = ""
        condicionLabel = ""
        destinatario = ""
        remitente = ""
        descripcion = ""
        foto = null
    }

    fun avisarPaqueteWhatsApp(
        deptoPaquete: String,
        destinatarioPaquete: String,
        tipoPaquete: TipoPaquete,
        condicionPaquete: CondicionPaquete,
    ) {
        val contacto = data.contactoWhatsAppDe(deptoPaquete, destinatarioPaquete)
        if (contacto == null) {
            Toast.makeText(
                context,
                "El Depto. $deptoPaquete no tiene WhatsApp registrado. Actualiza la ficha en Padrón.",
                Toast.LENGTH_LONG,
            ).show()
            return
        }
        val mensaje = mensajeAvisoPaquete(contacto.nombre, tipoPaquete, condicionPaquete, deptoPaquete)
        if (!WhatsApp.abrir(context, contacto.numero, mensaje)) {
            Toast.makeText(
                context,
                "No se pudo abrir WhatsApp. Verifica que esté instalado.",
                Toast.LENGTH_LONG,
            ).show()
        }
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
                    icono = Icons.Rounded.Inventory2,
                    subtitulo = when (sesion.rol) {
                        Rol.PROPIETARIO, Rol.INQUILINO ->
                            "Últimos 20 envíos de tu departamento. Toca una tarjeta para ver el detalle, confirmar la recepción e indicar quién recogerá tu paquete."
                        Rol.ADMIN ->
                            "Solo lectura. Conserjería registra los envíos indicando si son perecibles y autoriza las entregas."
                        else ->
                            "Registra cada envío con su tipo, destinatario y condición (perecible o no perecible). Verifica quién recoge antes de entregar."
                    },
                )
            }

            if (paquetes.isEmpty()) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    AppCard { EmptyState("Sin paquetes.", icono = Icons.Rounded.Inventory2) }
                }
            }

            itemsIndexed(paquetes, key = { _, paquete -> paquete.id }) { _, paquete ->
                PaqueteCard(
                    paquete = paquete,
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
                label = "Condición del envío *",
                selected = condicionLabel.ifBlank { "Selecciona la condición" },
                options = CondicionPaquete.entries.map { it.label },
                onSelect = { condicionLabel = it },
            )
            if (condicionElegida == CondicionPaquete.PERECIBLE) {
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "Se mostrará una alerta de PERECIBLE en la tarjeta hasta su entrega.",
                    style = MaterialTheme.typography.bodySmall,
                    color = pe.condominio.app.ui.theme.Error,
                )
            }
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
                        Icon(Icons.Rounded.Close, contentDescription = "Quitar foto")
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
            WhatsAppButton(
                texto = "Avisar por WhatsApp",
                onClick = {
                    val tipo = tipoElegido
                    val condicion = condicionElegida
                    if (tipo != null && condicion != null) {
                        avisarPaqueteWhatsApp(depto, destinatario, tipo, condicion)
                    }
                },
                modifier = Modifier.fillMaxWidth(),
                enabled = tipoElegido != null && condicionElegida != null && destinatario.isNotBlank(),
            )
            Spacer(Modifier.height(8.dp))
            PrimaryButton(
                texto = "Registrar envío",
                onClick = {
                    val tipo = tipoElegido ?: return@PrimaryButton
                    val condicion = condicionElegida ?: return@PrimaryButton
                    viewModel.registrarPaquete(depto, tipo, destinatario, remitente, descripcion, foto, condicion) { ok ->
                        if (ok) {
                            limpiarFormulario()
                            mostrarFormulario = false
                            Toast.makeText(context, "Envío registrado", Toast.LENGTH_SHORT).show()
                        } else {
                            Toast.makeText(
                                context,
                                "No se pudo registrar. Revisa tipo, condición, destinatario y remitente.",
                                Toast.LENGTH_SHORT,
                            ).show()
                        }
                    }
                },
                modifier = Modifier.fillMaxWidth(),
                enabled = tipoElegido != null && condicionElegida != null && destinatario.isNotBlank() &&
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
            val candidatosRecojo = remember(paquete.depto, data.departamentos, data.inquilinos) {
                val integrantes = data.departamentos.firstOrNull { it.numero == paquete.depto }
                    ?.integrantes.orEmpty()
                    .filter { it.activo && it.nombre.isNotBlank() }
                    .map { "${it.nombre} (${it.rolParentesco})" }
                val inquilinos = data.inquilinos
                    .filter {
                        it.depto == paquete.depto && it.activo &&
                            it.fechaInicio <= Fechas.hoy() && it.fechaFin >= Fechas.hoy()
                    }
                    .map { "${it.nombre} (Inquilino vigente)" }
                integrantes + inquilinos
            }
            DetallePaquete(
                paquete = paquete,
                sesion = sesion,
                puedeGestionar = puedeGestionar,
                puedeConfirmar = puedeConfirmar && paquete.depto == sesion.depto,
                puedeAutorizar = sesion.rol.puedeAutorizarRecojoPaquete() &&
                    paquete.depto == sesion.depto &&
                    paquete.estado != EstadoPaquete.ENTREGADO,
                candidatosRecojo = candidatosRecojo,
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
                onAutorizarRecojo = { persona ->
                    viewModel.autorizarRecojoPaquete(paquete.id, persona) { ok ->
                        Toast.makeText(
                            context,
                            if (ok) "Autorización guardada: $persona" else "No se pudo guardar la autorización",
                            Toast.LENGTH_SHORT,
                        ).show()
                    }
                },
                onAvisarWhatsApp = {
                    avisarPaqueteWhatsApp(paquete.depto, paquete.destinatario, paquete.tipo, paquete.condicion)
                },
            )
        }
    }

    lightbox?.let { archivo ->
        LightboxDialog(archivo = archivo, onDismiss = { lightbox = null })
    }
}

@Composable
private fun PaqueteCard(
    paquete: Paquete,
    onClick: () -> Unit,
) {
    val (estadoTexto, estadoTipo) = when {
        paquete.estado == EstadoPaquete.ENTREGADO -> "Entregado" to EstadoPill.OK
        paquete.confirmadoPorResidente -> "Recibido · Confirmado" to EstadoPill.OK
        else -> "Recibido" to EstadoPill.PENDIENTE
    }
    val perecible = paquete.condicion == CondicionPaquete.PERECIBLE
    val alertaPerecible = perecible && paquete.estado != EstadoPaquete.ENTREGADO
    val estadoAmostra = if (alertaPerecible) "PERECIBLE" else estadoTexto
    val (fondoEstado, colorEstado) = when (estadoAmostra) {
        "Entregado" -> ExitoFondo to ExitoTexto
        else -> PendienteFondo to PendienteTexto
    }

    val shape = RoundedCornerShape(16.dp)
    Card(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = shape,
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
        ) {
            if (paquete.foto?.archivo?.isNotBlank() == true) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(120.dp)
                        .clip(RoundedCornerShape(14.dp)),
                ) {
                    FotoThumb(
                        archivo = paquete.foto!!.archivo,
                        tamano = 120.dp,
                        onClick = { },
                    )
                }
            }
            Spacer(Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (paquete.foto?.archivo?.isNotBlank() != true) {
                    AvatarIniciales(
                        texto = "Depto. ${paquete.depto}",
                        icono = if (paquete.tipo == TipoPaquete.CORRESPONDENCIA) Icons.Rounded.Mail else Icons.Rounded.Inventory2,
                        tamano = 48.dp,
                        acento = Primario,
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Depto. ${paquete.depto}" + if (perecible) " · PERECIBLE" else "",
                        style = MaterialTheme.typography.titleLarge,
                        color = TextoPrincipal,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = "${paquete.tipo.label} · ${paquete.destinatario.ifBlank { "Sin destinatario" }}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextoSecundario,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
            if (paquete.remitente.isNotBlank()) {
                Text(
                    text = paquete.remitente,
                    style = MaterialTheme.typography.bodySmall,
                    color = TextoSecundario,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = paquete.fecha,
                    style = MaterialTheme.typography.labelSmall,
                    color = TextoSecundario,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.weight(1f))
                Box(
                    modifier = Modifier.clip(RoundedCornerShape(50))
                        .background(fondoEstado)
                        .padding(horizontal = 10.dp, vertical = 4.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = estadoAmostra,
                        color = colorEstado,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }
        }
    }
}

@Composable
private fun DetallePaquete(
    paquete: Paquete,
    sesion: Usuario,
    puedeGestionar: Boolean,
    puedeConfirmar: Boolean,
    puedeAutorizar: Boolean,
    candidatosRecojo: List<String>,
    onLightbox: (String) -> Unit,
    onEntregar: () -> Unit,
    onConfirmar: () -> Unit,
    onAutorizarRecojo: (String) -> Unit,
    onAvisarWhatsApp: () -> Unit,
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
    DetailRow(
        "Condición",
        if (paquete.condicion == CondicionPaquete.PERECIBLE) "⚠ PERECIBLE (conservar en frío)" else "No perecible",
    )
    DetailRow("Destinatario", paquete.destinatario.ifBlank { "—" })
    DetailRow("Remitente", paquete.remitente)
    if (paquete.descripcion.isNotBlank()) DetailRow("Descripción", paquete.descripcion)
    DetailRow("Recibido", paquete.fecha)
    DetailRow("Registrado por", paquete.registradoPor.ifBlank { "—" })

    Spacer(Modifier.height(10.dp))
    WhatsAppButton(
        texto = "Avisar por WhatsApp",
        onClick = onAvisarWhatsApp,
        modifier = Modifier.fillMaxWidth(),
    )

    DetailSeccion("Quién recoge el paquete")
    DetailRow(
        "Persona autorizada",
        paquete.personaRecoge.ifBlank { "Sin indicar · el propietario aún no autoriza a nadie" },
    )
    if (paquete.personaRecoge.isNotBlank()) {
        DetailRow(
            "Autorizó",
            paquete.autorizadoRecojoPor.ifBlank { "Propietario" } +
                (paquete.fechaAutorizacionRecojo?.let { " · $it" } ?: ""),
        )
    }
    if (puedeGestionar && paquete.personaRecoge.isNotBlank()) {
        Text(
            text = "Conserjería debe entregar únicamente a: ${paquete.personaRecoge}. Verifica su documento antes de entregar.",
            style = MaterialTheme.typography.bodySmall,
            color = pe.condominio.app.ui.theme.Pendiente,
            modifier = Modifier.padding(vertical = 4.dp),
        )
    }
    if (puedeAutorizar) {
        Spacer(Modifier.height(8.dp))
        AutorizarRecojoForm(
            actual = paquete.personaRecoge,
            candidatos = candidatosRecojo,
            onGuardar = onAutorizarRecojo,
        )
    }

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

@Composable
private fun AutorizarRecojoForm(
    actual: String,
    candidatos: List<String>,
    onGuardar: (String) -> Unit,
) {
    var persona by rememberSaveable(actual) { mutableStateOf(actual) }
    Column(modifier = Modifier.fillMaxWidth()) {
        if (candidatos.isNotEmpty()) {
            Text(
                text = "Elige entre los residentes del departamento:",
                style = MaterialTheme.typography.bodySmall,
                color = TextoSecundario,
            )
            Spacer(Modifier.height(6.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                candidatos.forEach { candidato ->
                    val nombre = candidato.substringBeforeLast(" (")
                    SmallSecondaryButton(
                        texto = candidato,
                        onClick = { persona = nombre },
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
        }
        AppTextField(
            value = persona,
            onValueChange = { persona = it },
            label = "Nombre de quien recogerá el paquete *",
            placeholder = "Integrante, inquilino o tercero autorizado",
        )
        Spacer(Modifier.height(8.dp))
        SmallPrimaryButton(
            texto = "Guardar autorización de recojo",
            onClick = { onGuardar(persona.trim()) },
            enabled = persona.isNotBlank() && persona.trim() != actual,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}
