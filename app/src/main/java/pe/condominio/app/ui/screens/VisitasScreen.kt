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
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.HowToReg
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import pe.condominio.app.data.model.AppData
import pe.condominio.app.data.model.EstadoAcceso
import pe.condominio.app.data.model.FotoIncidencia
import pe.condominio.app.data.model.TipoAcceso
import pe.condominio.app.data.model.Usuario
import pe.condominio.app.data.model.Visita
import pe.condominio.app.domain.contactoWhatsAppDe
import pe.condominio.app.domain.destinatariosDe
import pe.condominio.app.domain.mensajeAvisoVisita
import pe.condominio.app.domain.mensajePaseRapido
import pe.condominio.app.domain.puedePreRegistrarVisitas
import pe.condominio.app.domain.puedeRegistrarVisitas
import pe.condominio.app.domain.puedeValidarIngreso
import pe.condominio.app.domain.veTodoElEdificio
import pe.condominio.app.domain.visitasVisibles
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
import pe.condominio.app.ui.components.FotoBanner
import pe.condominio.app.ui.components.FotoPickerButtons
import pe.condominio.app.ui.components.FotoThumb
import pe.condominio.app.ui.components.FotosConQuitar
import pe.condominio.app.ui.components.GlassFilterChip
import pe.condominio.app.ui.components.LightboxDialog
import pe.condominio.app.ui.components.PildoraSuave
import pe.condominio.app.ui.components.PrimaryButton
import pe.condominio.app.ui.components.ScreenHeader
import pe.condominio.app.ui.components.SelectorField
import pe.condominio.app.ui.components.SmallPrimaryButton
import pe.condominio.app.ui.components.SmallSecondaryButton
import pe.condominio.app.ui.components.StatusPill
import pe.condominio.app.ui.components.WhatsAppButton
import pe.condominio.app.ui.components.rememberFotoPicker
import pe.condominio.app.ui.theme.AcentoAzul
import pe.condominio.app.ui.theme.AcentoCeleste
import pe.condominio.app.ui.theme.AcentoAmbar
import pe.condominio.app.ui.theme.LuminanciaAmbar
import pe.condominio.app.ui.theme.Primario
import pe.condominio.app.ui.theme.TextoPrincipal
import pe.condominio.app.ui.theme.TextoSecundario
import pe.condominio.app.util.Fechas
import pe.condominio.app.util.WhatsApp

/** Datos del pase rápido recién generado para compartir con el invitado. */
private data class PaseCreado(
    val codigo: String,
    val visitante: String,
    val depto: String,
    val tipo: TipoAcceso,
    val programadoPara: String,
    val autorizadoPor: String,
)

@Composable
fun VisitasScreen(data: AppData, sesion: Usuario, viewModel: CondominioViewModel) {
    val context = LocalContext.current
    val puedeRegistrar = sesion.rol.puedeRegistrarVisitas()
    val puedePreRegistrar = sesion.rol.puedePreRegistrarVisitas()
    val puedeValidar = sesion.rol.puedeValidarIngreso()
    val veTodo = sesion.rol.veTodoElEdificio()
    val departamentos = remember(data.departamentos) { data.departamentos.map { it.numero } }

    val todas = data.visitasVisibles(sesion).sortedWith(
        compareBy<Visita> {
            when (it.estado) {
                EstadoAcceso.PROGRAMADO -> 0
                EstadoAcceso.EN_EDIFICIO -> 1
                EstadoAcceso.RETIRADO -> 2
            }
        }.thenByDescending { it.id },
    )
    val programados = todas.count { it.estado == EstadoAcceso.PROGRAMADO }
    val dentro = todas.count { it.estado == EstadoAcceso.EN_EDIFICIO }

    var soloProgramados by rememberSaveable { mutableStateOf(false) }
    val visitas = if (soloProgramados) todas.filter { it.estado == EstadoAcceso.PROGRAMADO } else todas

    var mostrarFormulario by rememberSaveable { mutableStateOf(false) }
    var detalleId by remember { mutableStateOf<Long?>(null) }
    var verificandoId by remember { mutableStateOf<Long?>(null) }
    var paseCreado by remember { mutableStateOf<PaseCreado?>(null) }
    var codigoBusqueda by rememberSaveable { mutableStateOf("") }
    var lightbox by remember { mutableStateOf<String?>(null) }

    var visitante by rememberSaveable { mutableStateOf("") }
    var depto by rememberSaveable {
        mutableStateOf(if (veTodo) departamentos.firstOrNull() ?: "101" else sesion.depto ?: "—")
    }
    var motivo by rememberSaveable { mutableStateOf("") }
    var tipoLabel by rememberSaveable { mutableStateOf(TipoAcceso.VISITA_RESIDENTE.label) }
    var autorizadoPor by rememberSaveable { mutableStateOf("") }
    var esProgramado by rememberSaveable { mutableStateOf(false) }
    var programadoPara by rememberSaveable { mutableStateOf("${Fechas.hoy()} 18:00") }
    var fotoDocumento by remember { mutableStateOf<FotoIncidencia?>(null) }

    val pickerDocumento = rememberFotoPicker(viewModel) { nueva -> fotoDocumento = nueva }

    val tipoElegido = TipoAcceso.entries.firstOrNull { it.label == tipoLabel } ?: TipoAcceso.VISITA_RESIDENTE
    val deptoDelFormulario = if (veTodo) depto else sesion.depto.orEmpty()
    val destinatarios = data.destinatariosDe(deptoDelFormulario)
    val programarObligatorio = !puedeRegistrar

    fun abrirFormulario() {
        val deptoInicial = if (veTodo) {
            if (depto !in departamentos) departamentos.firstOrNull() ?: "101" else depto
        } else {
            sesion.depto ?: "—"
        }
        depto = deptoInicial
        val candidatos = data.destinatariosDe(if (veTodo) deptoInicial else sesion.depto.orEmpty())
        autorizadoPor = when {
            sesion.nombre in candidatos -> sesion.nombre
            else -> candidatos.firstOrNull().orEmpty()
        }
        esProgramado = programarObligatorio
        fotoDocumento = null
        mostrarFormulario = true
    }

    fun limpiarFormulario() {
        visitante = ""
        motivo = ""
        autorizadoPor = ""
        esProgramado = false
        programadoPara = "${Fechas.hoy()} 18:00"
        fotoDocumento = null
    }

    fun avisarVisitaWhatsApp(
        deptoVisita: String,
        visitanteVisita: String,
        autorizado: String,
    ) {
        val contacto = data.contactoWhatsAppDe(deptoVisita, autorizado)
        if (contacto == null) {
            Toast.makeText(
                context,
                "El Depto. $deptoVisita no tiene WhatsApp registrado. Actualiza la ficha en Padrón.",
                Toast.LENGTH_LONG,
            ).show()
            return
        }
        val mensaje = mensajeAvisoVisita(contacto.nombre, visitanteVisita, deptoVisita)
        if (!WhatsApp.abrir(context, contacto.numero, mensaje)) {
            Toast.makeText(
                context,
                "No se pudo abrir WhatsApp. Verifica que esté instalado.",
                Toast.LENGTH_LONG,
            ).show()
        }
    }

    fun compartirPase(mensaje: String) {
        if (!WhatsApp.compartir(context, mensaje)) {
            Toast.makeText(
                context,
                "No se pudo abrir WhatsApp. Verifica que esté instalado.",
                Toast.LENGTH_LONG,
            ).show()
        }
    }

    fun abrirVerificacionPorCodigo(codigo: String) {
        val visita = todas.firstOrNull {
            it.estado == EstadoAcceso.PROGRAMADO && it.codigoAcceso == codigo
        }
        if (visita != null) {
            verificandoId = visita.id
            codigoBusqueda = ""
        } else {
            val usada = todas.firstOrNull { it.codigoAcceso == codigo }
            Toast.makeText(
                context,
                if (usada != null) {
                    "El código ya fue utilizado o la visita ya no está programada."
                } else {
                    "No se encontró una visita programada con el código $codigo."
                },
                Toast.LENGTH_LONG,
            ).show()
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        LazyVerticalGrid(
            columns = GridCells.Fixed(1),
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 8.dp, bottom = 96.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                ScreenHeader(
                    titulo = "Accesos y visitas",
                    icono = Icons.Rounded.Badge,
                    subtitulo = "Ahora dentro: $dentro · Esperados / programados: $programados. " +
                        if (veTodo) {
                            "Valida el ingreso de visitas programadas y registra las salidas."
                        } else {
                            "Pre-registra tus visitas o servicios para agilizar su ingreso."
                        },
                )
            }

            if (veTodo) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        GlassFilterChip(
                            texto = "Todos (${todas.size})",
                            seleccionado = !soloProgramados,
                            onClick = { soloProgramados = false },
                            modifier = Modifier.weight(1f),
                        )
                        GlassFilterChip(
                            texto = "Esperados / Programados ($programados)",
                            seleccionado = soloProgramados,
                            onClick = { soloProgramados = true },
                            modifier = Modifier.weight(1.5f),
                            glowColor = LuminanciaAmbar,
                        )
                    }
                }
            }

            if (puedeValidar) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    AppTextField(
                        value = codigoBusqueda,
                        onValueChange = { texto ->
                            val limpio = texto.filter { it.isDigit() }.take(4)
                            codigoBusqueda = limpio
                            if (limpio.length == 4) abrirVerificacionPorCodigo(limpio)
                        },
                        label = "Validar código (4 dígitos)",
                        placeholder = "Código del pase rápido del invitado",
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    )
                }
            }

            if (visitas.isEmpty()) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    AppCard {
                        EmptyState(
                            if (soloProgramados) "No hay visitas esperadas / programadas." else "Sin accesos registrados.",
                            icono = Icons.Rounded.HowToReg,
                        )
                    }
                }
            }

            itemsIndexed(visitas, key = { _, visita -> visita.id }) { _, visita ->
                VisitaCard(
                    visita = visita,
                    onClick = { detalleId = visita.id },
                )
            }
        }

        if (puedeRegistrar || puedePreRegistrar) {
            AdminFab(
                texto = "Acceso",
                onClick = { abrirFormulario() },
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 18.dp, bottom = 18.dp),
            )
        }
    }

    if (mostrarFormulario) {
        val esSoloProgramado = programarObligatorio || esProgramado
        AdminFormSheet(
            titulo = if (esSoloProgramado) "Pre-registrar visita o servicio" else "Registrar ingreso",
            onDismiss = { mostrarFormulario = false },
        ) {
            if (puedeRegistrar) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    GlassFilterChip(
                        texto = "Ingreso directo",
                        seleccionado = !esProgramado,
                        onClick = { esProgramado = false },
                        modifier = Modifier.weight(1f),
                    )
                    GlassFilterChip(
                        texto = "Programado",
                        seleccionado = esProgramado,
                        onClick = { esProgramado = true },
                        modifier = Modifier.weight(1f),
                        glowColor = LuminanciaAmbar,
                    )
                }
                Spacer(Modifier.height(12.dp))
            }

            AppTextField(
                value = visitante,
                onValueChange = { visitante = it },
                label = if (tipoElegido == TipoAcceso.VISITA_RESIDENTE) "Visitante *" else "Servicio / técnico *",
                placeholder = if (tipoElegido == TipoAcceso.VISITA_RESIDENTE) {
                    "Nombre de la visita"
                } else {
                    "Ej. Gasfitería López"
                },
            )
            Spacer(Modifier.height(12.dp))
            SelectorField(
                label = "Tipo de acceso",
                selected = tipoLabel,
                options = TipoAcceso.entries.map { it.label },
                onSelect = { tipoLabel = it },
            )
            Spacer(Modifier.height(12.dp))
            if (veTodo) {
                SelectorField(
                    label = "Departamento",
                    selected = depto,
                    options = departamentos,
                    onSelect = { elegido ->
                        depto = elegido
                        autorizadoPor = data.destinatariosDe(elegido).firstOrNull().orEmpty()
                    },
                )
            } else {
                SelectorField(
                    label = "Departamento",
                    selected = sesion.depto ?: "—",
                    options = listOf(sesion.depto ?: "—"),
                    onSelect = {},
                    enabled = false,
                )
            }
            Spacer(Modifier.height(12.dp))
            SelectorField(
                label = "Integrante que autoriza / llamó la visita *",
                selected = autorizadoPor.ifBlank {
                    if (destinatarios.isEmpty()) "Sin residentes en el padrón" else "Selecciona integrante"
                },
                options = destinatarios,
                onSelect = { autorizadoPor = it },
                enabled = destinatarios.isNotEmpty(),
            )
            if (destinatarios.isEmpty()) {
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "El Depto. $deptoDelFormulario no tiene integrantes activos ni inquilino vigente en el padrón.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextoSecundario,
                )
            }
            Spacer(Modifier.height(12.dp))
            AppTextField(
                value = motivo,
                onValueChange = { motivo = it },
                label = "Motivo",
                placeholder = "Opcional (ej. visita familiar, reparación)",
            )
            if (esSoloProgramado) {
                Spacer(Modifier.height(12.dp))
                AppTextField(
                    value = programadoPara,
                    onValueChange = { programadoPara = it },
                    label = "Programado para (AAAA-MM-DD HH:MM) *",
                    placeholder = "${Fechas.hoy()} 18:00",
                )
            } else {
                Spacer(Modifier.height(12.dp))
                Text(
                    text = "Foto del documento/DNI (opcional)",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextoSecundario,
                )
                Spacer(Modifier.height(6.dp))
                FotoPickerButtons(pickerDocumento)
                fotoDocumento?.let { foto ->
                    Spacer(Modifier.height(8.dp))
                    FotosConQuitar(
                        fotos = listOf(foto),
                        onQuitar = { fotoDocumento = null },
                        onAbrir = { archivo -> lightbox = archivo },
                    )
                }
            }
            Spacer(Modifier.height(12.dp))
            WhatsAppButton(
                texto = "Avisar por WhatsApp",
                onClick = {
                    val deptoFinal = if (veTodo) depto.trim() else sesion.depto.orEmpty()
                    avisarVisitaWhatsApp(deptoFinal, visitante, autorizadoPor)
                },
                modifier = Modifier.fillMaxWidth(),
                enabled = visitante.isNotBlank() && deptoDelFormulario.isNotBlank(),
            )
            Spacer(Modifier.height(8.dp))
            PrimaryButton(
                texto = if (esSoloProgramado) "Pre-registrar visita" else "Registrar ingreso",
                onClick = {
                    val deptoFinal = if (veTodo) depto.trim() else sesion.depto.orEmpty()
                    if (esSoloProgramado) {
                        viewModel.preRegistrarVisita(
                            visitante, deptoFinal, motivo, tipoElegido, autorizadoPor, programadoPara.trim(),
                        ) { codigo ->
                            if (codigo != null) {
                                val pase = PaseCreado(
                                    codigo = codigo,
                                    visitante = visitante.trim(),
                                    depto = deptoFinal,
                                    tipo = tipoElegido,
                                    programadoPara = programadoPara.trim(),
                                    autorizadoPor = autorizadoPor.trim(),
                                )
                                limpiarFormulario()
                                mostrarFormulario = false
                                paseCreado = pase
                            } else {
                                Toast.makeText(
                                    context,
                                    "No se pudo programar. Revisa fecha y hora (AAAA-MM-DD HH:MM) y el autorizador.",
                                    Toast.LENGTH_LONG,
                                ).show()
                            }
                        }
                    } else {
                        viewModel.registrarVisita(
                            visitante, deptoFinal, motivo, tipoElegido, autorizadoPor, fotoDocumento,
                        ) { ok ->
                            if (ok) {
                                limpiarFormulario()
                                mostrarFormulario = false
                                Toast.makeText(context, "Ingreso registrado", Toast.LENGTH_SHORT).show()
                            } else {
                                Toast.makeText(
                                    context,
                                    "No se pudo registrar el ingreso. Revisa el visitante y el autorizador.",
                                    Toast.LENGTH_SHORT,
                                ).show()
                            }
                        }
                    }
                },
                modifier = Modifier.fillMaxWidth(),
                enabled = visitante.isNotBlank() && autorizadoPor.isNotBlank() &&
                    (esSoloProgramado || puedeRegistrar) &&
                    (!esSoloProgramado || programadoPara.isNotBlank()) &&
                    (esSoloProgramado || !pickerDocumento.procesando),
            )
            Spacer(Modifier.height(8.dp))
        }
    }

    paseCreado?.let { pase ->
        val mensaje = mensajePaseRapido(
            visitante = pase.visitante,
            depto = pase.depto,
            tipo = pase.tipo.label,
            programadoPara = pase.programadoPara,
            autorizadoPor = pase.autorizadoPor,
            codigo = pase.codigo,
        )
        AdminFormSheet(
            titulo = "Pase rápido generado",
            onDismiss = { paseCreado = null },
        ) {
            Text(
                text = "Código de acceso",
                style = MaterialTheme.typography.bodySmall,
                color = TextoSecundario,
            )
            Text(
                text = pase.codigo,
                style = MaterialTheme.typography.displaySmall,
                fontWeight = FontWeight.Bold,
                color = Primario,
            )
            Spacer(Modifier.height(8.dp))
            DetailRow("Visitante", pase.visitante)
            DetailRow("Departamento", pase.depto)
            DetailRow("Tipo", pase.tipo.label)
            DetailRow("Programado", pase.programadoPara)
            DetailRow("Autoriza", pase.autorizadoPor.ifBlank { "—" })
            Spacer(Modifier.height(8.dp))
            Text(
                text = "Compártelo con tu invitado. En portería presentará este código y su documento; " +
                    "el conserje verificará los datos y confirmará el ingreso manualmente.",
                style = MaterialTheme.typography.bodySmall,
                color = TextoSecundario,
            )
            Spacer(Modifier.height(12.dp))
            WhatsAppButton(
                texto = "Compartir pase por WhatsApp",
                onClick = { compartirPase(mensaje) },
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(8.dp))
            PrimaryButton(
                texto = "Listo",
                onClick = { paseCreado = null },
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(8.dp))
        }
    }

    val indiceDetalle = detalleId?.let { id -> visitas.indexOfFirst { it.id == id } } ?: -1
    if (indiceDetalle >= 0) {
        DetailPagerSheet(
            titulo = "Detalle del acceso",
            itemCount = visitas.size,
            initialIndex = indiceDetalle,
            onDismiss = { detalleId = null },
        ) { indice ->
            val visita = visitas.getOrNull(indice) ?: return@DetailPagerSheet
            DetalleVisita(
                visita = visita,
                puedeValidar = puedeValidar,
                puedeSalida = puedeRegistrar,
                onValidar = {
                    detalleId = null
                    verificandoId = visita.id
                },
                onSalida = {
                    viewModel.marcarSalida(visita.id) { ok ->
                        Toast.makeText(
                            context,
                            if (ok) "Salida registrada" else "No se pudo marcar la salida",
                            Toast.LENGTH_SHORT,
                        ).show()
                    }
                },
                onAvisarWhatsApp = {
                    avisarVisitaWhatsApp(visita.depto, visita.visitante, visita.autorizadoPor)
                },
                onCompartirPase = {
                    compartirPase(mensajePaseRapido(visita))
                },
                onLightbox = { archivo -> lightbox = archivo },
            )
        }
    }

    val visitaVerificar = verificandoId?.let { id -> todas.firstOrNull { it.id == id } }
    if (visitaVerificar != null) {
        VerificacionPorteriaSheet(
            visita = visitaVerificar,
            viewModel = viewModel,
            onDismiss = { verificandoId = null },
            onConfirmado = { verificandoId = null },
        )
    }

    lightbox?.let { archivo ->
        LightboxDialog(archivo = archivo, onDismiss = { lightbox = null })
    }
}

@Composable
private fun VisitaCard(
    visita: Visita,
    onClick: () -> Unit,
) {
    val estadoTexto: String
    val fondoEstado: Color
    val colorEstado: Color
    when (visita.estado) {
        EstadoAcceso.RETIRADO -> {
            estadoTexto = "Retirado"
            fondoEstado = Color(0xFFDCFCE7)
            colorEstado = Color(0xFF15803D)
        }
        EstadoAcceso.EN_EDIFICIO -> {
            estadoTexto = "En edificio"
            fondoEstado = Color(0xFFFEF3C7)
            colorEstado = Color(0xFFB45309)
        }
        EstadoAcceso.PROGRAMADO -> {
            estadoTexto = "Programado"
            fondoEstado = Color(0xFFDBEAFE)
            colorEstado = Color(0xFF1D4ED8)
        }
    }
    val fecha = when {
        visita.estado == EstadoAcceso.PROGRAMADO && visita.programadoPara.isNotBlank() ->
            "Programado: ${visita.programadoPara}"
        visita.horaIngreso.isNotBlank() -> "Ingreso: ${visita.horaIngreso}"
        else -> visita.fecha
    }
    val foto = visita.fotoDocumento?.archivo?.takeIf { it.isNotBlank() }
    val acento = when (visita.estado) {
        EstadoAcceso.RETIRADO -> AcentoAzul
        EstadoAcceso.EN_EDIFICIO -> AcentoAmbar
        EstadoAcceso.PROGRAMADO -> AcentoCeleste
    }

    AppCard(onClick = onClick) {
        if (foto != null) {
            FotoBanner(archivo = foto, onClick = onClick)
            Spacer(Modifier.height(12.dp))
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            AvatarIniciales(
                texto = visita.visitante,
                tamano = 48.dp,
                acento = acento,
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = visita.visitante,
                    style = MaterialTheme.typography.titleMedium,
                    color = TextoPrincipal,
                    fontWeight = FontWeight.Bold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = "Depto. ${visita.depto} · ${visita.tipo.label}",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextoSecundario,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        if (visita.motivo.isNotBlank()) {
            Spacer(Modifier.height(8.dp))
            Text(
                text = visita.motivo,
                style = MaterialTheme.typography.bodySmall,
                color = TextoSecundario,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Spacer(Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = fecha,
                style = MaterialTheme.typography.labelSmall,
                color = TextoSecundario,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            PildoraSuave(texto = estadoTexto, fondo = fondoEstado, colorTexto = colorEstado)
        }
    }
}

@Composable
private fun DetalleVisita(
    visita: Visita,
    puedeValidar: Boolean,
    puedeSalida: Boolean,
    onValidar: () -> Unit,
    onSalida: () -> Unit,
    onAvisarWhatsApp: () -> Unit,
    onCompartirPase: () -> Unit,
    onLightbox: (String) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        DetailTitulo(texto = visita.visitante, modifier = Modifier.weight(1f))
        StatusPill(
            texto = visita.estado.label,
            tipo = pe.condominio.app.ui.components.estadoPillDe(visita.estado.label),
        )
    }
    Spacer(Modifier.height(8.dp))
    DetailRow("Departamento", visita.depto)
    DetailRow("Tipo", visita.tipo.label)
    if (visita.motivo.isNotBlank()) DetailRow("Motivo", visita.motivo)
    DetailRow("Autorizado por", visita.autorizadoPor.ifBlank { "—" })
    if (visita.programadoPara.isNotBlank()) DetailRow("Programado para", visita.programadoPara)
    DetailRow("Ingreso", visita.horaIngreso.ifBlank { "—" })
    DetailRow("Salida", visita.horaSalida?.ifBlank { "—" } ?: "—")
    DetailRow(
        "Registrado por",
        listOfNotNull(
            visita.registradoPor.takeIf { it.isNotBlank() },
            visita.registradoPorRol.takeIf { it.isNotBlank() },
        ).joinToString(" · ").ifBlank { "—" },
    )

    Spacer(Modifier.height(10.dp))
    WhatsAppButton(
        texto = "Avisar por WhatsApp",
        onClick = onAvisarWhatsApp,
        modifier = Modifier.fillMaxWidth(),
    )

    if (visita.codigoAcceso.isNotBlank()) {
        DetailSeccion("Pase rápido")
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "Código de acceso",
                style = MaterialTheme.typography.bodySmall,
                color = TextoSecundario,
                modifier = Modifier.weight(1f),
            )
            Text(
                text = visita.codigoAcceso,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = Primario,
            )
        }
        Spacer(Modifier.height(6.dp))
        WhatsAppButton(
            texto = "Compartir pase por WhatsApp",
            onClick = onCompartirPase,
            modifier = Modifier.fillMaxWidth(),
        )
    }

    visita.fotoDocumento?.let { foto ->
        DetailSeccion("Documento verificado en portería")
        FotoThumb(
            archivo = foto.archivo,
            tamano = 120.dp,
            onClick = { onLightbox(foto.archivo) },
        )
    }

    if (visita.estado == EstadoAcceso.PROGRAMADO) {
        Spacer(Modifier.height(12.dp))
        Text(
            text = "⏳ Esperado / Programado: el residente pre-registró esta visita. Valida el ingreso cuando llegue.",
            style = MaterialTheme.typography.bodySmall,
            color = TextoSecundario,
        )
    }
    if (visita.estado == EstadoAcceso.EN_EDIFICIO) {
        Spacer(Modifier.height(12.dp))
        Text(
            text = "⚠ Sigue dentro del edificio.",
            style = MaterialTheme.typography.bodySmall,
            color = TextoSecundario,
        )
    }

    Spacer(Modifier.height(14.dp))
    if (puedeValidar && visita.estado == EstadoAcceso.PROGRAMADO) {
        PrimaryButton(
            texto = "Validar ingreso",
            onClick = onValidar,
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.height(8.dp))
    }
    if (puedeSalida && visita.estado == EstadoAcceso.EN_EDIFICIO) {
        PrimaryButton(
            texto = "Marcar salida",
            onClick = onSalida,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

/** Vista de portería: cotejo de datos prellenados, foto opcional del DNI y confirmación manual. */
@Composable
private fun VerificacionPorteriaSheet(
    visita: Visita,
    viewModel: CondominioViewModel,
    onDismiss: () -> Unit,
    onConfirmado: () -> Unit,
) {
    val context = LocalContext.current
    var fotoDocumento by remember(visita.id) { mutableStateOf<FotoIncidencia?>(null) }
    var lightbox by remember { mutableStateOf<String?>(null) }
    val picker = rememberFotoPicker(viewModel) { nueva -> fotoDocumento = nueva }
    val programada = visita.estado == EstadoAcceso.PROGRAMADO

    AdminFormSheet(
        titulo = "Verificación en Portería",
        onDismiss = onDismiss,
    ) {
        Text(
            text = "Datos prellenados por el residente. Coteja el documento físico del visitante antes de confirmar.",
            style = MaterialTheme.typography.bodySmall,
            color = TextoSecundario,
        )
        Spacer(Modifier.height(10.dp))
        if (visita.codigoAcceso.isNotBlank()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Código de pase",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextoSecundario,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    text = visita.codigoAcceso,
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = Primario,
                )
            }
            Spacer(Modifier.height(6.dp))
        }
        DetailRow("Visitante", visita.visitante)
        DetailRow("Departamento", visita.depto)
        DetailRow("Tipo", visita.tipo.label)
        if (visita.motivo.isNotBlank()) DetailRow("Motivo", visita.motivo)
        DetailRow("Autorizado por", visita.autorizadoPor.ifBlank { "—" })
        DetailRow("Programado para", visita.programadoPara.ifBlank { visita.fecha })
        DetailRow(
            "Registrado por",
            listOfNotNull(
                visita.registradoPor.takeIf { it.isNotBlank() },
                visita.registradoPorRol.takeIf { it.isNotBlank() },
            ).joinToString(" · ").ifBlank { "—" },
        )

        visita.fotoDocumento?.let { foto ->
            Spacer(Modifier.height(10.dp))
            Text(
                text = "Documento adjuntado previamente",
                style = MaterialTheme.typography.bodySmall,
                color = TextoSecundario,
            )
            Spacer(Modifier.height(6.dp))
            FotoThumb(
                archivo = foto.archivo,
                tamano = 110.dp,
                onClick = { lightbox = foto.archivo },
            )
        }

        Spacer(Modifier.height(12.dp))
        Text(
            text = "Foto del documento/DNI (opcional)",
            style = MaterialTheme.typography.bodySmall,
            color = TextoSecundario,
        )
        Spacer(Modifier.height(6.dp))
        FotoPickerButtons(picker)
        fotoDocumento?.let { foto ->
            Spacer(Modifier.height(8.dp))
            FotosConQuitar(
                fotos = listOf(foto),
                onQuitar = { fotoDocumento = null },
                onAbrir = { archivo -> lightbox = archivo },
            )
        }

        if (!programada) {
            Spacer(Modifier.height(10.dp))
            Text(
                text = "Esta visita ya no está en estado Programado; no es posible confirmar el ingreso.",
                style = MaterialTheme.typography.bodySmall,
                color = pe.condominio.app.ui.theme.Error,
            )
        }

        Spacer(Modifier.height(14.dp))
        PrimaryButton(
            texto = "Confirmar ingreso",
            onClick = {
                viewModel.validarIngreso(visita.id, fotoDocumento) { ok ->
                    if (ok) {
                        Toast.makeText(context, "Ingreso confirmado", Toast.LENGTH_SHORT).show()
                        onConfirmado()
                    } else {
                        Toast.makeText(context, "No se pudo confirmar el ingreso", Toast.LENGTH_SHORT).show()
                    }
                }
            },
            modifier = Modifier.fillMaxWidth(),
            enabled = programada && !picker.procesando,
        )
        Spacer(Modifier.height(8.dp))
        SmallSecondaryButton(
            texto = "Cancelar",
            onClick = onDismiss,
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.height(8.dp))
    }

    lightbox?.let { archivo ->
        LightboxDialog(archivo = archivo, onDismiss = { lightbox = null })
    }
}
